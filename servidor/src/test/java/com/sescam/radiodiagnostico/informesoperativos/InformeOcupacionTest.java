package com.sescam.radiodiagnostico.informesoperativos;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class InformeOcupacionTest {

    @Test
    void totalHorarios() {

        InformeOcupacion informe =
                new InformeOcupacion(
                        PeriodoInforme.de(
                                "2026-01-01",
                                "2026-12-31"),
                        List.of(
                                new OcupacionMedico(1, 10, 5),
                                new OcupacionMedico(2, 20, 10)));

        assertEquals(
                30,
                informe.totalHorarios());
    }

    @Test
    void totalOcupados() {

        InformeOcupacion informe =
                new InformeOcupacion(
                        PeriodoInforme.de(
                                "2026-01-01",
                                "2026-12-31"),
                        List.of(
                                new OcupacionMedico(1, 10, 5),
                                new OcupacionMedico(2, 20, 10)));

        assertEquals(
                15,
                informe.totalOcupados());
    }

    @Test
    void porcentajeTotal() {

        InformeOcupacion informe =
                new InformeOcupacion(
                        PeriodoInforme.de(
                                "2026-01-01",
                                "2026-12-31"),
                        List.of(
                                new OcupacionMedico(1, 10, 5)));

        assertEquals(
                50.0,
                informe.porcentajeTotal());
    }

    @Test
    void porcentajeTotalSinHorarios() {

        InformeOcupacion informe =
                new InformeOcupacion(
                        PeriodoInforme.de(
                                "2026-01-01",
                                "2026-12-31"),
                        List.of());

        assertEquals(
                0.0,
                informe.porcentajeTotal());
    }

    @Test
    void texto() {

        InformeOcupacion informe =
                new InformeOcupacion(
                        PeriodoInforme.de(
                                "2026-01-01",
                                "2026-12-31"),
                        List.of(
                                new OcupacionMedico(1, 10, 5)));

        assertTrue(
                informe.texto()
                        .contains("OCUPACIÓN"));
    }

    @Test
    void porcentajeFormato() {

        assertEquals(
                "50.0 %",
                InformeOcupacion.porcentaje(50));
    }
}