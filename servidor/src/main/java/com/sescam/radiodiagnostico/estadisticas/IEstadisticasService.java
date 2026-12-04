package com.sescam.radiodiagnostico.estadisticas;

import java.time.LocalDate;

/**
 * Contrato del servicio de estadísticas del médico (CDU19, RF11).
 */
public interface IEstadisticasService {

    /**
     * Calcula las estadísticas de las solicitudes del médico identificado.
     *
     * @param autorizacion cabecera Authorization del médico, que se reenvía
     *                     a los servidores que la exigen
     * @param desde        primer día del periodo, o null para no limitarlo
     * @param hasta        último día del periodo, o null para no limitarlo
     * @throws IllegalArgumentException si desde es posterior a hasta
     * @throws IllegalStateException    si algún servidor no está disponible
     */
    EstadisticasMedico calcular(String autorizacion, LocalDate desde, LocalDate hasta);
}