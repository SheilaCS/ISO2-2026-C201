package com.sescam.radiodiagnostico.cliente.estadosolicitudes;

/**
 * Validaciones del cliente de estado de solicitudes y agendas (CDU14, RF08).
 */
public class ValidacionesEstadoSolicitudes {

    private ValidacionesEstadoSolicitudes() {
    }

    public static boolean validarId(String texto) {
        try {
            return Integer.parseInt(texto.trim()) > 0;
        } catch (NumberFormatException | NullPointerException e) {
            return false;
        }
    }

    public static boolean validarTexto(String texto) {
        return texto != null && !texto.trim().isEmpty();
    }
}
