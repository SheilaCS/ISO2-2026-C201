package com.sescam.radiodiagnostico.seguimientopaciente;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class ProveedorSeguimientosEnMemoriaTest {

    @Test
    void listaVacia() {

        ProveedorSeguimientosEnMemoria proveedor =
                new ProveedorSeguimientosEnMemoria();

        assertTrue(
                proveedor.seguimientosDe(1)
                        .isEmpty());
    }

    @Test
    void anadirSeguimiento() {

        ProveedorSeguimientosEnMemoria proveedor =
                new ProveedorSeguimientosEnMemoria();

        proveedor.anadir(
                new SeguimientoPaciente(
                        1,
                        10,
                        "medico",
                        "RX",
                        "control",
                        "NORMAL",
                        6,
                        LocalDate.now(),
                        List.of()));

        assertEquals(
                1,
                proveedor.seguimientosDe(10)
                        .size());
    }

    @Test
    void filtraPorPaciente() {

        ProveedorSeguimientosEnMemoria proveedor =
                new ProveedorSeguimientosEnMemoria();

        proveedor.anadir(
                new SeguimientoPaciente(
                        1,
                        10,
                        "medico",
                        "RX",
                        "control",
                        "NORMAL",
                        6,
                        LocalDate.now(),
                        List.of()));

        proveedor.anadir(
                new SeguimientoPaciente(
                        2,
                        20,
                        "medico",
                        "TAC",
                        "control",
                        "ALTA",
                        6,
                        LocalDate.now(),
                        List.of()));

        assertEquals(
                1,
                proveedor.seguimientosDe(10)
                        .size());

        assertEquals(
                1,
                proveedor.seguimientosDe(20)
                        .size());
    }

    @Test
    void pacienteSinSeguimientos() {

        ProveedorSeguimientosEnMemoria proveedor =
                new ProveedorSeguimientosEnMemoria();

        assertTrue(
                proveedor.seguimientosDe(999)
                        .isEmpty());
    }
}