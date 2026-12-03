package com.sescam.radiodiagnostico.estadisticas;

import java.time.LocalDate;

/**
 * Solicitud del médico obtenida del servidor de solicitudes (CDU2, RF06).
 */
public record SolicitudMedico(int id, int idPaciente, String tipoPrueba,
        String prioridad, LocalDate fecha) {
}