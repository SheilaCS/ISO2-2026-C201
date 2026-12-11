package com.sescam.radiodiagnostico.seguimientopaciente;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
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
import com.sescam.radiodiagnostico.historial.VinculoPacienteEnMemoria;
import com.sescam.radiodiagnostico.roles.IRolesService;
import com.sescam.radiodiagnostico.roles.Permiso;
import com.sescam.radiodiagnostico.roles.RepositorioRolesEnMemoria;
import com.sescam.radiodiagnostico.roles.RolesServiceImpl;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Servidor HTTP de consulta de seguimientos por el paciente (CDU17, RF22).
 *
 * GET /seguimiento-paciente                       -> comprobar que el servidor funciona
 * GET /seguimiento-paciente/mis-seguimientos      -> seguimientos del paciente
 * GET /seguimiento-paciente/seguimiento?id=N      -> un seguimiento del paciente
 *
 * El usuario se identifica con el CDU1 y debe tener el permiso
 * CONSULTAR_HISTORIAL del CDU10. Solo ve los seguimientos del paciente al
 * que está vinculado su usuario.
 */
public final class ConsultaSeguimientoHttpServer {

    private static final String RAIZ = "/seguimiento-paciente";

    private ConsultaSeguimientoHttpServer() {
    }

    public static HttpServer crearServidor(int puerto) throws IOException {
        return crearServidor(puerto,
                new SeguimientoPacienteServiceImpl(
                        new ProveedorSeguimientosHttp(), new VinculoPacienteEnMemoria()),
                new AutenticacionServiceImpl(),
                new RolesServiceImpl(new RepositorioRolesEnMemoria()),
                Clock.systemDefaultZone());
    }

    public static HttpServer crearServidor(int puerto, ISeguimientoPacienteService servicio,
            IAutenticacionService autenticacion, IRolesService roles, Clock reloj)
            throws IOException {

        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", puerto), 0);

        servidor.createContext(RAIZ, peticion -> {
            try {
                String ruta = peticion.getRequestURI().getPath();
                if (!"GET".equals(peticion.getRequestMethod())) {
                    responder(peticion, 404, "Ruta o método no encontrados.");
                    return;
                }
                if (ruta.equals(RAIZ)) {
                    responder(peticion, 200,
                            "Servidor de seguimiento del paciente SESCAM funcionando");
                    return;
                }
                boolean lista = ruta.equals(RAIZ + "/mis-seguimientos");
                boolean uno = ruta.equals(RAIZ + "/seguimiento");
                if (!lista && !uno) {
                    responder(peticion, 404, "Ruta o método no encontrados.");
                    return;
                }

                Optional<Sesion> sesion = autenticar(peticion, autenticacion);
                if (sesion.isEmpty()) {
                    peticion.getResponseHeaders().set("WWW-Authenticate",
                            "Basic realm=\"seguimiento-paciente\", charset=\"UTF-8\"");
                    responder(peticion, 401, "Credenciales incorrectas.");
                    return;
                }
                String usuario = sesion.get().identificador();
                if (!roles.tienePermiso(usuario, Permiso.CONSULTAR_HISTORIAL)) {
                    responder(peticion, 403,
                            "Acceso denegado: se requiere el permiso CONSULTAR_HISTORIAL.");
                    return;
                }

                LocalDate hoy = LocalDate.now(reloj);
                if (lista) {
                    responder(peticion, 200,
                            formatearLista(servicio.misSeguimientos(usuario), hoy));
                } else {
                    String id = leerParametros(peticion.getRequestURI().getRawQuery()).get("id");
                    responder(peticion, 200,
                            formatear(servicio.miSeguimiento(usuario, entero(id)), hoy));
                }
            } catch (SeguimientoPacienteException e) {
                int codigo = switch (e.getCodigo()) {
                    case DATOS_INVALIDOS -> 400;
                    case SIN_PACIENTE -> 403;
                    case NO_ENCONTRADO -> 404;
                    case SERVICIO_NO_DISPONIBLE -> 503;
                };
                responder(peticion, codigo, e.getMessage());
            } catch (IllegalArgumentException e) {
                responder(peticion, 400, "El ID de seguimiento debe ser un número entero.");
            } catch (RuntimeException e) {
                responder(peticion, 500, "Error interno del servidor.");
            } finally {
                peticion.close();
            }
        });
        return servidor;
    }

    static String formatearLista(List<SeguimientoPaciente> seguimientos, LocalDate hoy) {
        if (seguimientos.isEmpty()) {
            return "No tiene ningún seguimiento prescrito.";
        }
        StringJoiner texto = new StringJoiner("\n\n",
                "Sus seguimientos: " + seguimientos.size() + "\n\n", "");
        seguimientos.forEach(s -> texto.add(formatear(s, hoy)));
        return texto.toString();
    }

    static String formatear(SeguimientoPaciente s, LocalDate hoy) {
        StringJoiner texto = new StringJoiner("\n");
        texto.add("Seguimiento " + s.id() + " · " + s.tipoPrueba());
        texto.add("Estado: " + (s.activo(hoy) ? "ACTIVO" : "FINALIZADO"));
        texto.add("Motivo: " + s.indicacionClinica());
        texto.add("Prioridad: " + s.prioridad());
        texto.add("Periodicidad: cada " + s.mesesEntreRevisiones()
                + (s.mesesEntreRevisiones() == 1 ? " mes" : " meses"));
        texto.add("Prescrito el " + s.fechaPrescripcion() + " por " + s.medico());
        texto.add(s.proximaRevision(hoy)
                .map(r -> "Próxima revisión: " + r.fechaPrevista() + " (revisión "
                        + r.numero() + " de " + s.revisiones().size() + ")")
                .orElse("Próxima revisión: ninguna, el seguimiento ha terminado"));
        texto.add("Revisiones:");
        for (RevisionPaciente r : s.revisiones()) {
            texto.add("- Revisión " + r.numero() + ": " + r.fechaPrevista() + " | "
                    + (r.fechaPrevista().isBefore(hoy) ? "fecha pasada"
                            : r.solicitudRegistrada() ? "solicitud registrada"
                            : "solicitud pendiente de registrar"));
        }
        return texto.toString();
    }

    private static int entero(String texto) {
        return Integer.parseInt(texto == null ? "" : texto.strip());
    }

    /** Lee la cabecera Authorization: Basic usuario:contraseña (CDU1). */
    private static Optional<Sesion> autenticar(HttpExchange peticion,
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

    private static Map<String, String> leerParametros(String texto) {
        Map<String, String> datos = new HashMap<>();
        if (texto == null || texto.isEmpty()) {
            return datos;
        }
        for (String parte : texto.split("&")) {
            String[] par = parte.split("=", 2);
            if (par.length == 2) {
                datos.put(URLDecoder.decode(par[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(par[1], StandardCharsets.UTF_8));
            }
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
        int puerto = Integer.getInteger("seguimientopaciente.puerto", 8096);
        HttpServer servidor = crearServidor(puerto);
        servidor.start();
        System.out.println("Seguimiento del paciente: http://127.0.0.1:"
                + servidor.getAddress().getPort() + RAIZ);
    }
}
