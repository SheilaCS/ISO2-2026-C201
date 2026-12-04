package com.sescam.radiodiagnostico.seguimientopaciente;

import java.time.LocalDate;

/**
 * Revisión de un seguimiento, tal y como la ve el paciente (CDU17, RF22).
 *
 * @param numero        posición de la revisión, empezando en 1
 * @param fechaPrevista fecha en la que está prevista la prueba
 * @param idSolicitud   solicitud generada en el CDU2, o {@code null} si
 *                      todavía no se ha generado
 */
public record RevisionPaciente(int numero, LocalDate fechaPrevista, Integer idSolicitud) {

    /** Indica si la revisión ya tiene su solicitud registrada en el CDU2. */
    public boolean solicitudRegistrada() {
        return idSolicitud != null;
    }
}
