package com.sescam.radiodiagnostico.estadisticas;

import java.util.Locale;
import java.util.Map;

/**
 * Resultado del CDU19: estadísticas de las solicitudes de un médico (RF11).
 *
 * @param mediaDiasHastaCita         null si ninguna solicitud tiene cita
 * @param mediaDiasHastaRealizacion  null si no se ha realizado ninguna prueba
 */
public record EstadisticasMedico(
        int totalSolicitudes,
        Map<String, Integer> porTipoPrueba,
        Map<String, Integer> porPrioridad,
        int conCita,
        int realizadas,
        int conIncidencia,
        int citasCanceladas,
        Double mediaDiasHastaCita,
        Double mediaDiasHastaRealizacion) {

    public EstadisticasMedico {
        porTipoPrueba = Map.copyOf(porTipoPrueba);
        porPrioridad = Map.copyOf(porPrioridad);
    }

    /** Porcentaje de pruebas realizadas sobre las citadas; null si no hay citas. */
    public Double adherencia() {
        return conCita == 0 ? null : realizadas * 100.0 / conCita;
    }

    /** Texto que devuelve el servidor al cliente. */
    public String texto() {
        return "Solicitudes: " + totalSolicitudes
                + "\nPor tipo de prueba: " + lista(porTipoPrueba)
                + "\nPor prioridad: " + lista(porPrioridad)
                + "\nSolicitudes con cita: " + conCita
                + "\nPruebas realizadas: " + realizadas
                + "\nRealizadas con incidencia: " + conIncidencia
                + "\nCitas canceladas: " + citasCanceladas
                + "\nAdherencia: " + numero(adherencia(), " %")
                + "\nMedia de días hasta la cita: " + numero(mediaDiasHastaCita, "")
                + "\nMedia de días hasta la realización: "
                + numero(mediaDiasHastaRealizacion, "");
    }

    private static String lista(Map<String, Integer> mapa) {
        if (mapa.isEmpty()) {
            return "sin datos";
        }
        StringBuilder texto = new StringBuilder();
        mapa.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> texto.append(texto.length() == 0 ? "" : ", ")
                        .append(e.getKey()).append(" = ").append(e.getValue()));
        return texto.toString();
    }

    private static String numero(Double valor, String unidad) {
        return valor == null ? "sin datos"
                : String.format(Locale.ROOT, "%.1f", valor) + unidad;
    }
}