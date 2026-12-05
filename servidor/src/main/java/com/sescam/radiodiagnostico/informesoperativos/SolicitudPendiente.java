package com.sescam.radiodiagnostico.informesoperativos;

import java.time.LocalDate;

/**
 * Solicitud de la lista de espera, obtenida del servidor de listas de espera
 * (CDU15, RF15). La prioridad es URGENTE, PREFERENTE u ORDINARIO.
 */
public record SolicitudPendiente(int idSolicitud, String prioridad, LocalDate fechaSolicitud) {
}
