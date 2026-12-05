package com.sescam.radiodiagnostico.informesoperativos;

import java.util.List;

/**
 * Informe de cancelaciones de las citas de un periodo.
 */
public record InformeCancelaciones(PeriodoInforme periodo, List<CitaOperativa> citas) {

    public InformeCancelaciones {
        citas = List.copyOf(citas);
    }

    public int total() {
        return citas.size();
    }

    public int canceladas() {
        return (int) citas.stream().filter(CitaOperativa::cancelada).count();
    }

    public int cambiosSolicitados() {
        return (int) citas.stream().filter(CitaOperativa::cambioSolicitado).count();
    }

    public double porcentajeCanceladas() {
        return total() == 0 ? 0 : canceladas() * 100.0 / total();
    }

    public String texto() {
        return "CANCELACIONES\n"
                + "Periodo: " + periodo.desde() + " a " + periodo.hasta() + "\n"
                + "Citas del periodo: " + total() + "\n"
                + "Citas canceladas: " + canceladas()
                + " (" + InformeOcupacion.porcentaje(porcentajeCanceladas()) + ")\n"
                + "Cambios solicitados por el paciente: " + cambiosSolicitados();
    }
}
