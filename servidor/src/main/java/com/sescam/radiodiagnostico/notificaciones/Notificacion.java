package com.sescam.radiodiagnostico.notificaciones;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public record Notificacion(
        UUID id,
        String destinatario,
        String tipo,
        String asunto,
        String mensaje,
        LocalDateTime fecha,
        boolean leida) {

    public Notificacion {
        Objects.requireNonNull(id, "El identificador es obligatorio.");
        Objects.requireNonNull(fecha, "La fecha es obligatoria.");

        destinatario = validarTexto(destinatario, "destinatario");
        tipo = validarTexto(tipo, "tipo");
        asunto = validarTexto(asunto, "asunto");
        mensaje = validarTexto(mensaje, "mensaje");
    }

    public Notificacion marcarLeida() {
        return leida ? this : new Notificacion(
                id, destinatario, tipo, asunto, mensaje, fecha, true);
    }

    private static String validarTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                    "El campo " + campo + " es obligatorio.");
        }
        return valor.strip();
    }
}