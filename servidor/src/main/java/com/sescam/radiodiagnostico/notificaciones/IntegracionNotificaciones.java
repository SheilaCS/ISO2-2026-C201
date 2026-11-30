package com.sescam.radiodiagnostico.notificaciones;

import com.sescam.radiodiagnostico.autenticacion.Rol;
import com.sescam.radiodiagnostico.autenticacion.Sesion;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.regex.*;

/**
 * Consulta los servidores existentes sin duplicar sus repositorios.
 */
public class IntegracionNotificaciones {

    public record Aviso(
            String evento,
            String tipo,
            String asunto,
            String mensaje,
            LocalDateTime fecha) {
    }

    private static final Pattern CITA =
            Pattern.compile("^Cita (\\d+) \\|.*$");

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    private final Map<String, Integer> vinculos;
    private final String autorizacion;
    private final Clock reloj;
    private final long horas;

    public IntegracionNotificaciones() {
        this(
                System.getProperty(
                        "historial.vinculos", "paciente.demo=1"),
                System.getProperty(
                        "notificaciones.origen.usuario", "medico.demo"),
                System.getProperty(
                        "notificaciones.origen.clave", "demo"),
                Clock.systemDefaultZone(),
                Long.getLong("notificaciones.recordatorio.horas", 24));
    }

    public IntegracionNotificaciones(
            String lista,
            String usuario,
            String clave,
            Clock reloj,
            long horas) {

        this.reloj = Objects.requireNonNull(reloj);

        if (horas < 1 || horas > 720) {
            throw new IllegalArgumentException("Antelación no válida.");
        }

        this.horas = horas;
        this.autorizacion = "Basic "
                + Base64.getEncoder().encodeToString(
                        (usuario + ":" + clave)
                                .getBytes(StandardCharsets.UTF_8));

        Map<String, Integer> mapa = new LinkedHashMap<>();

        for (String entrada : lista.split(",")) {
            if (entrada.isBlank()) {
                continue;
            }

            String[] par = entrada.split("=", -1);

            if (par.length != 2 || par[0].isBlank()) {
                throw new IllegalArgumentException(
                        "Vínculo usuario-paciente no válido.");
            }

            int id = Integer.parseInt(par[1].strip());

            if (id <= 0
                    || mapa.putIfAbsent(par[0].strip(), id) != null) {
                throw new IllegalArgumentException(
                        "Vínculo duplicado o no válido.");
            }
        }

        this.vinculos = Map.copyOf(mapa);
    }

    /**
     * Obtiene todos los avisos antes de actualizar el servicio.
     * Si falla un origen, no devuelve resultados parciales.
     */
    public List<Aviso> consultar(Sesion sesion)
            throws IOException, InterruptedException {

        Set<Integer> pacientes;

        if (sesion.rol() == Rol.PACIENTE) {
            Integer propio = vinculos.get(sesion.identificador());

            if (propio == null) {
                throw new IllegalStateException(
                        "El usuario no tiene paciente vinculado.");
            }

            pacientes = Set.of(propio);

        } else if (sesion.rol() == Rol.MEDICO) {
            pacientes = new TreeSet<>(vinculos.values());

        } else {
            throw new IllegalArgumentException("Rol no autorizado.");
        }

        List<Aviso> avisos = new ArrayList<>();
        LocalDateTime ahora = LocalDateTime.now(reloj);

        for (int paciente : pacientes) {
            cargarCitas(sesion, paciente, ahora, avisos);
            cargarInformes(sesion, paciente, avisos);
        }

        return List.copyOf(avisos);
    }

    private void cargarCitas(
            Sesion sesion,
            int paciente,
            LocalDateTime ahora,
            List<Aviso> avisos)
            throws IOException, InterruptedException {

        String listado = obtener(
                "citas",
                8080,
                "/citas/paciente?paciente=" + paciente,
                false);

        for (String linea : listado.split("\\R")) {
            if (linea.isBlank()) {
                continue;
            }

            Matcher matcher = CITA.matcher(linea);

            if (!matcher.matches()) {
                throw new IOException(
                        "Formato de citas no reconocido.");
            }

            int id = Integer.parseInt(matcher.group(1));

            Map<String, String> cita = campos(obtener(
                    "citas",
                    8080,
                    "/citas/consultar?id=" + id,
                    false));

            if (Integer.parseInt(
                    obligatorio(cita, "ID paciente")) != paciente) {
                throw new IOException(
                        "El origen devolvió una cita de otro paciente.");
            }

            String solicitud = obligatorio(cita, "ID solicitud");

            Map<String, String> datos = campos(obtener(
                    "solicitudes",
                    8083,
                    "/solicitudes/consultar?id="
                            + Integer.parseInt(solicitud),
                    false));

            if (Integer.parseInt(
                    obligatorio(datos, "Paciente")) != paciente) {
                throw new IOException(
                        "La solicitud y la cita no corresponden "
                                + "al mismo paciente.");
            }

            if (sesion.rol() == Rol.MEDICO
                    && !sesion.identificador().equals(
                            obligatorio(datos, "Médico"))) {
                continue;
            }

            LocalDateTime fecha = LocalDateTime.of(
                    LocalDate.parse(obligatorio(cita, "Fecha")),
                    LocalTime.parse(obligatorio(cita, "Hora")));

            String estado = obligatorio(cita, "Estado");
            String revision = id + ":" + fecha + ":" + estado;
            boolean cancelada = "CANCELADA".equals(estado);

            avisos.add(new Aviso(
                    "cita:" + revision,
                    "CITA",
                    cancelada
                            ? "Cita cancelada"
                            : "Información de cita",
                    "Cita " + id
                            + ". Fecha: " + fecha
                            + ". Estado: " + estado + ".",
                    ahora));

            if (cancelada || !fecha.isAfter(ahora)) {
                continue;
            }

            LocalDateTime disponible = fecha.minusHours(horas);

            avisos.add(new Aviso(
                    "recordatorio:" + revision,
                    "RECORDATORIO",
                    "Recordatorio de cita",
                    "Tu cita " + id
                            + " está prevista para " + fecha + ".",
                    disponible));

            if (sesion.rol() == Rol.PACIENTE) {
                String tipo = obligatorio(datos, "Tipo de prueba");

                String preparacion = obtener(
                        "parametros",
                        8084,
                        "/parametros/consultar?categoria=PROTOCOLO&clave="
                                + URLEncoder.encode(
                                        "preparacion." + tipo,
                                        StandardCharsets.UTF_8),
                        true);

                if (preparacion != null && !preparacion.isBlank()) {
                    avisos.add(new Aviso(
                            "preparacion:" + revision,
                            "PREPARACION",
                            "Preparación de " + tipo,
                            preparacion,
                            ahora));
                }
            }
        }
    }

    private void cargarInformes(
            Sesion sesion,
            int paciente,
            List<Aviso> avisos)
            throws IOException, InterruptedException {

        String cuerpo = obtener(
                "informes",
                8085,
                "/informes/paciente?idPaciente=" + paciente,
                false);

        if (cuerpo.strip().equals("El paciente no tiene informes.")) {
            return;
        }

        for (String bloque :
                cuerpo.split("\\R\\R(?=Informe \\d+\\R)")) {

            String primera = bloque.lines().findFirst().orElse("");

            if (!primera.matches("Informe \\d+")) {
                throw new IOException(
                        "Formato de informes no reconocido.");
            }

            Map<String, String> datos = campos(bloque);

            if (Integer.parseInt(
                    obligatorio(datos, "Paciente")) != paciente) {
                throw new IOException(
                        "El origen devolvió un informe de otro paciente.");
            }

            if (sesion.rol() == Rol.MEDICO
                    && !sesion.identificador().equals(
                            obligatorio(datos, "Médico"))) {
                continue;
            }

            avisos.add(new Aviso(
                    "informe:" + primera.substring(8),
                    "INFORME",
                    "Informe disponible",
                    primera + " disponible para el paciente "
                            + paciente + ".",
                    LocalDateTime.parse(
                            obligatorio(datos, "Fecha"))));
        }
    }

    private String obtener(
            String modulo,
            int puerto,
            String ruta,
            boolean admite404)
            throws IOException, InterruptedException {

        String base = "http://127.0.0.1:"
                + Integer.getInteger(modulo + ".puerto", puerto);

        HttpRequest peticion = HttpRequest.newBuilder(
                        URI.create(base + ruta))
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", autorizacion)
                .GET()
                .build();

        HttpResponse<String> respuesta = http.send(
                peticion,
                HttpResponse.BodyHandlers.ofString(
                        StandardCharsets.UTF_8));

        if (admite404 && respuesta.statusCode() == 404) {
            return null;
        }

        if (respuesta.statusCode() != 200) {
            throw new IOException(
                    "Origen " + modulo
                            + " no disponible: "
                            + respuesta.statusCode());
        }

        return respuesta.body();
    }

    private static Map<String, String> campos(String cuerpo) {
        Map<String, String> resultado = new HashMap<>();

        for (String linea : cuerpo.split("\\R")) {
            int separador = linea.indexOf(':');

            if (separador > 0) {
                resultado.putIfAbsent(
                        linea.substring(0, separador),
                        linea.substring(separador + 1).strip());
            }
        }

        return resultado;
    }

    private static String obligatorio(
            Map<String, String> campos, String nombre)
            throws IOException {

        String valor = campos.get(nombre);

        if (valor == null || valor.isBlank()) {
            throw new IOException(
                    "Falta " + nombre + " en el origen.");
        }

        return valor;
    }
}