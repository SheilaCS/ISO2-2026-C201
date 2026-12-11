package com.sescam.radiodiagnostico.estadisticas;

import java.time.LocalDate;

/**
 * Cita de una solicitud obtenida del servidor de citas (CDU3, RF13).
 */
public record CitaMedico(int idCita, int idSolicitud, LocalDate fecha, String estado) {

    /** Una cita cancelada no cuenta como cita de la solicitud. */
    public boolean cancelada() {
        return "CANCELADA".equalsIgnoreCase(estado);
    }
}
