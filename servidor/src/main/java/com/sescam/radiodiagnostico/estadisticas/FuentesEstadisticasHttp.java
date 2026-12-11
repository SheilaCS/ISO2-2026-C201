package com.sescam.radiodiagnostico.estadisticas;

import com.sescam.radiodiagnostico.autenticacion.CredencialesServicio;
import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FuentesEstadisticasHttp implements IFuentesEstadisticas {

    private static final Pattern INICIO_SOLICITUD =
            Pattern.compile("(?m)^(?=Solicitud \\d+\\s*$)");

    private static final Pattern ID_SOLICITUD_BLOQUE =
            Pattern.compile("(?m)^Solicitud (\\d+)\\s*$");

    private static final Pattern PACIENTE =
            Pattern.compile("(?m)^Paciente:\\s*(\\d+)\\s*$");

    private static final Pattern TIPO =
            Pattern.compile("(?m)^Tipo de prueba:\\s*(.+?)\\s*$");

    private static final Pattern PRIORIDAD =
            Pattern.compile("(?m)^Prioridad:\\s*(\\S+)\\s*$");

    private static final Pattern FECHA =
            Pattern.compile("(?m)^Fecha:\\s*(\\d{4}-\\d{2}-\\d{2})");

    private static final Pattern ID_CITA_LISTA =
            Pattern.compile("(?m)^Cita\\s+(\\d+)\\s*\\|");

    private static final Pattern ID_SOLICITUD_CITA =
            Pattern.compile("(?m)^ID solicitud:\\s*(\\d+)\\s*$");

    private static final Pattern ESTADO =
            Pattern.compile("(?m)^Estado:\\s*(\\S+)\\s*$");

    private final String urlSolicitudes;
    private final String urlCitas;
    private final String urlRealizaciones;

    private final HttpClient cliente = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    public FuentesEstadisticasHttp() {

        this(
            "http://127.0.0.1:"
                + Integer.getInteger("solicitudes.puerto", 8083)
                + "/solicitudes",

            "http://127.0.0.1:"
                + Integer.getInteger("citas.puerto", 8080)
                + "/citas",

            "http://127.0.0.1:"
                + Integer.getInteger("realizacion.puerto", 8086)
                + "/realizaciones"
        );
    }

    public FuentesEstadisticasHttp(
            String urlSolicitudes,
            String urlCitas,
            String urlRealizaciones) {

        this.urlSolicitudes = urlSolicitudes;
        this.urlCitas = urlCitas;
        this.urlRealizaciones = urlRealizaciones;
    }

    @Override
    public List<SolicitudMedico> solicitudesDelMedico(
            String autorizacion) {

        return consultarSolicitudes(
                autorizacion, "/mias");
    }

    // IT21: consulta global de solicitudes.
    @Override
    public List<SolicitudMedico> solicitudesGlobales(
            String autorizacion) {

        return consultarSolicitudes(
                autorizacion, "/globales");
    }

    private List<SolicitudMedico> consultarSolicitudes(
            String autorizacion, String ruta) {

        HttpResponse<String> r = get(
                urlSolicitudes + ruta,
                autorizacion, "solicitudes");

        comprobar(r, "solicitudes");

        List<SolicitudMedico> lista = new ArrayList<>();

        for (String bloque :
                INICIO_SOLICITUD.split(r.body().strip())) {

            if (bloque.isBlank()) {
                continue;
            }

            lista.add(new SolicitudMedico(

                    Integer.parseInt(grupo(
                            ID_SOLICITUD_BLOQUE,
                            bloque, "solicitudes")),

                    Integer.parseInt(grupo(
                            PACIENTE,
                            bloque, "solicitudes")),

                    grupo(TIPO, bloque, "solicitudes"),

                    grupo(PRIORIDAD, bloque, "solicitudes"),

                    fecha(grupo(FECHA,
                            bloque, "solicitudes"),
                            "solicitudes")
            ));
        }

        return lista;
    }

    @Override
    public List<CitaMedico> citasDePaciente(int idPaciente) {

        // Se incorporan las credenciales de servicio de develop.
        HttpResponse<String> lista = get(
                urlCitas + "/paciente?paciente=" + idPaciente,
                CredencialesServicio.cabecera(), "citas");

        comprobar(lista, "citas");

        List<CitaMedico> citas = new ArrayList<>();

        Matcher ids = ID_CITA_LISTA.matcher(lista.body());

        while (ids.find()) {

            int idCita = Integer.parseInt(ids.group(1));

            // Autenticación para consultar una cita concreta.
            HttpResponse<String> r = get(
                    urlCitas + "/consultar?id=" + idCita,
                    CredencialesServicio.cabecera(), "citas");

            comprobar(r, "citas");

            if (!ID_SOLICITUD_CITA.matcher(r.body()).find()) {
                continue;
            }

            citas.add(new CitaMedico(

                    idCita,

                    Integer.parseInt(grupo(
                            ID_SOLICITUD_CITA,
                            r.body(), "citas")),

                    fecha(grupo(
                            FECHA, r.body(), "citas"),
                            "citas"),

                    grupo(ESTADO, r.body(), "citas")
            ));
        }

        return citas;
    }

    @Override
    public List<RealizacionMedico> realizaciones(
            String autorizacion) {

        return consultarRealizaciones(
                autorizacion, "");
    }

    // IT21: consulta global de realizaciones.
    @Override
    public List<RealizacionMedico> realizacionesGlobales(
            String autorizacion) {

        return consultarRealizaciones(
                autorizacion, "/globales");
    }

    private List<RealizacionMedico> consultarRealizaciones(
            String autorizacion, String ruta) {

        HttpResponse<String> r = get(
                urlRealizaciones + ruta,
                autorizacion, "realizaciones");

        comprobar(r, "realizaciones");

        List<RealizacionMedico> lista = new ArrayList<>();

        for (String linea : r.body().split("\\R")) {

            if (linea.isBlank()) {
                continue;
            }

            Map<String, String> datos =
                    leerFormulario(linea);

            try {

                lista.add(new RealizacionMedico(

                        Integer.parseInt(
                                datos.get("idSolicitud")),

                        LocalDate.parse(
                                datos.get("fechaRealizacion")),

                        datos.getOrDefault("estado", "")
                ));

            } catch (NumberFormatException
                    | DateTimeParseException
                    | NullPointerException e) {

                throw new IllegalStateException(
                        "Respuesta no válida del servidor de realizaciones");
            }
        }

        return lista;
    }

    private HttpResponse<String> get(
            String url,
            String autorizacion,
            String servidor) {

        HttpRequest.Builder peticion =
                HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(5))
                        .GET();

        if (autorizacion != null
                && !autorizacion.isBlank()) {

            peticion.header(
                    "Authorization", autorizacion);
        }

        try {

            return cliente.send(
                    peticion.build(),
                    HttpResponse.BodyHandlers.ofString(
                            StandardCharsets.UTF_8));

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Servidor de " + servidor
                    + " no disponible");

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Servidor de " + servidor
                    + " no disponible");
        }
    }

    private static void comprobar(
            HttpResponse<String> r,
            String servidor) {

        if (r.statusCode() == 401
                || r.statusCode() == 403) {

            throw new IllegalStateException(
                    "El servidor de " + servidor
                    + " ha rechazado al usuario ("
                    + r.statusCode() + ")");
        }

        if (r.statusCode() != 200) {

            throw new IllegalStateException(
                    "Servidor de " + servidor
                    + " no disponible");
        }
    }

    private static String grupo(
            Pattern patron,
            String texto,
            String servidor) {

        Matcher m = patron.matcher(texto);

        if (!m.find()) {

            throw new IllegalStateException(
                    "Respuesta no válida del servidor de "
                    + servidor);
        }

        return m.group(1);
    }

    private static LocalDate fecha(
            String texto, String servidor) {

        try {

            return LocalDate.parse(texto);

        } catch (DateTimeParseException e) {

            throw new IllegalStateException(
                    "Respuesta no válida del servidor de "
                    + servidor);
        }
    }

    private static Map<String, String> leerFormulario(
            String texto) {

        Map<String, String> datos = new HashMap<>();

        for (String par : texto.split("&")) {

            String[] partes = par.split("=", 2);

            if (partes.length == 2) {

                datos.put(
                        URLDecoder.decode(
                                partes[0],
                                StandardCharsets.UTF_8),

                        URLDecoder.decode(
                                partes[1],
                                StandardCharsets.UTF_8));
            }
        }

        return datos;
    }
}