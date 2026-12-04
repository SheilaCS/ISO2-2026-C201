package com.sescam.radiodiagnostico.estadisticas;

import java.util.List;

/**
 * Origen de los datos que necesita el CDU19. Cada método consulta el módulo
 * del que depende el RF11, sin modificarlo.
 *
 * Si un servidor no responde, los métodos lanzan IllegalStateException.
 */
public interface IFuentesEstadisticas {

    /** Solicitudes del médico identificado (CDU2). Se envían sus credenciales. */
    List<SolicitudMedico> solicitudesDelMedico(String autorizacion);

    /** Citas de un paciente (CDU3). */
    List<CitaMedico> citasDePaciente(int idPaciente);

    /** Todas las realizaciones registradas (CDU7). Se envían las credenciales del médico. */
    List<RealizacionMedico> realizaciones(String autorizacion);
}