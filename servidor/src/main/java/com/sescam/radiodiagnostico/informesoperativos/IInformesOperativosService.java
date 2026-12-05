package com.sescam.radiodiagnostico.informesoperativos;

import java.util.List;

/**
 * Contrato del servicio de informes operativos (CDU20, RF16): ocupación de
 * agendas, tiempos de espera y cancelaciones.
 *
 * Los métodos lanzan IllegalArgumentException si los datos no son válidos e
 * IllegalStateException si alguno de los servidores de los que depende no
 * está disponible.
 */
public interface IInformesOperativosService {

    /** Número máximo de médicos de un informe de ocupación. */
    int MAXIMO_MEDICOS = 20;

    /** Ocupación de las agendas de los médicos indicados en el periodo. */
    InformeOcupacion informeOcupacion(PeriodoInforme periodo, List<Integer> medicos);

    /** Tiempos de espera de las solicitudes sin cita, calculados a fecha de hoy. */
    InformeEsperas informeEsperas(String autorizacion);

    /** Cancelaciones de las citas del periodo. */
    InformeCancelaciones informeCancelaciones(PeriodoInforme periodo);
}
