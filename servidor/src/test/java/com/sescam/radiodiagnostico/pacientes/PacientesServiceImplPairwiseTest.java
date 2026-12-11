package com.sescam.radiodiagnostico.pacientes;

import java.time.LocalDate;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class PacientesServiceImplPairwiseTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource(value = {
            "A1 | PAC001     | Ana     | Ruiz             | false",
            "A2 | PAC001     | ' Ana ' | ' García & Gil ' | true",
            "A3 | ' pac001 ' | Ana     | ' García & Gil ' | true",
            "A4 | ' pac001 ' | ' Ana ' | Ruiz             | true",
            "A5 | ' pac001 ' | ' Ana ' | ' García & Gil ' | false"
    }, delimiter = '|')
    void altaConCombinacionesValidas(
            String caso, String cip, String nombre, String apellidos, boolean fechaActual) {
        var servicio = new PacientesServiceImpl(new RepositorioPacientesEnMemoria());
        LocalDate fecha = fechaActual ? LocalDate.now() : LocalDate.of(1990, 5, 12);

        Paciente creado = servicio.altaPaciente(cip, nombre, apellidos, fecha);

        assertNotNull(creado.id());
        var esperado = new Paciente(
                creado.id(), "PAC001", "Ana", apellidos.strip(), fecha, true);
        assertEquals(esperado, creado);
        assertEquals(esperado, servicio.consultarPorCip("PAC001").orElseThrow());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(value = {
            "M1 | Ana     | Ruiz             | false",
            "M2 | Ana     | ' García & Gil ' | true",
            "M3 | ' Ana ' | Ruiz             | true",
            "M4 | ' Ana ' | ' García & Gil ' | false"
    }, delimiter = '|')
    void modificaConCombinacionesValidas(
            String caso, String nombre, String apellidos, boolean fechaActual) {
        var servicio = new PacientesServiceImpl(new RepositorioPacientesEnMemoria());
        Paciente original = servicio.altaPaciente(
                "PAC001", "Eva", "López", LocalDate.of(1980, 2, 1));
        LocalDate fecha = fechaActual ? LocalDate.now() : LocalDate.of(1990, 5, 12);

        Paciente actualizado = servicio.modificarPaciente(
                original.id(), nombre, apellidos, fecha);

        var esperado = new Paciente(
                original.id(), "PAC001", "Ana", apellidos.strip(), fecha, true);
        assertEquals(esperado, actualizado);
        assertEquals(esperado, servicio.consultarPorCip("PAC001").orElseThrow());
    }
}