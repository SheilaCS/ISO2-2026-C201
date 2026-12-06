package com.sescam.radiodiagnostico.informesoperativos;

import com.sescam.radiodiagnostico.autenticacion.CredencialesServicio;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Obtiene los datos del CDU20 consultando por HTTP los servidores de los que
 * depende el RF16, sin modificarlos:
 * - agendas (CDU6, RF14):         GET /agendas/consultar?idMedico=
 * - citas (CDU3, RF13):           GET /citas/consultar?id=   (identificadores consecutivos desde 1)
 * - listas de espera (CDU15, RF15): GET /listaespera          (credenciales del administrativo)
 *
 * Los puertos se toman de las mismas propiedades que usa cada servidor.
 */
public class FuentesOperativasHttp implements IFuentesOperativas {

    private static final Pattern HORARIO = Pattern.compile(
            "(?m)^Horario\\s+(\\d+)\\s*\\|\\s*Fecha:\\s*(\\S+)\\s*\\|\\s*Inicio:\\s*(\\S+)\\s*\\|\\s*Fin:\\s*(\\S+)\\s*$");
    private static final Pattern ID_SOLICITUD = Pattern.compile("(?m)^ID solicitud:\\s*(\\d+)\\s*$");
    private static final Pattern FECHA = Pattern.compile("(?m)^Fecha:\\s*(\\S+)\\s*$");
    private static final Pattern HORA = Pattern.compile("(?m)^Hora:\\s*(\\S+)\\s*$");
    private static final Pattern ESTADO = Pattern.compile("(?m)^Estado:\\s*(\\S+)\\s*$");
    private static final String CITA_INEXISTENTE = "No existe una cita";

    private final String urlAgendas;
    private final String urlCitas;
    private final String urlListaEspera;
    private final int maximoCitas;
    private final HttpClient cliente = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    public FuentesOperativasHttp() {
        this("http://127.0.0.1:" + Integer.getInteger("agendas.puerto", 8081) + "/agendas",
                "http://127.0.0.1:" + Integer.getInteger("citas.puerto", 8080) + "/citas",
                "http://127.0.0.1:" + Integer.getInteger("listaespera.puerto", 8089) + "/listaespera",
                Integer.getInteger("informesoperativos.maximoCitas", 10000));
    }

    public FuentesOperativasHttp(String urlAgendas, String urlCitas, String urlListaEspera,
            int maximoCitas) {
        this.urlAgendas = urlAgendas;
        this.urlCitas = urlCitas;
        this.urlListaEspera = urlListaEspera;
        this.maximoCitas = maximoCitas;
    }

    @Override
    public List<HorarioAgenda> horariosDe(int idMedico) {
        HttpResponse<String> r = get(urlAgendas + "/consultar?idMedico=" + idMedico, CredencialesServicio.cabecera(), "agendas");
        comprobar(r, "agendas");

        List<HorarioAgenda> horarios = new ArrayList<>();
        Matcher m = HORARIO.matcher(r.body());
        while (m.find()) {
            try {
                horarios.add(new HorarioAgenda(Integer.parseInt(m.group(1)), idMedico,
                        LocalDate.parse(m.group(2)), LocalTime.parse(m.group(3)),
                        LocalTime.parse(m.group(4))));
            } catch (DateTimeParseException | NumberFormatException e) {
                throw new IllegalStateException("Respuesta no válida del servidor de agendas");
            }
        }
        return horarios;
    }

    /**
     * El servidor de citas no ofrece un listado completo, pero asigna los
     * identificadores de forma consecutiva desde 1 y nunca los borra (las
     * citas canceladas se conservan). Se consultan uno a uno hasta encontrar
     * el primero que no existe.
     */
    @Override
    public List<CitaOperativa> citas() {
        List<CitaOperativa> citas = new ArrayList<>();
        for (int id = 1; id <= maximoCitas; id++) {
            HttpResponse<String> r = get(urlCitas + "/consultar?id=" + id, CredencialesServicio.cabecera(), "citas");
            comprobar(r, "citas");
            String cuerpo = r.body();
            if (cuerpo.startsWith(CITA_INEXISTENTE)) {
                break;
            }
            try {
                citas.add(new CitaOperativa(id,
                        Integer.parseInt(grupo(ID_SOLICITUD, cuerpo, "citas")),
                        LocalDate.parse(grupo(FECHA, cuerpo, "citas")),
                        LocalTime.parse(grupo(HORA, cuerpo, "citas")),
                        grupo(ESTADO, cuerpo, "citas")));
            } catch (DateTimeParseException | NumberFormatException e) {
                throw new IllegalStateException("Respuesta no válida del servidor de citas");
            }
        }
        return citas;
    }

    @Override
    public List<SolicitudPendiente> listaEspera(String autorizacion) {
        HttpResponse<String> r = get(urlListaEspera, autorizacion, "listas de espera");
        comprobar(r, "listas de espera");

        List<SolicitudPendiente> lista = new ArrayList<>();
        for (String linea : r.body().split("\\R")) {
            if (linea.isBlank()) {
                continue;
            }
            // idSolicitud;idPaciente;tipoPrueba;prioridad;fechaSolicitud
            String[] campos = linea.split(";", -1);
            try {
                lista.add(new SolicitudPendiente(Integer.parseInt(campos[0].strip()),
                        campos[3].strip(), LocalDate.parse(campos[4].strip())));
            } catch (ArrayIndexOutOfBoundsException | NumberFormatException
                    | DateTimeParseException e) {
                throw new IllegalStateException(
                        "Respuesta no válida del servidor de listas de espera");
            }
        }
        return lista;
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

    private static String grupo(Pattern patron, String texto, String servidor) {
        Matcher m = patron.matcher(texto);
        if (!m.find()) {
            throw new IllegalStateException("Respuesta no válida del servidor de " + servidor);
        }
        return m.group(1);
    }
}
