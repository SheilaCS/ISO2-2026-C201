package com.sescam.radiodiagnostico.seguimientos;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sescam.radiodiagnostico.solicitudes.Prioridad;

/**
 * Pruebas del almacenamiento en memoria de los seguimientos.
 */
@DisplayName("CDU16 · Servidor · RepositorioSeguimientosEnMemoria")
class RepositorioSeguimientosEnMemoriaTest {

    private final RepositorioSeguimientosEnMemoria repositorio =
            new RepositorioSeguimientosEnMemoria();

    private static Seguimiento seguimiento(int id, int paciente) {
        return new Seguimiento(id, paciente, "medico.demo", "TAC", "Control",
                Prioridad.ORDINARIO, 6, LocalDate.of(2026, 12, 1),
                List.of(new Revision(1, LocalDate.of(2027, 1, 15), null)));
    }

    @Test
    @DisplayName("M1. Los identificadores son consecutivos y empiezan en 1")
    void identificadoresConsecutivos() {
        assertAll(
                () -> assertEquals(1, repositorio.siguienteId()),
                () -> assertEquals(2, repositorio.siguienteId()),
                () -> assertEquals(3, repositorio.siguienteId()));
    }

    @Test
    @DisplayName("M2. Guarda, busca y sustituye un seguimiento por su ID")
    void guardarYBuscar() {
        Seguimiento original = seguimiento(1, 5);
        repositorio.guardar(original);
        Seguimiento actualizado = original.conRevision(
                original.revisiones().get(0).conSolicitud(9));
        repositorio.guardar(actualizado);

        assertAll(
                () -> assertEquals(actualizado, repositorio.buscar(1).orElseThrow()),
                () -> assertTrue(repositorio.buscar(2).isEmpty()));
    }

    @Test
    @DisplayName("M3. Busca los seguimientos de un paciente ordenados por ID")
    void buscarPorPaciente() {
        repositorio.guardar(seguimiento(3, 5));
        repositorio.guardar(seguimiento(1, 5));
        repositorio.guardar(seguimiento(2, 7));

        assertAll(
                () -> assertEquals(List.of(1, 3), repositorio.buscarPorPaciente(5).stream()
                        .map(Seguimiento::id).toList()),
                () -> assertTrue(repositorio.buscarPorPaciente(8).isEmpty()));
    }
}
