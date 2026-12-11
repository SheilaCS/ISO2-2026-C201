package com.sescam.radiodiagnostico.notificaciones;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.UUID;
import java.util.stream.Collectors;

import com.sescam.radiodiagnostico.autenticacion.AutenticacionServiceImpl;
import com.sescam.radiodiagnostico.autenticacion.IAutenticacionService;
import com.sescam.radiodiagnostico.autenticacion.Rol;
import com.sescam.radiodiagnostico.autenticacion.Sesion;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

public class NotificacionesHttpServer {

    private static final String RUTA = "/notificaciones";

    private NotificacionesHttpServer() {
    }

    public static HttpServer crearServidor(int puerto) throws IOException {
        return crearServidor(
                puerto,
                new NotificacionesServiceImpl(),
                new AutenticacionServiceImpl(), new IntegracionNotificaciones());
    }

    public static HttpServer crearServidor(
            int puerto,
            INotificacionesService servicio,
            IAutenticacionService autenticacion) throws IOException {

        return crearServidor(puerto, servicio, autenticacion, null);
    }

    public static HttpServer crearServidor(
            int puerto, INotificacionesService servicio,
            IAutenticacionService autenticacion,
            IntegracionNotificaciones integracion) throws IOException {

        Objects.requireNonNull(servicio);
        Objects.requireNonNull(autenticacion);

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", puerto), 0);

        servidor.createContext(RUTA, peticion -> {
            try {
                Optional<Sesion> sesion = autenticar(
                        peticion, autenticacion);

                if (sesion.isEmpty()) {
                    peticion.getResponseHeaders().set(
                            "WWW-Authenticate",
                            "Basic realm=\"notificaciones\", charset=\"UTF-8\"");

                    responderError(peticion, 401,
                            "Credenciales incorrectas.");
                    return;
                }

                Rol rol = sesion.get().rol();

                if (rol != Rol.PACIENTE && rol != Rol.MEDICO) {
                    responderError(peticion, 403,
                            "Acceso reservado a pacientes y médicos.");
                    return;
                }

                // No se acepta la identidad ni el paciente desde la petición.
                String rutaActual = peticion.getRequestURI().getPath();
                boolean operacion = (RUTA.equals(rutaActual)
                        && "GET".equals(peticion.getRequestMethod()))
                        || (rutaActual.matches("/notificaciones/[^/]+/leida")
                        && "POST".equals(peticion.getRequestMethod()));
                if (integracion != null && operacion
                        && peticion.getRequestURI().getRawQuery() == null) {
                    try {
                        var avisos = integracion.consultar(sesion.get());
                        servicio.sincronizar(sesion.get().identificador(), avisos);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        responderError(peticion, 503, "Consulta a los orígenes interrumpida.");
                        return;
                    } catch (IOException | IllegalStateException e) {
                        responderError(peticion, 503,
                                "No se pueden actualizar los avisos. Comprueba los servidores de origen y los vínculos.");
                        return;
                    }
                }

                atender(
                        peticion,
                        servicio,
                        sesion.get().identificador());

            } catch (IllegalArgumentException e) {
                responderError(peticion, 400,
                        "Datos incorrectos o incompletos.");

            } catch (RuntimeException e) {
                responderError(peticion, 500,
                        "Error interno del servidor.");

            } finally {
                peticion.close();
            }
        });

        return servidor;
    }

    private static void atender(
            HttpExchange peticion,
            INotificacionesService servicio,
            String usuario) throws IOException {

        String ruta = peticion.getRequestURI().getPath();
        String metodo = peticion.getRequestMethod();

        // No se aceptan destinatarios ni otros filtros externos.
        if (peticion.getRequestURI().getRawQuery() != null) {
            responderError(peticion, 400,
                    "Esta operación no admite parámetros de consulta.");
            return;
        }

        if (RUTA.equals(ruta)) {
            if (!"GET".equals(metodo)) {
                metodoNoPermitido(peticion, "GET");
                return;
            }

            String cuerpo = servicio.consultar(usuario).stream()
                    .map(NotificacionesHttpServer::formatear)
                    .collect(Collectors.joining("\n"));

            responder(peticion, 200, cuerpo);
            return;
        }

        String[] partes = ruta.split("/", -1);

        if (partes.length == 4
                && "notificaciones".equals(partes[1])
                && "leida".equals(partes[3])) {

            if (!"POST".equals(metodo)) {
                metodoNoPermitido(peticion, "POST");
                return;
            }

            UUID id = UUID.fromString(partes[2]);
            Optional<Notificacion> aviso =
                    servicio.marcarLeida(id, usuario);

            if (aviso.isEmpty()) {
                responderError(peticion, 404,
                        "La notificación no está disponible.");
            } else {
                responder(peticion, 200, formatear(aviso.get()));
            }

            return;
        }

        responderError(peticion, 404, "Ruta no encontrada.");
    }

    private static Optional<Sesion> autenticar(
            HttpExchange peticion,
            IAutenticacionService autenticacion) {

        String cabecera =
                peticion.getRequestHeaders().getFirst("Authorization");

        if (cabecera == null
                || !cabecera.regionMatches(true, 0, "Basic ", 0, 6)) {
            return Optional.empty();
        }

        byte[] contenido;

        try {
            contenido = Base64.getDecoder().decode(
                    cabecera.substring(6).trim());
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }

        char[] clave = null;

        try {
            String texto = new String(
                    contenido, StandardCharsets.UTF_8);
            int separador = texto.indexOf(':');

            if (separador <= 0) {
                return Optional.empty();
            }

            clave = texto.substring(separador + 1).toCharArray();

            return autenticacion.iniciarSesion(
                    texto.substring(0, separador), clave);

        } finally {
            Arrays.fill(contenido, (byte) 0);

            if (clave != null) {
                Arrays.fill(clave, '\0');
            }
        }
    }

    private static String formatear(Notificacion aviso) {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("id", aviso.id().toString());
        campos.put("tipo", aviso.tipo());
        campos.put("asunto", aviso.asunto());
        campos.put("mensaje", aviso.mensaje());
        campos.put("fecha", aviso.fecha().toString());
        campos.put("leida", Boolean.toString(aviso.leida()));

        return codificar(campos);
    }

    private static String codificar(Map<String, String> campos) {
        StringJoiner resultado = new StringJoiner("&");

        campos.forEach((clave, valor) -> resultado.add(
                URLEncoder.encode(clave, StandardCharsets.UTF_8)
                        + "="
                        + URLEncoder.encode(
                                valor, StandardCharsets.UTF_8)));

        return resultado.toString();
    }

    private static void metodoNoPermitido(
            HttpExchange peticion, String permitido)
            throws IOException {

        peticion.getResponseHeaders().set("Allow", permitido);
        responderError(peticion, 405, "Método no permitido.");
    }

    private static void responderError(
            HttpExchange peticion, int codigo, String mensaje)
            throws IOException {

        responder(peticion, codigo,
                codificar(Map.of("error", mensaje)));
    }

    private static void responder(
            HttpExchange peticion, int codigo, String cuerpo)
            throws IOException {

        byte[] contenido = cuerpo.getBytes(StandardCharsets.UTF_8);

        peticion.getResponseHeaders().set(
                "Content-Type",
                "application/x-www-form-urlencoded; charset=UTF-8");
        peticion.getResponseHeaders().set(
                "Cache-Control", "no-store");

        // En HttpServer, -1 permite una respuesta sin cuerpo.
        peticion.sendResponseHeaders(
                codigo, contenido.length == 0 ? -1 : contenido.length);

        if (contenido.length > 0) {
            try (var salida = peticion.getResponseBody()) {
                salida.write(contenido);
            }
        }
    }

    public static void main(String[] args) throws IOException {
        int puerto = Integer.getInteger(
                "notificaciones.puerto", 8094);

        HttpServer servidor = crearServidor(puerto);
        servidor.start();

        System.out.println(
                "Notificaciones: http://127.0.0.1:"
                        + servidor.getAddress().getPort()
                        + RUTA);
    }
}
