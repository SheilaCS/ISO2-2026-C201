package com.sescam.radiodiagnostico.seguimientopaciente;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Seguimiento periódico prescrito a un paciente (CDU16), con los datos que
 * el paciente puede consultar (CDU17, RF22).
 */
public record SeguimientoPaciente(
        int id,
        int idPaciente,
        String medico,
        String tipoPrueba,
        String indicacionClinica,
        String prioridad,
        int mesesEntreRevisiones,
        LocalDate fechaPrescripcion,
        List<RevisionPaciente> revisiones) {

    public SeguimientoPaciente {
        revisiones = List.copyOf(revisiones);
    }

    /** Un seguimiento está activo mientras su última revisión no haya pasado. */
    public boolean activo(LocalDate hoy) {
        return !revisiones.isEmpty()
                && !revisiones.get(revisiones.size() - 1).fechaPrevista().isBefore(hoy);
    }

    /** Primera revisión cuya fecha prevista es hoy o posterior. */
    public Optional<RevisionPaciente> proximaRevision(LocalDate hoy) {
        return revisiones.stream()
                .filter(r -> !r.fechaPrevista().isBefore(hoy))
                .findFirst();
    }
}
