package com.sescam.radiodiagnostico.informesoperativos;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class HorarioAgendaTest {

    @Test
    void contieneHora() {

        HorarioAgenda horario =
                new HorarioAgenda(
                        1,
                        10,
                        LocalDate.now(),
                        LocalTime.of(9, 0),
                        LocalTime.of(12, 0));

        assertTrue(
                horario.contiene(
                        LocalDate.now(),
                        LocalTime.of(10, 0)));
    }

    @Test
    void fechaDistinta() {

        HorarioAgenda horario =
                new HorarioAgenda(
                        1,
                        10,
                        LocalDate.now(),
                        LocalTime.of(9, 0),
                        LocalTime.of(12, 0));

        assertFalse(
                horario.contiene(
                        LocalDate.now().plusDays(1),
                        LocalTime.of(10, 0)));
    }

    @Test
    void antesDelInicio() {

        HorarioAgenda horario =
                new HorarioAgenda(
                        1,
                        10,
                        LocalDate.now(),
                        LocalTime.of(9, 0),
                        LocalTime.of(12, 0));

        assertFalse(
                horario.contiene(
                        LocalDate.now(),
                        LocalTime.of(8, 0)));
    }

    @Test
    void igualAlFinal() {

        HorarioAgenda horario =
                new HorarioAgenda(
                        1,
                        10,
                        LocalDate.now(),
                        LocalTime.of(9, 0),
                        LocalTime.of(12, 0));

        assertFalse(
                horario.contiene(
                        LocalDate.now(),
                        LocalTime.of(12, 0)));
    }
}