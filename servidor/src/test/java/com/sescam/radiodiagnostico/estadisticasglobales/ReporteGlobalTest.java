package com.sescam.radiodiagnostico.estadisticasglobales;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ReporteGlobalTest {

    private ReporteGlobal crearReporte(
            int totalCitas, int citasCanceladas) {

        return new ReporteGlobal(

                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),

                10,     // Total de solicitudes
                8,      // Pruebas realizadas
                2,      // Pruebas con incidencias

                totalCitas,
                citasCanceladas,

                75.0,   // Porcentaje de ocupación
                4.5,    // Tiempo medio de espera

                20,     // Actividades registradas
                3,      // Accesos denegados

                2,      // Cambios solicitados
                20,     // Total de horarios
                15,     // Horarios ocupados

                "MEDICOS_INDICADOS",
                "COINCIDENCIA_HORARIA",

                LocalDate.of(2026, 12, 6),
                5,      // Solicitudes pendientes
                10      // Tiempo máximo de espera
        );
    }

    @Test
    @DisplayName("Comprobar los datos del informe global")
    void comprobarDatosReporte() {

        ReporteGlobal reporte = crearReporte(10, 2);

        assertAll(

            () -> assertEquals(
                    LocalDate.of(2026, 1, 1),
                    reporte.desde()),

            () -> assertEquals(
                    LocalDate.of(2026, 12, 31),
                    reporte.hasta()),

            () -> assertEquals(10,
                    reporte.totalSolicitudes()),

            () -> assertEquals(8,
                    reporte.pruebasRealizadas()),

            () -> assertEquals(2,
                    reporte.pruebasConIncidencias()),

            () -> assertEquals(10,
                    reporte.totalCitas()),

            () -> assertEquals(2,
                    reporte.citasCanceladas()),

            () -> assertEquals(75.0,
                    reporte.porcentajeOcupacion(), 0.001),

            () -> assertEquals(4.5,
                    reporte.tiempoMedioEspera(), 0.001),

            () -> assertEquals(20,
                    reporte.actividadesRegistradas()),

            () -> assertEquals(3,
                    reporte.accesosDenegados()),

            () -> assertEquals(2,
                    reporte.cambiosSolicitados()),

            () -> assertEquals(20,
                    reporte.totalHorarios()),

            () -> assertEquals(15,
                    reporte.totalOcupados()),

            () -> assertEquals("MEDICOS_INDICADOS",
                    reporte.alcanceOcupacion()),

            () -> assertEquals("COINCIDENCIA_HORARIA",
                    reporte.metodoOcupacion()),

            () -> assertEquals(
                    LocalDate.of(2026, 12, 6),
                    reporte.fechaConsultaEsperas()),

            () -> assertEquals(5,
                    reporte.solicitudesPendientes()),

            () -> assertEquals(10,
                    reporte.tiempoMaximoEspera())
        );
    }

    @Test
    @DisplayName("Calcular el porcentaje de cancelaciones")
    void calcularPorcentajeCancelaciones() {

        ReporteGlobal reporte = crearReporte(10, 2);

        assertEquals(20.0,
                reporte.porcentajeCancelaciones(), 0.001);
    }

    @Test
    @DisplayName("Calcular el porcentaje sin citas registradas")
    void calcularPorcentajeSinCitas() {

        ReporteGlobal reporte = crearReporte(0, 0);

        assertEquals(0.0,
                reporte.porcentajeCancelaciones(), 0.001);
    }

    @Test
    @DisplayName("Calcular el porcentaje sin cancelaciones")
    void calcularPorcentajeSinCancelaciones() {

        ReporteGlobal reporte = crearReporte(10, 0);

        assertEquals(0.0,
                reporte.porcentajeCancelaciones(), 0.001);
    }

    @Test
    @DisplayName("Calcular el porcentaje con todas las citas canceladas")
    void calcularPorcentajeTodasCanceladas() {

        ReporteGlobal reporte = crearReporte(10, 10);

        assertEquals(100.0,
                reporte.porcentajeCancelaciones(), 0.001);
    }
}