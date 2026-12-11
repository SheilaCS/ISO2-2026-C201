package com.sescam.radiodiagnostico.informesoperativos;

import java.util.List;
import java.util.Locale;

/**
 * Informe de ocupación de las agendas de varios médicos en un periodo.
 */
public record InformeOcupacion(PeriodoInforme periodo, List<OcupacionMedico> medicos) {

    public InformeOcupacion {
        medicos = List.copyOf(medicos);
    }

    public int totalHorarios() {
        return medicos.stream().mapToInt(OcupacionMedico::horarios).sum();
    }

    public int totalOcupados() {
        return medicos.stream().mapToInt(OcupacionMedico::ocupados).sum();
    }

    public double porcentajeTotal() {
        int total = totalHorarios();
        return total == 0 ? 0 : totalOcupados() * 100.0 / total;
    }

    public String texto() {
        StringBuilder sb = new StringBuilder();
        sb.append("OCUPACIÓN DE AGENDAS\n");
        sb.append("Periodo: ").append(periodo.desde()).append(" a ").append(periodo.hasta()).append('\n');
        for (OcupacionMedico m : medicos) {
            sb.append("- Médico ").append(m.idMedico())
                    .append(": ").append(m.ocupados()).append(" de ").append(m.horarios())
                    .append(" horarios ocupados (").append(porcentaje(m.porcentaje())).append(")")
                    .append(" | libres: ").append(m.libres()).append('\n');
        }
        sb.append("Total: ").append(totalOcupados()).append(" de ").append(totalHorarios())
                .append(" horarios ocupados (").append(porcentaje(porcentajeTotal())).append(")");
        return sb.toString();
    }

    static String porcentaje(double valor) {
        return String.format(Locale.ROOT, "%.1f %%", valor);
    }
}
