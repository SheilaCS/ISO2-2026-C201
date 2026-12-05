package com.sescam.radiodiagnostico.informesoperativos;

/**
 * Ocupación de la agenda de un médico en un periodo.
 * Un horario está ocupado si tiene al menos una cita no cancelada.
 */
public record OcupacionMedico(int idMedico, int horarios, int ocupados) {

    public int libres() {
        return horarios - ocupados;
    }

    /** Porcentaje de horarios ocupados (0 si el médico no tiene horarios). */
    public double porcentaje() {
        return horarios == 0 ? 0 : ocupados * 100.0 / horarios;
    }
}
