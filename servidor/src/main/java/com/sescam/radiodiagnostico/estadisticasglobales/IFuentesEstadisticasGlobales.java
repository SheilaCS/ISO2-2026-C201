package com.sescam.radiodiagnostico.estadisticasglobales;

import java.time.LocalDate;
import java.util.List;

public interface IFuentesEstadisticasGlobales {

    boolean esAdministrador(String autorizacion);

    EstadisticasMedicas obtenerEstadisticasMedicas(
            String autorizacion,
            LocalDate desde,
            LocalDate hasta);

    Ocupacion obtenerOcupacion(
            String autorizacion,
            LocalDate desde,
            LocalDate hasta);

    Cancelaciones obtenerCancelaciones(
            String autorizacion,
            LocalDate desde,
            LocalDate hasta);

    Esperas obtenerEsperas(String autorizacion);

    List<String> obtenerAuditoria(String autorizacion);

    record EstadisticasMedicas(
            int totalSolicitudes,
            int realizadas,
            int conIncidencia) {
    }

    record Ocupacion(
            int totalHorarios,
            int totalOcupados,
            double porcentaje,
            String alcance,
            String metodo) {
    }

    record Cancelaciones(
            int total,
            int canceladas,
            int cambiosSolicitados) {
    }

    record Esperas(
            LocalDate fecha,
            int total,
            double mediaDias,
            int maximoDias) {
    }
}