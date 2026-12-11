package com.sescam.radiodiagnostico.seguimientopaciente;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class RevisionPacienteTest {

    @Test
    void solicitudRegistrada() {

        RevisionPaciente revision =
                new RevisionPaciente(
                        1,
                        LocalDate.now(),
                        10);

        assertTrue(
                revision.solicitudRegistrada());
    }

    @Test
    void solicitudNoRegistrada() {

        RevisionPaciente revision =
                new RevisionPaciente(
                        1,
                        LocalDate.now(),
                        null);

        assertFalse(
                revision.solicitudRegistrada());
    }
}