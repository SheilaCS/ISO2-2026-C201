package com.sescam.radiodiagnostico.estadosolicitudes;

import java.util.List;
import java.util.Optional;

/**
 * Origen de los datos que necesita el CDU14. Cada método consulta el módulo
 * del que depende el RF08, sin modificarlo.
 *
 * Si un servidor no responde, los métodos lanzan IllegalStateException.
 *
 * @see FuentesEstadoHttp implementación real, por HTTP
 */
public interface IFuentesEstado {

    /** Solicitud del CDU2 (RF06). Se envían las credenciales del médico. */
    Optional<SolicitudConsultada> consultarSolicitud(int idSolicitud, String autorizacion);

    /** Citas de un paciente en el CDU3 (RF13). */
    List<CitaSolicitud> citasDePaciente(int idPaciente);

    /** Realización de una cita en el CDU7 (RF10). Se envían las credenciales del médico. */
    Optional<RealizacionSolicitud> realizacionDeCita(int idCita, String autorizacion);

    /** Horarios disponibles de un médico en el CDU6 (RF14). */
    String agendaDeMedico(int idMedico);
}
