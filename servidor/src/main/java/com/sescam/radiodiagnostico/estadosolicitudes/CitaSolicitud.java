package com.sescam.radiodiagnostico.estadosolicitudes;

/**
 * Cita de una solicitud obtenida del servidor de citas (CDU3).
 */
public record CitaSolicitud(int idCita, int idSolicitud, String fecha, String hora,
        String estado) {

    /** Una cita cancelada no cuenta como cita activa. */
    public boolean activa() {
        return !"CANCELADA".equalsIgnoreCase(estado);
    }
}
