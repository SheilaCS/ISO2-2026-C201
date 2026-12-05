package com.sescam.radiodiagnostico.seguimientopaciente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class SeguimientoPacienteExceptionTest {

    @Test
    void datosInvalidos() {

        SeguimientoPacienteException ex =
                new SeguimientoPacienteException(
                        SeguimientoPacienteException.Codigo.DATOS_INVALIDOS,
                        "error");

        assertEquals(
                SeguimientoPacienteException.Codigo.DATOS_INVALIDOS,
                ex.getCodigo());

        assertEquals(
                "error",
                ex.getMessage());
    }

    @Test
    void sinPaciente() {

        SeguimientoPacienteException ex =
                new SeguimientoPacienteException(
                        SeguimientoPacienteException.Codigo.SIN_PACIENTE,
                        "sin paciente");

        assertEquals(
                SeguimientoPacienteException.Codigo.SIN_PACIENTE,
                ex.getCodigo());

        assertEquals(
                "sin paciente",
                ex.getMessage());
    }

    @Test
    void noEncontrado() {

        SeguimientoPacienteException ex =
                new SeguimientoPacienteException(
                        SeguimientoPacienteException.Codigo.NO_ENCONTRADO,
                        "no encontrado");

        assertEquals(
                SeguimientoPacienteException.Codigo.NO_ENCONTRADO,
                ex.getCodigo());

        assertEquals(
                "no encontrado",
                ex.getMessage());
    }
    
    @Test
    void servicioNoDisponible() {

        SeguimientoPacienteException ex =
                new SeguimientoPacienteException(
                        SeguimientoPacienteException.Codigo.SERVICIO_NO_DISPONIBLE,
                        "caido");

        assertEquals(
                SeguimientoPacienteException.Codigo.SERVICIO_NO_DISPONIBLE,
                ex.getCodigo());

        assertEquals(
                "caido",
                ex.getMessage());
    }
}