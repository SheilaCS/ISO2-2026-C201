package com.sescam.radiodiagnostico.estadosolicitudes;

/**
 * Estados por los que pasa una solicitud de prueba (CDU14, RF08).
 */
public enum EstadoSolicitud {
    /** Solicitada (CDU2) y todavía sin cita activa. */
    PENDIENTE_DE_CITA,
    /** Tiene una cita activa (CDU3) y la prueba aún no se ha realizado. */
    CITADA,
    /** La prueba se ha realizado (CDU7). */
    REALIZADA
}
