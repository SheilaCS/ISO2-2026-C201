package com.sescam.radiodiagnostico.estadosolicitudes;

import com.sescam.radiodiagnostico.autenticacion.CredencialesServicio;
import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Obtiene los datos del CDU14 consultando por HTTP los servidores de los
 * que depende el RF08, sin modificarlos:
 * - solicitudes (CDU2):     GET /solicitudes/consultar?id=      (credenciales del médico)
 * - citas (CDU3):           GET /citas/paciente?paciente=  y  GET /citas/consultar?id=
 * - realizaciones (CDU7):   GET /realizaciones?idCita=          (credenciales del médico)
 * - agendas (CDU6):         GET /agendas/consultar?idMedico=
 *
 * Los puertos se toman de las mismas propiedades que usa cada servidor.
 */
public class FuentesEstadoHttp implements IFuentesEstado {

    private static final Pattern PACIENTE = Pattern.compile("(?m)^Paciente:\\s*(\\d+)\\s*$");
    private static final Pattern ID_CITA_LISTA = Pattern.compile("(?m)^Cita\\s+(\\d+)\\s*\\|");
    private static final Pattern ID_SOLICITUD = Pattern.compile("(?m)^ID solicitud:\\s*(\\d+)\\s*$");
    private static final Pattern FECHA = Pattern.compile("(?m)^Fecha:\\s*(\\S+)\\s*$");
    private static final Pattern HORA = Pattern.compile("(?m)^Hora:\\s*(\\S+)\\s*$");
    private static final Pattern ESTADO = Pattern.compile("(?m)^Estado:\\s*(\\S+)\\s*$");

    private final String urlSolicitudes;
    private final String urlCitas;
    private final String urlRealizaciones;
    private final String urlAgendas;
    private final HttpClient cliente = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    public FuentesEstadoHttp() {
        this("http://127.0.0.1:" + Integer.getInteger("solicitudes.puerto", 8083) + "/solicitudes",
                "http://127.0.0.1:" + Integer.getInteger("citas.puerto", 8080) + "/citas",
                "http://127.0.0.1:" + Integer.getInteger("realizacion.puerto", 8086) + "/realizaciones",
                "http://127.0.0.1:" + Integer.getInteger("agendas.puerto", 8081) + "/agendas");
    }

    public FuentesEstadoHttp(String urlSolicitudes, String urlCitas,
            String urlRealizaciones, String urlAgendas) {
        this.urlSolicitudes = urlSolicitudes;
        this.urlCitas = urlCitas;
        this.urlRealizaciones = urlRealizaciones;
        this.urlAgendas = urlAgendas;
    }

    @Override
    public Optional<SolicitudConsultada> consultarSolicitud(int idSolicitud, String autorizacion) {
        HttpResponse<String> r = get(urlSolicitudes + "/consultar?id=" + idSolicitud,
                autorizacion, "solicitudes");
        if (r.statusCode() == 404) {
            return Optional.empty();
        }
        comprobar(r, "solicitudes");
        Matcher m = PACIENTE.matcher(r.body());
        if (!m.find()) {
            throw new IllegalStateException("Respuesta no válida del servidor de solicitudes");
        }
        return Optional.of(new SolicitudConsultada(idSolicitud,
                Integer.parseInt(m.group(1)), r.body().strip()));
    }

    @Override
    public List<CitaSolicitud> citasDePaciente(int idPaciente) {
        HttpResponse<String> lista = get(urlCitas + "/paciente?paciente=" + idPaciente,
                CredencialesServicio.cabecera(), "citas");
        comprobar(lista, "citas");

        List<CitaSolicitud> citas = new ArrayList<>();
        Matcher ids = ID_CITA_LISTA.matcher(lista.body());
        while (ids.find()) {
            int idCita = Integer.parseInt(ids.group(1));
            HttpResponse<String> r = get(urlCitas + "/consultar?id=" + idCita, CredencialesServicio.cabecera(), "citas");
            comprobar(r, "citas");
            Matcher solicitud = ID_SOLICITUD.matcher(r.body());
            if (solicitud.find()) {
                citas.add(new CitaSolicitud(idCita, Integer.parseInt(solicitud.group(1)),
                        grupo(FECHA, r.body()), grupo(HORA, r.body()), grupo(ESTADO, r.body())));
            }
        }
        return citas;
    }

    @Override
    public Optional<RealizacionSolicitud> realizacionDeCita(int idCita, String autorizacion) {
        HttpResponse<String> r = get(urlRealizaciones + "?idCita=" + idCita,
                autorizacion, "realizaciones");
        if (r.statusCode() == 404) {
            return Optional.empty();
        }
        comprobar(r, "realizaciones");
        Map<String, String> datos = leerFormulario(r.body());
        return Optional.of(new RealizacionSolicitud(
                datos.getOrDefault("fechaRealizacion", "?"),
                datos.getOrDefault("estado", "?")));
    }

    @Override
    public String agendaDeMedico(int idMedico) {
        HttpResponse<String> r = get(urlAgendas + "/consultar?idMedico=" + idMedico,
                CredencialesServicio.cabecera(), "agendas");
        comprobar(r, "agendas");
        return r.body().strip();
    }

    private HttpResponse<String> get(String url, String autorizacion, String servidor) {
        HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(5))
                .GET();
        if (autorizacion != null && !autorizacion.isBlank()) {
            peticion.header("Authorization", autorizacion);
        }
        try {
            return cliente.send(peticion.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Servidor de " + servidor + " no disponible");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Servidor de " + servidor + " no disponible");
        }
    }

    private static void comprobar(HttpResponse<String> r, String servidor) {
        if (r.statusCode() == 401 || r.statusCode() == 403) {
            throw new IllegalStateException("El servidor de " + servidor
                    + " ha rechazado al usuario (" + r.statusCode() + ")");
        }
        if (r.statusCode() != 200) {
            throw new IllegalStateException("Servidor de " + servidor + " no disponible");
        }
    }

    private static String grupo(Pattern patron, String texto) {
        Matcher m = patron.matcher(texto);
        return m.find() ? m.group(1) : "?";
    }

    private static Map<String, String> leerFormulario(String texto) {
        Map<String, String> datos = new HashMap<>();
        for (String par : texto.split("&")) {
            String[] partes = par.split("=", 2);
            if (partes.length == 2) {
                datos.put(URLDecoder.decode(partes[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(partes[1], StandardCharsets.UTF_8));
            }
        }
        return datos;
    }
}
