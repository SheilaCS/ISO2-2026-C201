package com.sescam.radiodiagnostico.estadisticasglobales;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

/**
 * Servidor HTTP de estadísticas globales.
 * CDU21 - RF21.
 */
public class EstadisticasGlobalesHttpServer
        implements HttpHandler {

    private static final String BASE =
            "/estadisticas-globales";

    private static HttpServer servidorPrincipal;

    private final IEstadisticasGlobalesService servicio;

    public EstadisticasGlobalesHttpServer(
            IEstadisticasGlobalesService servicio) {

        this.servicio = servicio;
    }

    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

        try {

            String metodo = exchange.getRequestMethod();

            String ruta = exchange.getRequestURI()
                    .getPath();

            // Comprobar que el servidor funciona.
            if ("GET".equals(metodo)
                    && BASE.equals(ruta)) {

                responder(exchange, 200,
                        "Servidor de estadísticas globales funcionando");

                return;
            }

            // Comprobar la ruta.
            if (!(BASE + "/reporte").equals(ruta)) {

                responder(exchange, 404,
                        "Ruta no encontrada");

                return;
            }

            // Solo se permiten consultas GET.
            if (!"GET".equals(metodo)) {

                exchange.getResponseHeaders()
                        .set("Allow", "GET");

                responder(exchange, 405,
                        "Método no permitido");

                return;
            }

            // Recuperar las credenciales del usuario.
            String autorizacion = exchange
                    .getRequestHeaders()
                    .getFirst("Authorization");

            if (autorizacion == null
                    || autorizacion.isBlank()) {

                exchange.getResponseHeaders().set(
                        "WWW-Authenticate",
                        "Basic realm=\"estadisticas-globales\"");

                responder(exchange, 401,
                        "Debe autenticarse");

                return;
            }

            // Obtener el periodo solicitado.
            Map<String, String> parametros =
                    leerParametros(
                        exchange.getRequestURI()
                                .getRawQuery());

            LocalDate desde = leerFecha(
                    parametros.get("desde"));

            LocalDate hasta = leerFecha(
                    parametros.get("hasta"));

            // Generar el informe global.
            ReporteGlobal reporte =
                    servicio.generarReporte(
                            autorizacion, desde, hasta);

            // Devolver el informe al cliente.
            responder(exchange, 200,
                    formatearReporte(reporte));

        } catch (SecurityException e) {

            responder(exchange, 403, e.getMessage());

        } catch (DateTimeParseException e) {

            responder(exchange, 400,
                    "Las fechas deben tener el formato AAAA-MM-DD");

        } catch (IllegalArgumentException e) {

            responder(exchange, 400, e.getMessage());

        } catch (IllegalStateException e) {

            responder(exchange, 503, e.getMessage());

        } catch (RuntimeException e) {

            responder(exchange, 500,
                    "Error interno del servidor");

        } finally {

            exchange.close();
        }
    }

    /**
     * Convierte el informe global en texto para mostrarlo
     * en la interfaz gráfica del administrador.
     */
    private static String formatearReporte(
            ReporteGlobal r) {

        return "INFORME GLOBAL DE ESTADÍSTICAS SESCAM\n"
                + "=====================================\n\n"

                + "Periodo: " + r.desde()
                + " - " + r.hasta() + "\n\n"

                + "1. ESTADÍSTICAS DE PRUEBAS\n"
                + "-------------------------------------\n"

                + "Total de solicitudes: "
                + r.totalSolicitudes() + "\n"

                + "Pruebas realizadas: "
                + r.pruebasRealizadas() + "\n"

                + "Pruebas con incidencias: "
                + r.pruebasConIncidencias() + "\n\n"

                + "2. ESTADÍSTICAS DE CITAS\n"
                + "-------------------------------------\n"

                + "Total de citas: "
                + r.totalCitas() + "\n"

                + "Citas canceladas: "
                + r.citasCanceladas() + "\n"

                + "Cambios solicitados: "
                + r.cambiosSolicitados() + "\n"

                + "Porcentaje de cancelaciones: "
                + decimal(r.porcentajeCancelaciones())
                + " %\n\n"

                + "3. OCUPACIÓN DE AGENDAS\n"
                + "-------------------------------------\n"

                + "Total de horarios: "
                + r.totalHorarios() + "\n"

                + "Horarios ocupados: "
                + r.totalOcupados() + "\n"

                + "Porcentaje de ocupación estimado: "
                + decimal(r.porcentajeOcupacion())
                + " %\n"

                + "Alcance: "
                + r.alcanceOcupacion() + "\n"

                + "Método de cálculo: "
                + r.metodoOcupacion() + "\n\n"

                + "4. TIEMPOS DE ESPERA ACTUALES\n"
                + "-------------------------------------\n"

                + "Fecha de consulta: "
                + r.fechaConsultaEsperas() + "\n"

                + "Solicitudes pendientes: "
                + r.solicitudesPendientes() + "\n"

                + "Tiempo medio de espera: "
                + decimal(r.tiempoMedioEspera())
                + " días\n"

                + "Tiempo máximo de espera: "
                + r.tiempoMaximoEspera()
                + " días\n\n"

                + "5. AUDITORÍA Y SEGURIDAD\n"
                + "-------------------------------------\n"

                + "Actividades registradas: "
                + r.actividadesRegistradas() + "\n"

                + "Accesos denegados: "
                + r.accesosDenegados() + "\n\n"

                + "=====================================\n"
                + "FIN DEL INFORME";
    }

    private static String decimal(double valor) {

        return String.format(
                Locale.ROOT, "%.2f", valor);
    }

    private static LocalDate leerFecha(String texto) {

        if (texto == null || texto.isBlank()) {

            throw new IllegalArgumentException(
                    "Debe introducir ambas fechas");
        }

        return LocalDate.parse(texto.strip());
    }

    private static Map<String, String> leerParametros(
            String query) {

        Map<String, String> parametros =
                new HashMap<>();

        if (query == null || query.isBlank()) {

            return parametros;
        }

        for (String parte : query.split("&")) {

            String[] par = parte.split("=", 2);

            if (par.length == 2) {

                parametros.put(
                        URLDecoder.decode(
                                par[0],
                                StandardCharsets.UTF_8),

                        URLDecoder.decode(
                                par[1],
                                StandardCharsets.UTF_8));
            }
        }

        return parametros;
    }

    private static void responder(
            HttpExchange exchange,
            int codigo,
            String mensaje) throws IOException {

        byte[] respuesta = mensaje.getBytes(
                StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "text/plain; charset=UTF-8");

        exchange.getResponseHeaders().set(
                "Cache-Control", "no-store");

        exchange.sendResponseHeaders(
                codigo, respuesta.length);

        try (OutputStream salida =
                exchange.getResponseBody()) {

            salida.write(respuesta);
        }
    }

    public static HttpServer crearServidor(int puerto)
            throws IOException {

        return crearServidor(
                puerto,
                new FuentesEstadisticasGlobalesHttp());
    }

    public static HttpServer crearServidor(
            int puerto,
            IFuentesEstadisticasGlobales fuentes)
            throws IOException {

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress(
                        "127.0.0.1", puerto), 0);

        IEstadisticasGlobalesService servicio =
                new EstadisticasGlobalesServiceImpl(
                        fuentes);

        servidor.createContext(
                BASE,
                new EstadisticasGlobalesHttpServer(
                        servicio));

        return servidor;
    }

    public static void main(String[] args)
            throws IOException {

        int puerto = Integer.getInteger(
                "estadisticasglobales.puerto", 8099);

        servidorPrincipal = crearServidor(puerto);

        servidorPrincipal.start();

        System.out.println(
                "Estadísticas globales: http://127.0.0.1:"
                + servidorPrincipal.getAddress().getPort()
                + BASE);
    }

    /**
     * Detiene el servidor principal y libera el puerto.
     */
    static void detenerServidorPrincipal() {

        if (servidorPrincipal != null) {

            servidorPrincipal.stop(0);

            servidorPrincipal = null;
        }
    }
}