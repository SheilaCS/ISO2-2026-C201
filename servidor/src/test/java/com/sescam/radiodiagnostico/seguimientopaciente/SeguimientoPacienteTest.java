package com.sescam.radiodiagnostico.seguimientopaciente;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class SeguimientoPacienteTest {

    @Test
    void seguimientoActivo() {

        SeguimientoPaciente seguimiento =
                new SeguimientoPaciente(
                        1,
                        10,
                        "medico",
                        "RX",
                        "control",
                        "NORMAL",
                        6,
                        LocalDate.now().minusMonths(1),
                        List.of(
                                new RevisionPaciente(
                                        1,
                                        LocalDate.now().plusDays(10),
                                        null)));

        assertTrue(
                seguimiento.activo(
                        LocalDate.now()));
    }

    @Test
    void seguimientoFinalizado() {

        SeguimientoPaciente seguimiento =
                new SeguimientoPaciente(
                        1,
                        10,
                        "medico",
                        "RX",
                        "control",
                        "NORMAL",
                        6,
                        LocalDate.now().minusYears(1),
                        List.of(
                                new RevisionPaciente(
                                        1,
                                        LocalDate.now().minusDays(1),
                                        null)));

        assertFalse(
                seguimiento.activo(
                        LocalDate.now()));
    }

    @Test
    void seguimientoSinRevisiones() {

        SeguimientoPaciente seguimiento =
                new SeguimientoPaciente(
                        1,
                        10,
                        "medico",
                        "RX",
                        "control",
                        "NORMAL",
                        6,
                        LocalDate.now(),
                        List.of());

        assertFalse(
                seguimiento.activo(
                        LocalDate.now()));
    }

    @Test
    void revisionHoySigueActiva() {

        SeguimientoPaciente seguimiento =
                new SeguimientoPaciente(
                        1,
                        10,
                        "medico",
                        "RX",
                        "control",
                        "NORMAL",
                        6,
                        LocalDate.now(),
                        List.of(
                                new RevisionPaciente(
                                        1,
                                        LocalDate.now(),
                                        null)));

        assertTrue(
                seguimiento.activo(
                        LocalDate.now()));
    }

    @Test
    void proximaRevisionExiste() {

        RevisionPaciente revision =
                new RevisionPaciente(
                        2,
                        LocalDate.now().plusDays(20),
                        null);

        SeguimientoPaciente seguimiento =
                new SeguimientoPaciente(
                        1,
                        10,
                        "medico",
                        "RX",
                        "control",
                        "NORMAL",
                        6,
                        LocalDate.now(),
                        List.of(
                                new RevisionPaciente(
                                        1,
                                        LocalDate.now().minusDays(5),
                                        null),
                                revision));

        Optional<RevisionPaciente> resultado =
                seguimiento.proximaRevision(
                        LocalDate.now());

        assertTrue(
                resultado.isPresent());

        assertEquals(
                2,
                resultado.get().numero());
    }

    @Test
    void proximaRevisionNoExiste() {

        SeguimientoPaciente seguimiento =
                new SeguimientoPaciente(
                        1,
                        10,
                        "medico",
                        "RX",
                        "control",
                        "NORMAL",
                        6,
                        LocalDate.now(),
                        List.of(
                                new RevisionPaciente(
                                        1,
                                        LocalDate.now().minusDays(30),
                                        null)));

        assertTrue(
                seguimiento.proximaRevision(
                        LocalDate.now())
                        .isEmpty());
    }

    @Test
    void proximaRevisionHoy() {

        RevisionPaciente revision =
                new RevisionPaciente(
                        10,
                        LocalDate.now(),
                        null);

        SeguimientoPaciente seguimiento =
                new SeguimientoPaciente(
                        1,
                        10,
                        "medico",
                        "RX",
                        "control",
                        "NORMAL",
                        6,
                        LocalDate.now(),
                        List.of(revision));

        Optional<RevisionPaciente> resultado =
                seguimiento.proximaRevision(
                        LocalDate.now());

        assertTrue(
                resultado.isPresent());

        assertEquals(
                10,
                resultado.get().numero());
    }

    @Test
    void listaRevisionesEsInmutable() {

        RevisionPaciente revision =
                new RevisionPaciente(
                        1,
                        LocalDate.now(),
                        null);

        SeguimientoPaciente seguimiento =
                new SeguimientoPaciente(
                        1,
                        10,
                        "medico",
                        "RX",
                        "control",
                        "NORMAL",
                        6,
                        LocalDate.now(),
                        List.of(revision));

        try {

            seguimiento.revisiones().add(
                    revision);

            assertFalse(true);

        } catch (UnsupportedOperationException e) {

            assertTrue(true);
        }
    }
}