package com.sescam.radiodiagnostico.estadosolicitudes;

/**
 * Estado de una solicitud con los datos que lo justifican (CDU14, RF08).
 *
 * @param cita        cita activa de la solicitud, o null si no tiene
 * @param realizacion realización de la prueba, o null si no se ha realizado
 */
public record ResultadoEstado(EstadoSolicitud estado, SolicitudConsultada solicitud,
        CitaSolicitud cita, RealizacionSolicitud realizacion) {

    /** Texto que se muestra al médico. */
    public String texto() {
        StringBuilder texto = new StringBuilder("Estado: ").append(estado)
                .append("\n\n").append(solicitud.detalle());
        if (cita != null) {
            texto.append("\n\nCita ").append(cita.idCita())
                    .append(": ").append(cita.fecha()).append(" a las ").append(cita.hora())
                    .append(" (").append(cita.estado()).append(")");
        }
        if (realizacion != null) {
            texto.append("\nRealizada el ").append(realizacion.fechaRealizacion())
                    .append(" (").append(realizacion.estado()).append(")");
        }
        return texto.toString();
    }
}
