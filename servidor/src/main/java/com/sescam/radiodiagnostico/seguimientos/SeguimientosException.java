package com.sescam.radiodiagnostico.seguimientos;

/**
 * Error controlado de la gestión de seguimientos (CDU16, RF07).
 * El servidor HTTP traduce cada código a una respuesta.
 */
public class SeguimientosException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Motivo del error. */
    public enum Codigo {
        /** Datos incorrectos o incompletos (HTTP 400). */
        DATOS_INVALIDOS,
        /** El seguimiento no existe (HTTP 404). */
        NO_ENCONTRADO,
        /** La operación incumple una regla de negocio (HTTP 409). */
        OPERACION_NO_PERMITIDA,
        /** El servidor de solicitudes no está disponible (HTTP 503). */
        SERVICIO_NO_DISPONIBLE
    }

    private final Codigo codigo;

    public SeguimientosException(Codigo codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public Codigo getCodigo() {
        return codigo;
    }
}
