package com.sescam.radiodiagnostico.estadosolicitudes;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.sescam.radiodiagnostico.autenticacion.AutenticacionServiceImpl;
import com.sescam.radiodiagnostico.autenticacion.IAutenticacionService;
import com.sescam.radiodiagnostico.autenticacion.Sesion;
import com.sescam.radiodiagnostico.roles.IRolesService;
import com.sescam.radiodiagnostico.roles.Permiso;
import com.sescam.radiodiagnostico.roles.RepositorioRolesEnMemoria;
import com.sescam.radiodiagnostico.roles.RolesServiceImpl;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

/**
 * Servidor HTTP de consulta del estado de solicitudes y agendas (CDU14, RF08).
 *
 * GET /estado-solicitudes                        -> comprobar que el servidor funciona
 * GET /estado-solicitudes/solicitud?id=          -> estado de una solicitud
 * GET /estado-solicitudes/agenda?idMedico=       -> horarios disponibles de un médico
 *
 * El usuario se identifica con el CDU1 y debe tener el permiso
 * SOLICITAR_PRUEBAS del CDU10 (por defecto, el médico).
 */
public class EstadoSolicitudesHttpServer implements HttpHandler {

    private final IEstadoSolicitudesService servicio;
    private final IAutenticacionService autenticacion;
    private final IRolesService roles;

    public EstadoSolicitudesHttpServer(IEstadoSolicitudesService servicio,
            IAutenticacionService autenticacion, IRolesService roles) {
        this.servicio = servicio;
        this.autenticacion = autenticacion;
        this.roles = roles;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            String metodo = exchange.getRequestMethod();
            String ruta = exchange.getRequestURI().getPath();

            if ("GET".equals(metodo) && ruta.equals("/estado-solicitudes")) {
                enviarRespuesta(exchange, 200,
                        "Servidor de estado de solicitudes SESCAM funcionando");
                return;
            }

            boolean solicitud = "GET".equals(metodo)
                    && ruta.equals("/estado-solicitudes/solicitud");
            boolean agenda = "GET".equals(metodo)
                    && ruta.equals("/estado-solicitudes/agenda");
            if (!solicitud && !agenda) {
                enviarRespuesta(exchange, 404, "No encontrado");
                return;
            }

            Optional<Sesion> sesion = autenticar(exchange);
            if (sesion.isEmpty()) {
                exchange.getResponseHeaders().set("WWW-Authenticate",
                        "Basic realm=\"estado-solicitudes\", charset=\"UTF-8\"");
                enviarRespuesta(exchange, 401, "Credenciales incorrectas");
                return;
            }
            if (!roles.tienePermiso(sesion.get().identificador(), Permiso.SOLICITAR_PRUEBAS)) {
                enviarRespuesta(exchange, 403,
                        "Acceso denegado: se requiere el permiso SOLICITAR_PRUEBAS");
                return;
            }

            Map<String, String> p = parsearQuery(exchange.getRequestURI().getRawQuery());
            if (solicitud) {
                consultarEstado(exchange, p.get("id"),
                        exchange.getRequestHeaders().getFirst("Authorization"));
            } else {
                consultarAgenda(exchange, p.get("idMedico"));
            }
        } catch (IllegalStateException e) {
            enviarRespuesta(exchange, 503, e.getMessage());
        } catch (RuntimeException e) {
            enviarRespuesta(exchange, 500, "Error interno del servidor");
        } finally {
            exchange.close();
        }
    }

    private void consultarEstado(HttpExchange exchange, String texto, String autorizacion)
            throws IOException {
        Integer id = leerEntero(texto);
        if (id == null || id <= 0) {
            enviarRespuesta(exchange, 400, "El ID de solicitud debe ser un entero mayor que 0");
            return;
        }
        Optional<ResultadoEstado> resultado = servicio.consultarEstado(id, autorizacion);
        if (resultado.isEmpty()) {
            enviarRespuesta(exchange, 404, "No existe una solicitud con ese ID");
        } else {
            enviarRespuesta(exchange, 200, resultado.get().texto());
        }
    }

    private void consultarAgenda(HttpExchange exchange, String texto) throws IOException {
        Integer id = leerEntero(texto);
        if (id == null || id <= 0) {
            enviarRespuesta(exchange, 400, "El ID de médico debe ser un entero mayor que 0");
            return;
        }
        enviarRespuesta(exchange, 200, servicio.consultarAgenda(id));
    }

    private static Integer leerEntero(String texto) {
        try {
            return Integer.parseInt(texto == null ? "" : texto.strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Lee la cabecera Authorization: Basic usuario:contraseña (CDU1). */
    private Optional<Sesion> autenticar(HttpExchange exchange) {
        String cabecera = exchange.getRequestHeaders().getFirst("Authorization");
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

    private void enviarRespuesta(HttpExchange exchange, int codigo, String mensaje)
            throws IOException {
        byte[] respuesta = mensaje.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(codigo, respuesta.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(respuesta);
        }
    }

    private Map<String, String> parsearQuery(String query) {
        Map<String, String> result = new HashMap<>();
        if (query == null || query.isEmpty()) {
            return result;
        }
        for (String param : query.split("&")) {
            String[] entry = param.split("=", 2);
            if (entry.length > 1) {
                result.put(URLDecoder.decode(entry[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(entry[1], StandardCharsets.UTF_8));
            }
        }
        return result;
    }

    public static HttpServer crearServidor(int puerto) throws IOException {
        return crearServidor(puerto, new FuentesEstadoHttp());
    }

    public static HttpServer crearServidor(int puerto, IFuentesEstado fuentes)
            throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", puerto), 0);
        server.createContext("/estado-solicitudes", new EstadoSolicitudesHttpServer(
                new EstadoSolicitudesServiceImpl(fuentes),
                new AutenticacionServiceImpl(),
                new RolesServiceImpl(new RepositorioRolesEnMemoria())));
        return server;
    }

    public static void main(String[] args) throws Exception {
        HttpServer server = crearServidor(Integer.getInteger("estadosolicitudes.puerto", 8093));
        server.start();
        System.out.println("Estado de solicitudes: http://127.0.0.1:"
                + server.getAddress().getPort() + "/estado-solicitudes");
    }
}
