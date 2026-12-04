package com.sescam.radiodiagnostico.cliente.seguimientopaciente;

/**
 * Validaciones del cliente de consulta de seguimientos (CDU17, RF22).
 */
public final class ValidacionesSeguimientoPaciente {

    private ValidacionesSeguimientoPaciente() {
    }

    public static boolean validarTexto(String texto) {
        return texto != null && !texto.trim().isEmpty();
    }

    public static boolean validarId(String texto) {
        try {
            return Integer.parseInt(texto.trim()) > 0;
        } catch (NumberFormatException | NullPointerException e) {
            return false;
        }
    }
}
