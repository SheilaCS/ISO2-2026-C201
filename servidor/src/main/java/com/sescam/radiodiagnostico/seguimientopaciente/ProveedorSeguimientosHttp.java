package com.sescam.radiodiagnostico.seguimientopaciente;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Obtiene los seguimientos de un paciente del servidor del CDU16 (RF07):
 * {@code GET /seguimientos?paciente=N}, sin modificar ese módulo.
 *
 * El servidor de seguimientos solo admite usuarios con el permiso
 * SOLICITAR_PRUEBAS, que el paciente no tiene. Por eso se consulta con una
 * cuenta de servicio, igual que hace el CDU12 con el servidor de
 * realizaciones. Se configura con las propiedades
 * {@code seguimientopaciente.servicio.usuario} y
 * {@code seguimientopaciente.servicio.clave} (por defecto, la de la demo).
 */
public class ProveedorSeguimientosHttp implements ISeguimientosProveedor {

    private static final Pattern INICIO = Pattern.compile("^Seguimiento (\\d+)$");
    private static final Pattern REVISION = Pattern.compile(
            "^- Revisión (\\d+): (\\S+) \\| (?:solicitud (\\d+)|.*)$");
    private static final Pattern MESES = Pattern.compile("cada (\\d+) mes");

    private final String urlSeguimientos;
    private final String autorizacion;
    private final HttpClient cliente = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    public ProveedorSeguimientosHttp() {
        this("http://127.0.0.1:" + Integer.getInteger("seguimientos.puerto", 8095)
                        + "/seguimientos",
                System.getProperty("seguimientopaciente.servicio.usuario", "medico.demo"),
                System.getProperty("seguimientopaciente.servicio.clave", "demo"));
    }

    public ProveedorSeguimientosHttp(String urlSeguimientos, String usuario, String clave) {
        this.urlSeguimientos = urlSeguimientos;
        this.autorizacion = "Basic " + Base64.getEncoder().encodeToString(
                (usuario + ":" + clave).getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public List<SeguimientoPaciente> seguimientosDe(int idPaciente) {
        HttpRequest peticion = HttpRequest.newBuilder(
                        URI.create(urlSeguimientos + "?paciente=" + idPaciente))
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", autorizacion)
                .GET()
                .build();
        HttpResponse<String> respuesta;
        try {
            respuesta = cliente.send(peticion,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Servidor de seguimientos no disponible");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Servidor de seguimientos no disponible");
        }
        if (respuesta.statusCode() != 200) {
            throw new IllegalStateException("El servidor de seguimientos ha respondido "
                    + respuesta.statusCode());
        }
        return leer(respuesta.body());
    }

    /**
     * Interpreta el texto que devuelve el CDU16. Cada seguimiento empieza
     * con la línea "Seguimiento N" y sus revisiones con "- Revisión K: fecha | ...".
     */
    static List<SeguimientoPaciente> leer(String texto) {
        List<SeguimientoPaciente> lista = new ArrayList<>();
        Borrador actual = null;
        for (String linea : texto.split("\\R")) {
            String l = linea.strip();
            Matcher inicio = INICIO.matcher(l);
            if (inicio.matches()) {
                if (actual != null) {
                    lista.add(actual.crear());
                }
                actual = new Borrador(Integer.parseInt(inicio.group(1)));
            } else if (actual != null) {
                actual.leer(l);
            }
        }
        if (actual != null) {
            lista.add(actual.crear());
        }
        return lista;
    }

    /** Datos de un seguimiento mientras se lee su texto. */
    private static final class Borrador {
        private final int id;
        private int idPaciente;
        private String medico = "";
        private String tipoPrueba = "";
        private String indicacion = "";
        private String prioridad = "";
        private int meses;
        private LocalDate prescripcion;
        private final List<RevisionPaciente> revisiones = new ArrayList<>();

        Borrador(int id) {
            this.id = id;
        }

        void leer(String l) {
            if (l.startsWith("Paciente: ")) {
                idPaciente = Integer.parseInt(valor(l));
            } else if (l.startsWith("Médico: ")) {
                medico = valor(l);
            } else if (l.startsWith("Tipo de prueba: ")) {
                tipoPrueba = valor(l);
            } else if (l.startsWith("Indicación clínica: ")) {
                indicacion = valor(l);
            } else if (l.startsWith("Prioridad: ")) {
                prioridad = valor(l);
            } else if (l.startsWith("Periodicidad: ")) {
                Matcher m = MESES.matcher(l);
                meses = m.find() ? Integer.parseInt(m.group(1)) : 0;
            } else if (l.startsWith("Prescrito el: ")) {
                prescripcion = fecha(valor(l));
            } else {
                Matcher r = REVISION.matcher(l);
                if (r.matches()) {
                    revisiones.add(new RevisionPaciente(Integer.parseInt(r.group(1)),
                            fecha(r.group(2)),
                            r.group(3) == null ? null : Integer.valueOf(r.group(3))));
                }
            }
        }

        SeguimientoPaciente crear() {
            return new SeguimientoPaciente(id, idPaciente, medico, tipoPrueba, indicacion,
                    prioridad, meses, prescripcion, revisiones);
        }

        private static String valor(String l) {
            return l.substring(l.indexOf(':') + 1).strip();
        }

        private static LocalDate fecha(String texto) {
            try {
                return LocalDate.parse(texto);
            } catch (DateTimeParseException e) {
                throw new IllegalStateException("Fecha no válida en el servidor de seguimientos");
            }
        }
    }
}
