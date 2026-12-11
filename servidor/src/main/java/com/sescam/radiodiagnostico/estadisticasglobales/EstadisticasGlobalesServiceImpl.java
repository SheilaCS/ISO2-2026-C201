package com.sescam.radiodiagnostico.estadisticasglobales;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class EstadisticasGlobalesServiceImpl
        implements IEstadisticasGlobalesService {

    private final IFuentesEstadisticasGlobales fuentes;

    public EstadisticasGlobalesServiceImpl(
            IFuentesEstadisticasGlobales fuentes) {

        this.fuentes = fuentes;
    }

    @Override
    public ReporteGlobal generarReporte(
            String autorizacion,
            LocalDate desde,
            LocalDate hasta) {

        // 1. Validar el usuario.
        if (autorizacion == null
                || autorizacion.isBlank()) {

            throw new SecurityException(
                    "El usuario debe autenticarse");
        }

        if (!fuentes.esAdministrador(autorizacion)) {

            throw new SecurityException(
                    "Solo los administradores "
                    + "pueden generar informes globales");
        }

        // 2. Validar las fechas.
        if (desde == null || hasta == null) {

            throw new IllegalArgumentException(
                    "Debe introducir ambas fechas");
        }

        if (desde.isAfter(hasta)) {

            throw new IllegalArgumentException(
                    "La fecha inicial no puede ser "
                    + "posterior a la fecha final");
        }

        // 3. Obtener las estadísticas médicas de la IT19.
        IFuentesEstadisticasGlobales.EstadisticasMedicas
                estadisticas =
                fuentes.obtenerEstadisticasMedicas(
                        autorizacion, desde, hasta);

        // 4. Obtener la ocupación de la IT20.
        IFuentesEstadisticasGlobales.Ocupacion ocupacion =
                fuentes.obtenerOcupacion(
                        autorizacion, desde, hasta);

        // 5. Obtener las cancelaciones de la IT20.
        IFuentesEstadisticasGlobales.Cancelaciones
                cancelaciones =
                fuentes.obtenerCancelaciones(
                        autorizacion, desde, hasta);

        // 6. Obtener los tiempos de espera actuales.
        IFuentesEstadisticasGlobales.Esperas esperas =
                fuentes.obtenerEsperas(autorizacion);

        // 7. Obtener la auditoría de la IT11.
        List<String> registros =
                fuentes.obtenerAuditoria(autorizacion);

        int actividadesRegistradas = 0;

        int accesosDenegados = 0;

        // Filtrar los registros por las fechas indicadas.
        for (String registro : registros) {

            LocalDate fecha;

            try {

                if (registro.length() < 10) {

                    throw new IllegalStateException(
                            "Registro de auditoría incorrecto");
                }

                fecha = LocalDate.parse(
                        registro.substring(0, 10));

            } catch (DateTimeParseException e) {

                throw new IllegalStateException(
                        "Fecha de auditoría incorrecta", e);
            }

            if (!fecha.isBefore(desde)
                    && !fecha.isAfter(hasta)) {

                actividadesRegistradas++;

                if (registro.strip().endsWith(
                        " | Detalles: Acceso DENEGADO")) {

                    accesosDenegados++;
                }
            }
        }

        // 8. Construir el informe global.
        return new ReporteGlobal(

                desde,
                hasta,

                estadisticas.totalSolicitudes(),
                estadisticas.realizadas(),
                estadisticas.conIncidencia(),

                cancelaciones.total(),
                cancelaciones.canceladas(),

                ocupacion.porcentaje(),
                esperas.mediaDias(),

                actividadesRegistradas,
                accesosDenegados,

                cancelaciones.cambiosSolicitados(),

                ocupacion.totalHorarios(),
                ocupacion.totalOcupados(),

                ocupacion.alcance(),
                ocupacion.metodo(),

                esperas.fecha(),
                esperas.total(),
                esperas.maximoDias());
    }
}