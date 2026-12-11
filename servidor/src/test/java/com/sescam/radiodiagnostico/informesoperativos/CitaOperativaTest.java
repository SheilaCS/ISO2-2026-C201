package com.sescam.radiodiagnostico.informesoperativos;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class CitaOperativaTest {

    @Test
    void cancelada() {

        CitaOperativa cita =
                new CitaOperativa(
                        1,
                        1,
                        LocalDate.now(),
                        LocalTime.NOON,
                        "CANCELADA");

        assertTrue(
                cita.cancelada());
    }

    @Test
    void cambioSolicitado() {

        CitaOperativa cita =
                new CitaOperativa(
                        1,
                        1,
                        LocalDate.now(),
                        LocalTime.NOON,
                        "CAMBIO_SOLICITADO");

        assertTrue(
                cita.cambioSolicitado());
    }

    @Test
    void activa() {

        CitaOperativa cita =
                new CitaOperativa(
                        1,
                        1,
                        LocalDate.now(),
                        LocalTime.NOON,
                        "CONFIRMADA");

        assertTrue(
                cita.activa());
    }

    @Test
    void noActiva() {

        CitaOperativa cita =
                new CitaOperativa(
                        1,
                        1,
                        LocalDate.now(),
                        LocalTime.NOON,
                        "CANCELADA");

        assertFalse(
                cita.activa());
    }

    @Test
void estadoDesconocidoActivo() {

    CitaOperativa cita =
        new CitaOperativa(
            1,
            1,
            LocalDate.now(),
            LocalTime.NOON,
            "XXXX");

    assertTrue(cita.activa());
}
}