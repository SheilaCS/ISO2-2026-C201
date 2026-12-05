package com.sescam.radiodiagnostico.informesoperativos;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Horario de la agenda de un médico, obtenido del servidor de agendas (CDU6, RF14).
 */
public record HorarioAgenda(int idHorario, int idMedico, LocalDate fecha,
        LocalTime inicio, LocalTime fin) {

    /** Indica si una cita de esa fecha y hora cae dentro del horario. */
    public boolean contiene(LocalDate dia, LocalTime hora) {
        return fecha.equals(dia) && !hora.isBefore(inicio) && hora.isBefore(fin);
    }
}
