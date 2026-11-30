package com.sescam.radiodiagnostico.estadosolicitudes;

import java.util.Optional;

/**
 * Contrato del servicio de consulta del estado de solicitudes y agendas
 * (CDU14, RF08).
 */
public interface IEstadoSolicitudesService {

    /**
     * Calcula el estado de una solicitud.
     *
     * @param autorizacion cabecera Authorization del médico, que se reenvía
     *                     a los servidores que la exigen
     * @return vacío si la solicitud no existe
     * @throws IllegalArgumentException si el ID no es mayor que 0
     * @throws IllegalStateException    si algún servidor no está disponible
     */
    Optional<ResultadoEstado> consultarEstado(int idSolicitud, String autorizacion);

    /**
     * Devuelve los horarios disponibles de un médico.
     *
     * @throws IllegalArgumentException si el ID no es mayor que 0
     * @throws IllegalStateException    si el servidor de agendas no está disponible
     */
    String consultarAgenda(int idMedico);
}
