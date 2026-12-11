package com.sescam.radiodiagnostico.informesoperativos;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Cita obtenida del servidor de citas (CDU3, RF13).
 * El estado puede ser PROGRAMADA, CONFIRMADA, CAMBIO_SOLICITADO o CANCELADA.
 */
public record CitaOperativa(int idCita, int idSolicitud, LocalDate fecha,
        LocalTime hora, String estado) {

    public static final String CANCELADA = "CANCELADA";
    public static final String CAMBIO_SOLICITADO = "CAMBIO_SOLICITADO";

    public boolean cancelada() {
        return CANCELADA.equalsIgnoreCase(estado);
    }

    public boolean cambioSolicitado() {
        return CAMBIO_SOLICITADO.equalsIgnoreCase(estado);
    }

    /** Una cita no cancelada ocupa su horario. */
    public boolean activa() {
        return !cancelada();
    }
}
