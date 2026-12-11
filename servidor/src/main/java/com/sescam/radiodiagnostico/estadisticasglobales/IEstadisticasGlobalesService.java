package com.sescam.radiodiagnostico.estadisticasglobales;

import java.time.LocalDate;

public interface IEstadisticasGlobalesService {

    ReporteGlobal generarReporte(
            String autorizacion,
            LocalDate desde,
            LocalDate hasta);
}