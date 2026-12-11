package com.sescam.radiodiagnostico.seguimientos;

import java.util.List;
import java.util.Optional;

/**
 * Almacenamiento de los seguimientos (CDU16, RF07).
 */
public interface RepositorioSeguimientos {

    /** Reserva el identificador del siguiente seguimiento. */
    int siguienteId();

    /** Guarda el seguimiento, sustituyendo el anterior con el mismo ID. */
    void guardar(Seguimiento seguimiento);

    Optional<Seguimiento> buscar(int id);

    /** Seguimientos de un paciente, ordenados por identificador. */
    List<Seguimiento> buscarPorPaciente(int idPaciente);
}
