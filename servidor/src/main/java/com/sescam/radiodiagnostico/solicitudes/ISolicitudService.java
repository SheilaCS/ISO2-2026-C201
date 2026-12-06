package com.sescam.radiodiagnostico.solicitudes;

import java.util.List;
import java.util.Optional;

/**
 * Contrato del servicio de solicitudes de pruebas (CDU2, RF06).
 */
public interface ISolicitudService {

    Solicitud solicitarPrueba(String medico, String idPaciente,
            String tipoPrueba, String indicacionClinica,
            String justificacion, String prioridad);

    Optional<Solicitud> consultarSolicitud(int id);

    List<Solicitud> listarPorMedico(String medico);

    // Consulta necesaria para las estadísticas globales (CDU21).
    List<Solicitud> listarTodas();
}