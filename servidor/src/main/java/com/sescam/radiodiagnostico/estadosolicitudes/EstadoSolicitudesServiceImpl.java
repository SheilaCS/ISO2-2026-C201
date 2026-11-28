package com.sescam.radiodiagnostico.estadosolicitudes;

import java.util.Comparator;
import java.util.Optional;

/**
 * Calcula el estado de una solicitud a partir de los módulos de los que
 * depende el RF08 (CDU14). No guarda datos: consulta siempre en directo.
 */
public class EstadoSolicitudesServiceImpl implements IEstadoSolicitudesService {

    private final IFuentesEstado fuentes;

    public EstadoSolicitudesServiceImpl(IFuentesEstado fuentes) {
        if (fuentes == null) {
            throw new IllegalArgumentException("Las fuentes de datos son obligatorias.");
        }
        this.fuentes = fuentes;
    }

    @Override
    public Optional<ResultadoEstado> consultarEstado(int idSolicitud, String autorizacion) {
        if (idSolicitud <= 0) {
            throw new IllegalArgumentException("El ID de solicitud debe ser mayor que 0.");
        }

        Optional<SolicitudConsultada> solicitud =
                fuentes.consultarSolicitud(idSolicitud, autorizacion);
        if (solicitud.isEmpty()) {
            return Optional.empty();
        }

        // La cita activa más reciente de esta solicitud
        Optional<CitaSolicitud> cita = fuentes.citasDePaciente(solicitud.get().idPaciente())
                .stream()
                .filter(c -> c.idSolicitud() == idSolicitud)
                .filter(CitaSolicitud::activa)
                .max(Comparator.comparingInt(CitaSolicitud::idCita));

        if (cita.isEmpty()) {
            return Optional.of(new ResultadoEstado(
                    EstadoSolicitud.PENDIENTE_DE_CITA, solicitud.get(), null, null));
        }

        Optional<RealizacionSolicitud> realizacion =
                fuentes.realizacionDeCita(cita.get().idCita(), autorizacion);

        return Optional.of(new ResultadoEstado(
                realizacion.isPresent() ? EstadoSolicitud.REALIZADA : EstadoSolicitud.CITADA,
                solicitud.get(), cita.get(), realizacion.orElse(null)));
    }

    @Override
    public String consultarAgenda(int idMedico) {
        if (idMedico <= 0) {
            throw new IllegalArgumentException("El ID de médico debe ser mayor que 0.");
        }
        return fuentes.agendaDeMedico(idMedico);
    }
}
