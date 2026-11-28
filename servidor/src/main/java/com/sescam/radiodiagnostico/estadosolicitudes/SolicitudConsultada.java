package com.sescam.radiodiagnostico.estadosolicitudes;

/**
 * Datos de una solicitud obtenidos del servidor de solicitudes (CDU2).
 *
 * @param detalle texto completo de la solicitud tal como lo devuelve CDU2
 */
public record SolicitudConsultada(int idSolicitud, int idPaciente, String detalle) {
}
