package com.sescam.radiodiagnostico.estadisticas;

import java.time.LocalDate;

/**
 * Realización de una prueba obtenida del servidor de realizaciones (CDU7, RF10).
 */
public record RealizacionMedico(int idSolicitud, LocalDate fecha, String estado) {

    /** La prueba se hizo, pero con alguna incidencia. */
    public boolean conIncidencia() {
        return "REALIZADA_CON_INCIDENCIA".equalsIgnoreCase(estado);
    }
}