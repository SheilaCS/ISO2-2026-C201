package com.sescam.radiodiagnostico.informesoperativos;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Informe de los tiempos de espera de las solicitudes que todavía no tienen
 * cita, calculados a una fecha. La espera de una solicitud son los días
 * transcurridos desde que se solicitó.
 */
public record InformeEsperas(LocalDate fecha, List<SolicitudPendiente> solicitudes) {

    private static final List<String> PRIORIDADES = List.of("URGENTE", "PREFERENTE", "ORDINARIO");

    public InformeEsperas {
        solicitudes = List.copyOf(solicitudes);
    }

    public int total() {
        return solicitudes.size();
    }

    public long diasEspera(SolicitudPendiente s) {
        return Math.max(0, ChronoUnit.DAYS.between(s.fechaSolicitud(), fecha));
    }

    public double mediaDias() {
        return solicitudes.stream().mapToLong(this::diasEspera).average().orElse(0);
    }

    public long maximoDias() {
        return solicitudes.stream().mapToLong(this::diasEspera).max().orElse(0);
    }

    /** Número de solicitudes por prioridad, en orden de urgencia. */
    public Map<String, Long> porPrioridad() {
        Map<String, Long> resultado = new LinkedHashMap<>();
        for (String prioridad : PRIORIDADES) {
            resultado.put(prioridad, solicitudes.stream()
                    .filter(s -> prioridad.equalsIgnoreCase(s.prioridad())).count());
        }
        return resultado;
    }

    public String texto() {
        StringBuilder sb = new StringBuilder();
        sb.append("TIEMPOS DE ESPERA\n");
        sb.append("Fecha del cálculo: ").append(fecha).append('\n');
        sb.append("Solicitudes sin cita: ").append(total()).append('\n');
        porPrioridad().forEach((prioridad, numero) ->
                sb.append("- ").append(prioridad).append(": ").append(numero).append('\n'));
        sb.append("Espera media: ").append(String.format(Locale.ROOT, "%.1f", mediaDias()))
                .append(" días\n");
        sb.append("Espera máxima: ").append(maximoDias()).append(" días");
        return sb.toString();
    }
}
