package com.sescam.radiodiagnostico.estadosolicitudes;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class ResultadoEstadoTest {

    @Test
    void textoPendiente() {

        ResultadoEstado r =
                new ResultadoEstado(
                        EstadoSolicitud.PENDIENTE_DE_CITA,
                        new SolicitudConsultada(
                                1,
                                10,
                                "DETALLE"),
                        null,
                        null);

        assertTrue(
                r.texto().contains(
                        "PENDIENTE_DE_CITA"));
    }

    @Test
    void textoConCita() {

        ResultadoEstado r =
                new ResultadoEstado(
                        EstadoSolicitud.CITADA,
                        new SolicitudConsultada(
                                1,
                                10,
                                "DETALLE"),
                        new CitaSolicitud(
                                4,
                                1,
                                "2026-06-01",
                                "10:00",
                                "PROGRAMADA"),
                        null);

        assertTrue(
                r.texto().contains(
                        "Cita 4"));
    }

    @Test
    void textoConRealizacion() {

        ResultadoEstado r =
                new ResultadoEstado(
                        EstadoSolicitud.REALIZADA,
                        new SolicitudConsultada(
                                1,
                                10,
                                "DETALLE"),
                        new CitaSolicitud(
                                4,
                                1,
                                "2026-06-01",
                                "10:00",
                                "PROGRAMADA"),
                        new RealizacionSolicitud(
                                "2026-06-01",
                                "COMPLETADA"));

        assertTrue(
                r.texto().contains(
                        "Realizada el"));
    }
}