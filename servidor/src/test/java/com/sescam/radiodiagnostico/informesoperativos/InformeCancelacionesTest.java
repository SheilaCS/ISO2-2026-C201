package com.sescam.radiodiagnostico.informesoperativos;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class InformeCancelacionesTest {

    @Test
    void total() {

        InformeCancelaciones informe =
                crear();

        assertEquals(
                2,
                informe.total());
    }

    @Test
    void canceladas() {

        InformeCancelaciones informe =
                crear();

        assertEquals(
                1,
                informe.canceladas());
    }

    @Test
    void cambiosSolicitados() {

        InformeCancelaciones informe =
                crear();

        assertEquals(
                1,
                informe.cambiosSolicitados());
    }

    @Test
    void porcentajeCanceladas() {

        InformeCancelaciones informe =
                crear();

        assertEquals(
                50.0,
                informe.porcentajeCanceladas());
    }

    @Test
    void porcentajeCanceladasSinCitas() {

        InformeCancelaciones informe =
                new InformeCancelaciones(
                        PeriodoInforme.de(
                                "2026-01-01",
                                "2026-12-31"),
                        List.of());

        assertEquals(
                0,
                informe.porcentajeCanceladas());
    }

    @Test
    void texto() {

        assertTrue(
                crear().texto()
                        .contains("CANCELACIONES"));
    }

    private InformeCancelaciones crear() {

        return new InformeCancelaciones(
                PeriodoInforme.de(
                        "2026-01-01",
                        "2026-12-31"),
                List.of(
                        new CitaOperativa(
                                1,1,
                                LocalDate.now(),
                                LocalTime.NOON,
                                "CANCELADA"),
                        new CitaOperativa(
                                2,1,
                                LocalDate.now(),
                                LocalTime.NOON,
                                "CAMBIO_SOLICITADO")));
    }
}