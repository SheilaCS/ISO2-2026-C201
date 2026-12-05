package com.sescam.radiodiagnostico.informesoperativos;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Implementación del servicio de informes operativos (CDU20, RF16).
 * No guarda datos propios: cada informe se calcula con los datos actuales de
 * las agendas (CDU6), las citas (CDU3) y la lista de espera (CDU15).
 */
public class InformesOperativosServiceImpl implements IInformesOperativosService {

    private final IFuentesOperativas fuentes;
    private final Clock reloj;

    public InformesOperativosServiceImpl(IFuentesOperativas fuentes) {
        this(fuentes, Clock.systemDefaultZone());
    }

    public InformesOperativosServiceImpl(IFuentesOperativas fuentes, Clock reloj) {
        this.fuentes = fuentes;
        this.reloj = reloj;
    }

    @Override
    public InformeOcupacion informeOcupacion(PeriodoInforme periodo, List<Integer> medicos) {
        Set<Integer> ids = validarMedicos(periodo, medicos);
        List<CitaOperativa> activas = fuentes.citas().stream()
                .filter(CitaOperativa::activa)
                .filter(c -> periodo.contiene(c.fecha()))
                .toList();

        List<OcupacionMedico> resultado = new ArrayList<>();
        for (int idMedico : ids) {
            List<HorarioAgenda> horarios = fuentes.horariosDe(idMedico).stream()
                    .filter(h -> periodo.contiene(h.fecha()))
                    .toList();
            int ocupados = (int) horarios.stream()
                    .filter(h -> activas.stream().anyMatch(c -> h.contiene(c.fecha(), c.hora())))
                    .count();
            resultado.add(new OcupacionMedico(idMedico, horarios.size(), ocupados));
        }
        return new InformeOcupacion(periodo, resultado);
    }

    @Override
    public InformeEsperas informeEsperas(String autorizacion) {
        return new InformeEsperas(LocalDate.now(reloj), fuentes.listaEspera(autorizacion));
    }

    @Override
    public InformeCancelaciones informeCancelaciones(PeriodoInforme periodo) {
        if (periodo == null) {
            throw new IllegalArgumentException("El periodo es obligatorio");
        }
        return new InformeCancelaciones(periodo, fuentes.citas().stream()
                .filter(c -> periodo.contiene(c.fecha()))
                .toList());
    }

    private static Set<Integer> validarMedicos(PeriodoInforme periodo, List<Integer> medicos) {
        if (periodo == null) {
            throw new IllegalArgumentException("El periodo es obligatorio");
        }
        if (medicos == null || medicos.isEmpty()) {
            throw new IllegalArgumentException("Indica al menos un médico");
        }
        Set<Integer> ids = new LinkedHashSet<>();
        for (Integer id : medicos) {
            if (id == null || id <= 0) {
                throw new IllegalArgumentException(
                        "Los ID de médico deben ser enteros mayores que 0");
            }
            ids.add(id);
        }
        if (ids.size() > MAXIMO_MEDICOS) {
            throw new IllegalArgumentException(
                    "Un informe admite como máximo " + MAXIMO_MEDICOS + " médicos");
        }
        return ids;
    }
}
