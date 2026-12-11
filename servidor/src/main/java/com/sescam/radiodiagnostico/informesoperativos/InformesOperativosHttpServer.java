package com.sescam.radiodiagnostico.informesoperativos;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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

/**
 * Servidor HTTP de informes operativos (CDU20, RF16).
 *
 * Incluye las consultas globales de cancelaciones,
 * ocupación y esperas para administradores (CDU21, RF21).
 */
public class InformesOperativosHttpServer implements HttpHandler {

    private static final String BASE = "/informes-operativos";

    // Rutas para la IT21.
    private static final String CANCELACIONES_GLOBALES =
            BASE + "/globales/cancelaciones";

    private static final String OCUPACION_GLOBAL =
            BASE + "/globales/ocupacion";

    private static final String ESPERAS_GLOBALES =
            BASE + "/globales/esperas";

    private static final Set<String> INFORMES = Set.of(
            BASE + "/ocupacion",
            BASE + "/esperas",
            BASE + "/cancelaciones",
            BASE + "/completo",
            CANCELACIONES_GLOBALES,
            OCUPACION_GLOBAL,
            ESPERAS_GLOBALES);

    private final IInformesOperativosService servicio;
    private final IAutenticacionService autenticacion;
    private final IRolesService roles;

    public InformesOperativosHttpServer(
            IInformesOperativosService servicio,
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
            String ruta = exchange.getRequestURI().getPath();

            if ("GET".equals(metodo) && ruta.equals(BASE)) {

                enviarRespuesta(exchange, 200,
                        "Servidor de informes operativos SESCAM funcionando");

                return;
            }

            if (!"GET".equals(metodo)
                    || !INFORMES.contains(ruta)) {

                enviarRespuesta(exchange, 404,
                        "No encontrado");

                return;
            }

            Optional<Sesion> sesion = autenticar(exchange);

            if (sesion.isEmpty()) {

                exchange.getResponseHeaders().set(
                        "WWW-Authenticate",
                        "Basic realm=\"informes-operativos\", charset=\"UTF-8\"");

                enviarRespuesta(exchange, 401,
                        "Credenciales incorrectas");

                return;
            }

            // IT21: consultas exclusivas para administradores.
            if (ruta.equals(CANCELACIONES_GLOBALES)
                    || ruta.equals(OCUPACION_GLOBAL)
                    || ruta.equals(ESPERAS_GLOBALES)) {

                if (roles.consultarRol(
                        sesion.get().identificador())
                        != Rol.ADMINISTRADOR) {

                    enviarRespuesta(exchange, 403,
                            "Acceso denegado: se requiere el rol ADMINISTRADOR");

                    return;
                }

                // IT21: consulta global de tiempos de espera.
                if (ruta.equals(ESPERAS_GLOBALES)) {

                    String autorizacion = exchange
                            .getRequestHeaders()
                            .getFirst("Authorization");

                    InformeEsperas informe =
                            servicio.informeEsperas(autorizacion);

                    enviarRespuesta(exchange, 200,
                            "fecha=" + informe.fecha()
                            + "&total=" + informe.total()
                            + "&mediaDias=" + informe.mediaDias()
                            + "&maximoDias=" + informe.maximoDias());

                    return;
                }

                Map<String, String> p = parsearQuery(
                        exchange.getRequestURI().getRawQuery());

                // IT21: consulta de ocupación.
                if (ruta.equals(OCUPACION_GLOBAL)) {

                    InformeOcupacion informe =
                            servicio.informeOcupacion(
                                    periodo(p),
                                    medicos(p.get("medicos")));

                    enviarRespuesta(exchange, 200,
                            "totalHorarios="
                            + informe.totalHorarios()
                            + "&totalOcupados="
                            + informe.totalOcupados()
                            + "&porcentaje="
                            + informe.porcentajeTotal()
                            + "&alcance=MEDICOS_INDICADOS"
                            + "&metodo=COINCIDENCIA_HORARIA");

                    return;
                }

                // IT21: consulta global de cancelaciones.
                InformeCancelaciones informe =
                        servicio.informeCancelaciones(
                                periodo(p));

                enviarRespuesta(exchange, 200,
                        "total=" + informe.total()
                        + "&canceladas="
                        + informe.canceladas()
                        + "&cambiosSolicitados="
                        + informe.cambiosSolicitados());

                return;
            }

            // Permisos originales de la IT20.
            if (!roles.tienePermiso(
                    sesion.get().identificador(),
                    Permiso.GESTIONAR_AGENDAS)) {

                enviarRespuesta(exchange, 403,
                        "Acceso denegado: se requiere el permiso GESTIONAR_AGENDAS");

                return;
            }

            Map<String, String> p = parsearQuery(
                    exchange.getRequestURI().getRawQuery());

            String autorizacion = exchange.getRequestHeaders()
                    .getFirst("Authorization");

            enviarRespuesta(exchange, 200,
                    generar(ruta, p, autorizacion));

        } catch (IllegalArgumentException e) {

            enviarRespuesta(exchange, 400, e.getMessage());

        } catch (IllegalStateException e) {

            enviarRespuesta(exchange, 503, e.getMessage());

        } catch (RuntimeException e) {

            enviarRespuesta(exchange, 500,
                    "Error interno del servidor");

        } finally {

            exchange.close();
        }
    }

    private String generar(
            String ruta,
            Map<String, String> p,
            String autorizacion) {

        switch (ruta) {

            case BASE + "/ocupacion":

                return servicio.informeOcupacion(
                        periodo(p),
                        medicos(p.get("medicos"))).texto();

            case BASE + "/esperas":

                return servicio.informeEsperas(
                        autorizacion).texto();

            case BASE + "/cancelaciones":

                return servicio.informeCancelaciones(
                        periodo(p)).texto();

            default:

                PeriodoInforme periodo = periodo(p);

                List<Integer> medicos =
                        medicos(p.get("medicos"));

                return servicio.informeOcupacion(
                        periodo, medicos).texto()

                        + "\n\n"

                        + servicio.informeEsperas(
                                autorizacion).texto()

                        + "\n\n"

                        + servicio.informeCancelaciones(
                                periodo).texto();
        }
    }

    private static PeriodoInforme periodo(
            Map<String, String> p) {

        return PeriodoInforme.de(
                p.get("desde"), p.get("hasta"));
    }

    /**
     * Lee una lista de identificadores de médicos.
     */
    static List<Integer> medicos(String texto) {

        if (texto == null || texto.isBlank()) {

            throw new IllegalArgumentException(
                    "Indica al menos un médico");
        }

        List<Integer> ids = new ArrayList<>();

        for (String parte : texto.split(",")) {

            try {

                ids.add(Integer.parseInt(parte.strip()));

            } catch (NumberFormatException e) {

                throw new IllegalArgumentException(
                        "Los ID de médico deben ser enteros mayores que 0, separados por comas");
            }
        }

        return ids;
    }

    /**
     * Autenticación mediante las credenciales del CDU1.
     */
    private Optional<Sesion> autenticar(
            HttpExchange exchange) {

        String cabecera = exchange.getRequestHeaders()
                .getFirst("Authorization");

        if (cabecera == null
                || !cabecera.regionMatches(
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

            clave = texto.substring(
                    separador + 1).toCharArray();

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

        byte[] respuesta =
                mensaje.getBytes(StandardCharsets.UTF_8);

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
                puerto, new FuentesOperativasHttp());
    }

    public static HttpServer crearServidor(
            int puerto,
            IFuentesOperativas fuentes) throws IOException {

        HttpServer server = HttpServer.create(
                new InetSocketAddress(
                        "127.0.0.1", puerto), 0);

        server.createContext(
                BASE,
                new InformesOperativosHttpServer(
                        new InformesOperativosServiceImpl(fuentes),
                        new AutenticacionServiceImpl(),
                        new RolesServiceImpl(
                                new RepositorioRolesEnMemoria())));

        return server;
    }

    public static void main(String[] args)
            throws Exception {

        HttpServer server = crearServidor(
                Integer.getInteger(
                        "informesoperativos.puerto", 8097));

        server.start();

        System.out.println(
                "Informes operativos: http://127.0.0.1:"
                + server.getAddress().getPort() + BASE);
    }
}