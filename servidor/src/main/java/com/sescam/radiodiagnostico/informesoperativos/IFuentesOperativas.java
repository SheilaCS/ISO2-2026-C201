package com.sescam.radiodiagnostico.informesoperativos;

import java.util.List;

/**
 * Origen de los datos del CDU20. Cada método consulta uno de los módulos de
 * los que depende el RF16 (RF13, RF14 y RF15), sin modificarlo.
 *
 * Si un servidor no responde o rechaza la petición, los métodos lanzan
 * IllegalStateException.
 */
public interface IFuentesOperativas {

    /** Horarios de la agenda de un médico (CDU6). */
    List<HorarioAgenda> horariosDe(int idMedico);

    /** Todas las citas registradas (CDU3). */
    List<CitaOperativa> citas();

    /** Solicitudes de la lista de espera (CDU15). Se envían las credenciales del usuario. */
    List<SolicitudPendiente> listaEspera(String autorizacion);
}
