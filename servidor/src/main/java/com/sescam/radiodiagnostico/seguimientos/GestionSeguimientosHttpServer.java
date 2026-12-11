package com.sescam.radiodiagnostico.seguimientos;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;

import com.sescam.radiodiagnostico.autenticacion.AutenticacionServiceImpl;
import com.sescam.radiodiagnostico.autenticacion.IAutenticacionService;
import com.sescam.radiodiagnostico.autenticacion.Sesion;
import com.sescam.radiodiagnostico.roles.IRolesService;
import com.sescam.radiodiagnostico.roles.Permiso;
import com.sescam.radiodiagnostico.roles.RepositorioRolesEnMemoria;
import com.sescam.radiodiagnostico.roles.RolesServiceImpl;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Servidor HTTP de seguimientos periódicos (CDU16, RF07).
 *
 * POST /seguimientos                 -> prescribir un seguimiento
 * GET  /seguimientos?id=N            -> consultar un seguimiento
 * GET  /seguimientos?paciente=N      -> seguimientos de un paciente
 * POST /seguimientos/{id}/generar    -> generar las solicitudes pendientes
 *
 * El usuario se identifica con el CDU1 y debe tener el permiso
 * SOLICITAR_PRUEBAS del CDU10.
 */
public final class GestionSeguimientosHttpServer {

    private static final String RAIZ = "/seguimientos";

    private GestionSeguimientosHttpServer() {
    }

    public static HttpServer crearServidor(int puerto) throws IOException {
        return crearServidor(
                puerto,
                new SeguimientosServiceImpl(
                        new RepositorioSeguimientosEnMemoria(),
                        new GeneradorSolicitudesHttp(),
                        Clock.systemDefaultZone()),
                new AutenticacionServiceImpl(),
                new RolesServiceImpl(new RepositorioRolesEnMemoria()));
    }

    public static HttpServer crearServidor(
            int puerto,
            ISeguimientosService servicio,
            IAutenticacionService autenticacion,
            IRolesService roles) throws IOException {

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", puerto), 0);

        servidor.createContext(RAIZ, peticion -> {
            try {
                Optional<Sesion> sesion = autenticar(peticion, autenticacion);
                if (sesion.isEmpty()) {
                    peticion.getResponseHeaders().set("WWW-Authenticate",
                            "Basic realm=\"seguimientos\", charset=\"UTF-8\"");
                    responder(peticion, 401, "Credenciales incorrectas.");
                } else if (!roles.tienePermiso(
                        sesion.get().identificador(), Permiso.SOLICITAR_PRUEBAS)) {
                    responder(peticion, 403,
                            "Acceso denegado: se requiere el permiso SOLICITAR_PRUEBAS.");
                } else {
                    atender(peticion, servicio, sesion.get().identificador());
                }
            } catch (SeguimientosException e) {
                int codigo = switch (e.getCodigo()) {
                    case DATOS_INVALIDOS -> 400;
                    case NO_ENCONTRADO -> 404;
                    case OPERACION_NO_PERMITIDA -> 409;
                    case SERVICIO_NO_DISPONIBLE -> 503;
                };
                responder(peticion, codigo, e.getMessage());
            } catch (IllegalArgumentException e) {
                responder(peticion, 400, "Datos incorrectos o incompletos.");
            } catch (RuntimeException e) {
                responder(peticion, 500, "Error interno del servidor.");
            } finally {
                peticion.close();
            }
        });

        return servidor;
    }

    private static void atender(
            HttpExchange peticion,
            ISeguimientosService servicio,
            String medico) throws IOException {

        String ruta = peticion.getRequestURI().getPath();
        String metodo = peticion.getRequestMethod();
        String autorizacion = peticion.getRequestHeaders().getFirst("Authorization");

        if (ruta.equals(RAIZ) && metodo.equals("POST")) {
            Map<String, String> f = leerFormulario(peticion);
            Seguimiento s = servicio.prescribir(medico, autorizacion, new Prescripcion(
                    f.get("idPaciente"), f.get("tipoPrueba"), f.get("indicacionClinica"),
                    f.get("prioridad"), f.get("fechaPrimeraRevision"),
                    f.get("mesesEntreRevisiones"), f.get("numeroRevisiones")));
            responder(peticion, 201, "Seguimiento " + s.id() + " prescrito.\n"
                    + resumenGeneracion(s) + "\n\n" + formatear(s));
            return;
        }

        if (ruta.equals(RAIZ) && metodo.equals("GET")) {
            Map<String, String> datos = leerParametros(peticion.getRequestURI().getRawQuery());
            if (datos.containsKey("id")) {
                responder(peticion, 200, formatear(servicio.consultar(entero(datos.get("id")))));
            } else if (datos.containsKey("paciente")) {
                int paciente = entero(datos.get("paciente"));
                responder(peticion, 200, formatearLista(paciente,
                        servicio.listarPorPaciente(paciente)));
            } else {
                throw new IllegalArgumentException("Falta id o paciente.");
            }
            return;
        }

        String[] partes = ruta.split("/");
        if (partes.length == 4 && partes[3].equals("generar") && metodo.equals("POST")) {
            Seguimiento s = servicio.generarPendientes(medico, autorizacion, entero(partes[2]));
            responder(peticion, 200, resumenGeneracion(s) + "\n\n" + formatear(s));
            return;
        }

        responder(peticion, 404, "Ruta o método no encontrados.");
    }

    static String resumenGeneracion(Seguimiento s) {
        long pendientes = s.revisionesPendientes();
        int total = s.revisiones().size();
        if (pendientes == 0) {
            return "Solicitudes generadas: " + total + " de " + total + ".";
        }
        return "Solicitudes generadas: " + (total - pendientes) + " de " + total
                + ". Las revisiones pendientes se pueden generar más tarde.";
    }

    static String formatear(Seguimiento s) {
        StringJoiner texto = new StringJoiner("\n");
        texto.add("Seguimiento " + s.id());
        texto.add("Paciente: " + s.idPaciente());
        texto.add("Médico: " + s.medico());
        texto.add("Tipo de prueba: " + s.tipoPrueba());
        texto.add("Indicación clínica: " + s.indicacionClinica());
        texto.add("Prioridad: " + s.prioridad());
        texto.add("Periodicidad: cada " + s.mesesEntreRevisiones()
                + (s.mesesEntreRevisiones() == 1 ? " mes" : " meses"));
        texto.add("Prescrito el: " + s.fechaPrescripcion());
        texto.add("Revisiones:");
        for (Revision r : s.revisiones()) {
            texto.add("- Revisión " + r.numero() + ": " + r.fechaPrevista() + " | "
                    + (r.tieneSolicitud()
                            ? "solicitud " + r.idSolicitud()
                            : "pendiente de generar la solicitud"));
        }
        return texto.toString();
    }

    private static String formatearLista(int paciente, List<Seguimiento> seguimientos) {
        if (seguimientos.isEmpty()) {
            return "El paciente " + paciente + " no tiene seguimientos.";
        }
        StringJoiner texto = new StringJoiner("\n\n",
                "Seguimientos del paciente " + paciente + ": " + seguimientos.size() + "\n\n", "");
        seguimientos.forEach(s -> texto.add(formatear(s)));
        return texto.toString();
    }

    private static int entero(String texto) {
        return Integer.parseInt(texto == null ? "" : texto.strip());
    }

    /** Lee la cabecera Authorization: Basic usuario:contraseña (CDU1). */
    private static Optional<Sesion> autenticar(
            HttpExchange peticion,
            IAutenticacionService autenticacion) {

        String cabecera = peticion.getRequestHeaders().getFirst("Authorization");
        if (cabecera == null || !cabecera.regionMatches(true, 0, "Basic ", 0, 6)) {
            return Optional.empty();
        }

        byte[] contenido;
        try {
            contenido = Base64.getDecoder().decode(cabecera.substring(6).trim());
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }

        char[] clave = null;
        try {
            String texto = new String(contenido, StandardCharsets.UTF_8);
            int separador = texto.indexOf(':');
            if (separador <= 0) {
                return Optional.empty();
            }
            clave = texto.substring(separador + 1).toCharArray();
            return autenticacion.iniciarSesion(texto.substring(0, separador), clave);
        } finally {
            Arrays.fill(contenido, (byte) 0);
            if (clave != null) {
                Arrays.fill(clave, '\0');
            }
        }
    }

    private static Map<String, String> leerFormulario(HttpExchange peticion)
            throws IOException {
        String tipo = peticion.getRequestHeaders().getFirst("Content-Type");
        if (tipo == null || !tipo.split(";", 2)[0].trim()
                .equalsIgnoreCase("application/x-www-form-urlencoded")) {
            throw new IllegalArgumentException("Se requieren datos de formulario.");
        }
        byte[] cuerpo = peticion.getRequestBody().readNBytes(16_384);
        return leerParametros(new String(cuerpo, StandardCharsets.UTF_8));
    }

    private static Map<String, String> leerParametros(String texto) {
        Map<String, String> datos = new HashMap<>();
        if (texto == null || texto.isEmpty()) {
            return datos;
        }
        for (String parte : texto.split("&")) {
            String[] par = parte.split("=", 2);
            if (par.length != 2) {
                throw new IllegalArgumentException("Parámetro mal formado.");
            }
            datos.put(
                    URLDecoder.decode(par[0], StandardCharsets.UTF_8),
                    URLDecoder.decode(par[1], StandardCharsets.UTF_8));
        }
        return datos;
    }

    private static void responder(HttpExchange peticion, int codigo, String mensaje)
            throws IOException {
        byte[] contenido = mensaje.getBytes(StandardCharsets.UTF_8);
        peticion.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        peticion.getResponseHeaders().set("Cache-Control", "no-store");
        peticion.sendResponseHeaders(codigo, contenido.length);
        try (var salida = peticion.getResponseBody()) {
            salida.write(contenido);
        }
    }

    public static void main(String[] args) throws IOException {
        int puerto = Integer.getInteger("seguimientos.puerto", 8095);
        HttpServer servidor = crearServidor(puerto);
        servidor.start();
        System.out.println("Seguimientos: http://127.0.0.1:"
                + servidor.getAddress().getPort() + RAIZ);
    }
}
