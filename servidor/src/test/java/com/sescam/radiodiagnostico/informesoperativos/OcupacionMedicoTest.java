package com.sescam.radiodiagnostico.informesoperativos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class OcupacionMedicoTest {

    @Test
    void libres() {

        OcupacionMedico m =
                new OcupacionMedico(
                        1,
                        10,
                        7);

        assertEquals(
                3,
                m.libres());
    }

    @Test
    void porcentaje() {

        OcupacionMedico m =
                new OcupacionMedico(
                        1,
                        10,
                        5);

        assertEquals(
                50.0,
                m.porcentaje());
    }

    @Test
    void porcentajeSinHorarios() {

        OcupacionMedico m =
                new OcupacionMedico(
                        1,
                        0,
                        0);

        assertEquals(
                0.0,
                m.porcentaje());
    }
}