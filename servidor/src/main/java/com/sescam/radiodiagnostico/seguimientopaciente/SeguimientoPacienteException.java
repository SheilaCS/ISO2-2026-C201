package com.sescam.radiodiagnostico.seguimientopaciente;

/**
 * Error controlado de la consulta de seguimientos (CDU17, RF22).
 * El servidor HTTP traduce cada código a una respuesta.
 */
public class SeguimientoPacienteException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Motivo del error. */
    public enum Codigo {
        /** Datos incorrectos (HTTP 400). */
        DATOS_INVALIDOS,
        /** El usuario no está vinculado a ningún paciente (HTTP 403). */
        SIN_PACIENTE,
        /** El seguimiento no existe o no es del paciente (HTTP 404). */
        NO_ENCONTRADO,
        /** El servidor de seguimientos no está disponible (HTTP 503). */
        SERVICIO_NO_DISPONIBLE
    }

    private final Codigo codigo;

    public SeguimientoPacienteException(Codigo codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public Codigo getCodigo() {
        return codigo;
    }
}
