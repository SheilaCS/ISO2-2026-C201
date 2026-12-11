package com.sescam.radiodiagnostico.informesoperativos;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class SolicitudPendienteTest {

    @Test
    void crearSolicitud() {

        SolicitudPendiente s =
                new SolicitudPendiente(
                        1,
                        "URGENTE",
                        LocalDate.now());

        assertEquals(
                1,
                s.idSolicitud());

        assertEquals(
                "URGENTE",
                s.prioridad());
    }
}