package com.sescam.radiodiagnostico.estadisticas;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.sescam.radiodiagnostico.autenticacion.AutenticacionServiceImpl;
import com.sescam.radiodiagnostico.autenticacion.IAutenticacionService;
import com.sescam.radiodiagnostico.autenticacion.Sesion;
import com.sescam.radiodiagnostico.autenticacion.Rol;
import com.sescam.radiodiagnostico.roles.IRolesService;
import com.sescam.radiodiagnostico.roles.Permiso;
import com.sescam.radiodiagnostico.roles.RepositorioRolesEnMemoria;
import com.sescam.radiodiagnostico.roles.RolesServiceImpl;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

public class EstadisticasHttpServer implements HttpHandler {

    private final IEstadisticasService servicio;
    private final IAutenticacionService autenticacion;
    private final IRolesService roles;

    public EstadisticasHttpServer(
            IEstadisticasService servicio,
            IAutenticacionService autenticacion,
            IRolesService roles) {

        this.servicio = servicio;
        this.autenticacion = autenticacion;
        this.roles = roles;
    }

    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

        try {

            String metodo = exchange.getRequestMethod();

            String ruta = exchange.getRequestURI()
                    .getPath();

            if ("GET".equals(metodo)
                    && ruta.equals("/estadisticas")) {

                enviarRespuesta(exchange, 200,
                        "Servidor de estadísticas SESCAM funcionando");

                return;
            }

            boolean global =
                    ruta.equals("/estadisticas/globales");

            if (!"GET".equals(metodo)
                    || (!ruta.equals("/estadisticas/medico")
                        && !global)) {

                enviarRespuesta(exchange, 404,
                        "No encontrado");

                return;
            }

            Optional<Sesion> sesion =
                    autenticar(exchange);

            if (sesion.isEmpty()) {

                exchange.getResponseHeaders().set(
                        "WWW-Authenticate",
                        "Basic realm=\"estadisticas\", charset=\"UTF-8\"");

                enviarRespuesta(exchange, 401,
                        "Credenciales incorrectas");

                return;
            }

            // IT21: acceso exclusivo del administrador.
            if (global && roles.consultarRol(
                    sesion.get().identificador())
                    != Rol.ADMINISTRADOR) {

                enviarRespuesta(exchange, 403,
                        "Acceso reservado a administradores");

                return;
            }

            // Permisos originales de la IT19.
            if (!global && !roles.tienePermiso(
                    sesion.get().identificador(),
                    Permiso.SOLICITAR_PRUEBAS)) {

                enviarRespuesta(exchange, 403,
                        "Acceso denegado: se requiere el permiso SOLICITAR_PRUEBAS");

                return;
            }

            Map<String, String> p = parsearQuery(
                    exchange.getRequestURI().getRawQuery());

            LocalDate desde;
            LocalDate hasta;

            try {

                desde = leerFecha(p.get("desde"));

                hasta = leerFecha(p.get("hasta"));

            } catch (DateTimeParseException e) {

                enviarRespuesta(exchange, 400,
                        "Las fechas deben tener el formato AAAA-MM-DD");

                return;
            }

            String autorizacion = exchange
                    .getRequestHeaders()
                    .getFirst("Authorization");

            if (global) {

                // IT21: estadísticas globales.
                EstadisticasMedico resultado =
                        servicio.calcularGlobales(
                                autorizacion, desde, hasta);

                enviarRespuesta(exchange, 200,

                        "totalSolicitudes="
                        + resultado.totalSolicitudes()

                        + "&realizadas="
                        + resultado.realizadas()

                        + "&conIncidencia="
                        + resultado.conIncidencia());

            } else {

                // IT19: estadísticas individuales.
                EstadisticasMedico resultado =
                        servicio.calcular(
                                autorizacion, desde, hasta);

                enviarRespuesta(exchange, 200,
                        resultado.texto());
            }

        } catch (IllegalArgumentException e) {

            enviarRespuesta(exchange, 400,
                    e.getMessage());

        } catch (IllegalStateException e) {

            enviarRespuesta(exchange, 503,
                    e.getMessage());

        } catch (RuntimeException e) {

            enviarRespuesta(exchange, 500,
                    "Error interno del servidor");

        } finally {

            exchange.close();
        }
    }

    private static LocalDate leerFecha(String texto) {

        return texto == null || texto.isBlank()
                ? null : LocalDate.parse(texto.strip());
    }

    private Optional<Sesion> autenticar(
            HttpExchange exchange) {

        String cabecera = exchange.getRequestHeaders()
                .getFirst("Authorization");

        if (cabecera == null || !cabecera.regionMatches(
                true, 0, "Basic ", 0, 6)) {

            return Optional.empty();
        }

        byte[] contenido;

        try {

            contenido = Base64.getDecoder()
                    .decode(cabecera.substring(6).trim());

        } catch (IllegalArgumentException e) {

            return Optional.empty();
        }

        char[] clave = null;

        try {

            String texto = new String(
                    contenido,
                    StandardCharsets.UTF_8);

            int separador = texto.indexOf(':');

            if (separador <= 0) {

                return Optional.empty();
            }

            clave = texto.substring(separador + 1)
                    .toCharArray();

            return autenticacion.iniciarSesion(
                    texto.substring(0, separador), clave);

        } finally {

            Arrays.fill(contenido, (byte) 0);

            if (clave != null) {

                Arrays.fill(clave, '\0');
            }
        }
    }

    private void enviarRespuesta(
            HttpExchange exchange,
            int codigo,
            String mensaje) throws IOException {

        byte[] respuesta = mensaje.getBytes(
                StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "text/plain; charset=UTF-8");

        exchange.sendResponseHeaders(
                codigo, respuesta.length);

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

                result.put(
                        URLDecoder.decode(
                                entry[0],
                                StandardCharsets.UTF_8),

                        URLDecoder.decode(
                                entry[1],
                                StandardCharsets.UTF_8));
            }
        }

        return result;
    }

    public static HttpServer crearServidor(int puerto)
            throws IOException {

        return crearServidor(
                puerto, new FuentesEstadisticasHttp());
    }

    public static HttpServer crearServidor(
            int puerto, IFuentesEstadisticas fuentes)
            throws IOException {

        HttpServer server = HttpServer.create(
                new InetSocketAddress(
                        "127.0.0.1", puerto), 0);

        server.createContext("/estadisticas",
                new EstadisticasHttpServer(
                        new EstadisticasServiceImpl(fuentes),
                        new AutenticacionServiceImpl(),
                        new RolesServiceImpl(
                                new RepositorioRolesEnMemoria())));

        return server;
    }

    public static void main(String[] args)
            throws Exception {

        HttpServer server = crearServidor(
                Integer.getInteger(
                        "estadisticas.puerto", 8098));

        server.start();

        System.out.println(
                "Estadísticas del médico: http://127.0.0.1:"
                + server.getAddress().getPort()
                + "/estadisticas");
    }
}