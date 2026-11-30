package com.sescam.radiodiagnostico.estadosolicitudes;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class CitaSolicitudTest {

    @Test
    void citaActiva() {

        CitaSolicitud cita =
                new CitaSolicitud(
                        1,
                        2,
                        "2026-01-01",
                        "10:00",
                        "PROGRAMADA");

        assertTrue(
                cita.activa());
    }

    @Test
    void citaCancelada() {

        CitaSolicitud cita =
                new CitaSolicitud(
                        1,
                        2,
                        "2026-01-01",
                        "10:00",
                        "CANCELADA");

        assertFalse(
                cita.activa());
    }

    @Test
    void citaCanceladaMinusculas() {

        CitaSolicitud cita =
                new CitaSolicitud(
                        1,
                        2,
                        "2026-01-01",
                        "10:00",
                        "cancelada");

        assertFalse(
                cita.activa());
    }
}