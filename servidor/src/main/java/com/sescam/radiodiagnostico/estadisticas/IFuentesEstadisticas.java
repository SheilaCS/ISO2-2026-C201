package com.sescam.radiodiagnostico.estadisticas;

import java.util.List;

public interface IFuentesEstadisticas {

    List<SolicitudMedico> solicitudesDelMedico(
            String autorizacion);

    List<CitaMedico> citasDePaciente(int idPaciente);

    List<RealizacionMedico> realizaciones(
            String autorizacion);

    // IT21: solicitudes de todos los médicos.
    default List<SolicitudMedico> solicitudesGlobales(
            String autorizacion) {

        throw new IllegalStateException(
                "Consulta global de solicitudes no disponible");
    }

    // IT21: realizaciones globales.
    default List<RealizacionMedico> realizacionesGlobales(
            String autorizacion) {

        throw new IllegalStateException(
                "Consulta global de realizaciones no disponible");
    }
}