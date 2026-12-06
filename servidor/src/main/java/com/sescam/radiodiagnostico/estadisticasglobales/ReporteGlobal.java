package com.sescam.radiodiagnostico.estadisticasglobales;

import java.time.LocalDate;

public record ReporteGlobal(

        LocalDate desde,
        LocalDate hasta,

        int totalSolicitudes,
        int pruebasRealizadas,
        int pruebasConIncidencias,

        int totalCitas,
        int citasCanceladas,

        double porcentajeOcupacion,
        double tiempoMedioEspera,

        int actividadesRegistradas,
        int accesosDenegados,

        int cambiosSolicitados,
        int totalHorarios,
        int totalOcupados,

        String alcanceOcupacion,
        String metodoOcupacion,

        LocalDate fechaConsultaEsperas,
        int solicitudesPendientes,
        int tiempoMaximoEspera) {

    public double porcentajeCancelaciones() {

        if (totalCitas == 0) {

            return 0.0;
        }

        return citasCanceladas * 100.0 / totalCitas;
    }
}