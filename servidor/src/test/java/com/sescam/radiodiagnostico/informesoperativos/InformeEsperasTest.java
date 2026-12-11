package com.sescam.radiodiagnostico.informesoperativos;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class InformeEsperasTest {

    @Test
    void totalSolicitudes() {

        InformeEsperas informe =
                new InformeEsperas(
                        LocalDate.of(2026, 12, 31),
                        List.of(
                                new SolicitudPendiente(
                                        1,
                                        "URGENTE",
                                        LocalDate.of(2026, 12, 1))));

        assertEquals(
                1,
                informe.total());
    }

    @Test
    void diasEspera() {

        SolicitudPendiente solicitud =
                new SolicitudPendiente(
                        1,
                        "URGENTE",
                        LocalDate.of(2026, 12, 1));

        InformeEsperas informe =
                new InformeEsperas(
                        LocalDate.of(2026, 12, 31),
                        List.of(solicitud));

        assertEquals(
                30,
                informe.diasEspera(
                        solicitud));
    }

    @Test
    void esperaNuncaNegativa() {

        SolicitudPendiente solicitud =
                new SolicitudPendiente(
                        1,
                        "URGENTE",
                        LocalDate.of(2027, 1, 1));

        InformeEsperas informe =
                new InformeEsperas(
                        LocalDate.of(2026, 12, 31),
                        List.of(solicitud));

        assertEquals(
                0,
                informe.diasEspera(
                        solicitud));
    }

    @Test
    void mediaDias() {

        InformeEsperas informe =
                new InformeEsperas(
                        LocalDate.of(2026, 12, 31),
                        List.of(
                                new SolicitudPendiente(
                                        1,
                                        "URGENTE",
                                        LocalDate.of(2026, 12, 1))));

        assertTrue(
                informe.mediaDias() > 0);
    }

    @Test
    void maximoDias() {

        InformeEsperas informe =
                new InformeEsperas(
                        LocalDate.of(2026, 12, 31),
                        List.of(
                                new SolicitudPendiente(
                                        1,
                                        "URGENTE",
                                        LocalDate.of(2026, 12, 1))));

        assertEquals(
                30,
                informe.maximoDias());
    }

    @Test
    void porPrioridad() {

        InformeEsperas informe =
                new InformeEsperas(
                        LocalDate.now(),
                        List.of(
                                new SolicitudPendiente(
                                        1,
                                        "URGENTE",
                                        LocalDate.now())));

        Map<String, Long> prioridades =
                informe.porPrioridad();

        assertEquals(
                1L,
                prioridades.get("URGENTE"));
    }

    @Test
    void texto() {

        InformeEsperas informe =
                new InformeEsperas(
                        LocalDate.now(),
                        List.of());

        assertTrue(
                informe.texto()
                        .contains("TIEMPOS DE ESPERA"));
    }
}