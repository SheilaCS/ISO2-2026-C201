package com.sescam.radiodiagnostico.estadisticas;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class EstadisticasServiceImpl
        implements IEstadisticasService {

    private final IFuentesEstadisticas fuentes;

    public EstadisticasServiceImpl(
            IFuentesEstadisticas fuentes) {

        this.fuentes = fuentes;
    }

    // IT19: estadísticas individuales del médico.
    @Override
    public EstadisticasMedico calcular(
            String autorizacion,
            LocalDate desde,
            LocalDate hasta) {

        return calcularEstadisticas(
                autorizacion, desde, hasta, false);
    }

    // IT21: estadísticas globales.
    @Override
    public EstadisticasMedico calcularGlobales(
            String autorizacion,
            LocalDate desde,
            LocalDate hasta) {

        return calcularEstadisticas(
                autorizacion, desde, hasta, true);
    }

    private EstadisticasMedico calcularEstadisticas(
            String autorizacion,
            LocalDate desde,
            LocalDate hasta,
            boolean global) {

        if (desde != null && hasta != null
                && desde.isAfter(hasta)) {

            throw new IllegalArgumentException(
                    "La fecha inicial no puede ser posterior a la final");
        }

        // 1. Obtener las solicitudes.
        List<SolicitudMedico> origen;

        if (global) {

            origen = fuentes.solicitudesGlobales(
                    autorizacion);

        } else {

            origen = fuentes.solicitudesDelMedico(
                    autorizacion);
        }

        // Filtrar las solicitudes por periodo.
        List<SolicitudMedico> solicitudes =
                new ArrayList<>();

        for (SolicitudMedico s : origen) {

            boolean despues = desde == null
                    || !s.fecha().isBefore(desde);

            boolean antes = hasta == null
                    || !s.fecha().isAfter(hasta);

            if (despues && antes) {

                solicitudes.add(s);
            }
        }

        Set<Integer> ids = new HashSet<>();

        for (SolicitudMedico s : solicitudes) {

            ids.add(s.id());
        }

        // 2. Estadísticas por tipo y prioridad.
        Map<String, Integer> porTipo = new HashMap<>();

        Map<String, Integer> porPrioridad =
                new HashMap<>();

        for (SolicitudMedico s : solicitudes) {

            porTipo.merge(
                    s.tipoPrueba(), 1, Integer::sum);

            porPrioridad.merge(
                    s.prioridad(), 1, Integer::sum);
        }

        // 3. Obtener las citas correspondientes.
        Map<Integer, CitaMedico> primeraCita =
                new HashMap<>();

        int canceladas = 0;

        Set<Integer> pacientes = new HashSet<>();

        for (SolicitudMedico s : solicitudes) {

            pacientes.add(s.idPaciente());
        }

        for (int paciente : pacientes) {

            for (CitaMedico c :
                    fuentes.citasDePaciente(paciente)) {

                if (!ids.contains(c.idSolicitud())) {

                    continue;
                }

                if (c.cancelada()) {

                    canceladas++;

                } else {

                    primeraCita.merge(
                            c.idSolicitud(), c,
                            (a, b) ->
                                a.fecha().isAfter(b.fecha())
                                ? b : a);
                }
            }
        }

        // 4. Obtener las realizaciones.
        Map<Integer, RealizacionMedico> realizacion =
                new HashMap<>();

        if (!solicitudes.isEmpty()) {

            List<RealizacionMedico> origenRealizaciones;

            if (global) {

                origenRealizaciones =
                        fuentes.realizacionesGlobales(
                                autorizacion);

            } else {

                origenRealizaciones =
                        fuentes.realizaciones(
                                autorizacion);
            }

            for (RealizacionMedico r : origenRealizaciones) {

                if (ids.contains(r.idSolicitud())) {

                    realizacion.merge(
                            r.idSolicitud(), r,
                            (a, b) ->
                                a.fecha().isAfter(b.fecha())
                                ? b : a);
                }
            }
        }

        // Contabilizar las incidencias.
        int conIncidencia = 0;

        for (RealizacionMedico r : realizacion.values()) {

            if (r.conIncidencia()) {

                conIncidencia++;
            }
        }

        // Una prueba realizada también cuenta como citada.
        Set<Integer> citadas =
                new HashSet<>(primeraCita.keySet());

        citadas.addAll(realizacion.keySet());

        // 5. Calcular los tiempos medios.
        List<Long> diasCita = new ArrayList<>();

        List<Long> diasRealizacion = new ArrayList<>();

        for (SolicitudMedico s : solicitudes) {

            Optional.ofNullable(
                    primeraCita.get(s.id()))
                    .ifPresent(c ->
                        diasCita.add(
                            ChronoUnit.DAYS.between(
                                    s.fecha(), c.fecha())));

            Optional.ofNullable(
                    realizacion.get(s.id()))
                    .ifPresent(r ->
                        diasRealizacion.add(
                            ChronoUnit.DAYS.between(
                                    s.fecha(), r.fecha())));
        }

        return new EstadisticasMedico(
                solicitudes.size(),
                porTipo,
                porPrioridad,
                citadas.size(),
                realizacion.size(),
                conIncidencia,
                canceladas,
                media(diasCita),
                media(diasRealizacion));
    }

    private static Double media(List<Long> valores) {

        if (valores.isEmpty()) {

            return null;
        }

        long suma = 0;

        for (long v : valores) {

            suma += v;
        }

        return (double) suma / valores.size();
    }
}