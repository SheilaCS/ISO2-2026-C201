package com.sescam.radiodiagnostico.seguimientos;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.sescam.radiodiagnostico.solicitudes.Prioridad;

/**
 * Seguimiento periódico prescrito por un médico (CDU16, RF07).
 *
 * La lista de revisiones no se puede modificar: para registrar una
 * solicitud generada se crea una copia con {@link #conRevision(Revision)}.
 */
public record Seguimiento(
        int id,
        int idPaciente,
        String medico,
        String tipoPrueba,
        String indicacionClinica,
        Prioridad prioridad,
        int mesesEntreRevisiones,
        LocalDate fechaPrescripcion,
        List<Revision> revisiones) {

    public Seguimiento {
        revisiones = List.copyOf(revisiones);
    }

    /** Fecha prevista de la última revisión. */
    public LocalDate fechaFin() {
        return revisiones.get(revisiones.size() - 1).fechaPrevista();
    }

    /** Un seguimiento está activo mientras su última revisión no haya pasado. */
    public boolean activo(LocalDate hoy) {
        return !fechaFin().isBefore(hoy);
    }

    /** Número de revisiones que todavía no tienen solicitud en el CDU2. */
    public long revisionesPendientes() {
        return revisiones.stream().filter(r -> !r.tieneSolicitud()).count();
    }

    /** Devuelve una copia del seguimiento con esa revisión sustituida. */
    public Seguimiento conRevision(Revision revision) {
        List<Revision> nuevas = new ArrayList<>(revisiones);
        nuevas.set(revision.numero() - 1, revision);
        return new Seguimiento(id, idPaciente, medico, tipoPrueba, indicacionClinica,
                prioridad, mesesEntreRevisiones, fechaPrescripcion, nuevas);
    }
}
