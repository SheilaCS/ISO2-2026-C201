package com.sescam.radiodiagnostico.seguimientos;

import java.time.LocalDate;

/**
 * Revisión periódica de un seguimiento (CDU16, RF07).
 *
 * Cada revisión es una necesidad de cita: cuando se genera, queda
 * registrada como una solicitud del CDU2 que después se cita con el CDU3.
 *
 * @param numero        posición de la revisión, empezando en 1
 * @param fechaPrevista fecha en la que debería hacerse la prueba
 * @param idSolicitud   solicitud generada en el CDU2, o {@code null} si
 *                      todavía no se ha podido generar
 */
public record Revision(int numero, LocalDate fechaPrevista, Integer idSolicitud) {

    /** Indica si la revisión ya tiene su solicitud en el CDU2. */
    public boolean tieneSolicitud() {
        return idSolicitud != null;
    }

    /** Devuelve una copia de la revisión con la solicitud generada. */
    public Revision conSolicitud(int id) {
        return new Revision(numero, fechaPrevista, id);
    }
}
