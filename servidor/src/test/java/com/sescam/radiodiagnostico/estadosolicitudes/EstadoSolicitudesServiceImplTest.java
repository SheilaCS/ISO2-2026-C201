package com.sescam.radiodiagnostico.estadosolicitudes;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class EstadoSolicitudesServiceImplTest {

    @Test
    void constructorNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new EstadoSolicitudesServiceImpl(
                        null));
    }

    @Test
    void solicitudInexistente() {

        IFuentesEstado fuentes =
                new IFuentesEstado() {

                    @Override
                    public Optional<SolicitudConsultada> consultarSolicitud(
                            int id,
                            String auth) {

                        return Optional.empty();
                    }

                    @Override
                    public List<CitaSolicitud> citasDePaciente(
                            int idPaciente) {

                        return List.of();
                    }

                    @Override
                    public Optional<RealizacionSolicitud> realizacionDeCita(
                            int idCita,
                            String auth) {

                        return Optional.empty();
                    }

                    @Override
                    public String agendaDeMedico(
                            int idMedico) {

                        return "";
                    }
                };

        EstadoSolicitudesServiceImpl servicio =
                new EstadoSolicitudesServiceImpl(
                        fuentes);

        assertTrue(
                servicio.consultarEstado(
                        1,
                        "")
                        .isEmpty());
    }

    @Test
    void pendienteDeCita() {

        IFuentesEstado fuentes =
                new FuentesEstadoFake(
                        EstadoSolicitud.PENDIENTE_DE_CITA);

        EstadoSolicitudesServiceImpl servicio =
                new EstadoSolicitudesServiceImpl(
                        fuentes);

        ResultadoEstado r =
                servicio.consultarEstado(
                        1,
                        "")
                        .orElseThrow();

        assertEquals(
                EstadoSolicitud.PENDIENTE_DE_CITA,
                r.estado());
    }

    @Test
    void citada() {

        IFuentesEstado fuentes =
                new FuentesEstadoFake(
                        EstadoSolicitud.CITADA);

        EstadoSolicitudesServiceImpl servicio =
                new EstadoSolicitudesServiceImpl(
                        fuentes);

        ResultadoEstado r =
                servicio.consultarEstado(
                        1,
                        "")
                        .orElseThrow();

        assertEquals(
                EstadoSolicitud.CITADA,
                r.estado());
    }

    @Test
    void realizada() {

        IFuentesEstado fuentes =
                new FuentesEstadoFake(
                        EstadoSolicitud.REALIZADA);

        EstadoSolicitudesServiceImpl servicio =
                new EstadoSolicitudesServiceImpl(
                        fuentes);

        ResultadoEstado r =
                servicio.consultarEstado(
                        1,
                        "")
                        .orElseThrow();

        assertEquals(
                EstadoSolicitud.REALIZADA,
                r.estado());
    }

    @Test
    void agendaInvalida() {

        EstadoSolicitudesServiceImpl servicio =
                new EstadoSolicitudesServiceImpl(
                        new FuentesEstadoFake(
                                EstadoSolicitud.CITADA));

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.consultarAgenda(
                        0));
    }

    private static class FuentesEstadoFake
            implements IFuentesEstado {

        private final EstadoSolicitud estado;

        FuentesEstadoFake(
                EstadoSolicitud estado) {

            this.estado = estado;
        }

        @Override
        public Optional<SolicitudConsultada> consultarSolicitud(
                int id,
                String auth) {

            return Optional.of(
                    new SolicitudConsultada(
                            id,
                            10,
                            "detalle"));
        }

        @Override
        public List<CitaSolicitud> citasDePaciente(
                int idPaciente) {

            if (estado ==
                    EstadoSolicitud.PENDIENTE_DE_CITA) {

                return List.of();
            }

            return List.of(
                    new CitaSolicitud(
                            1,
                            1,
                            "2026",
                            "10:00",
                            "PROGRAMADA"));
        }

        @Override
        public Optional<RealizacionSolicitud> realizacionDeCita(
                int idCita,
                String auth) {

            if (estado ==
                    EstadoSolicitud.REALIZADA) {

                return Optional.of(
                        new RealizacionSolicitud(
                                "2026",
                                "OK"));
            }

            return Optional.empty();
        }

        @Override
        public String agendaDeMedico(
                int idMedico) {

            return "AGENDA";
        }
    }

    @Test
void consultarEstadoIdInvalido() {

    EstadoSolicitudesServiceImpl servicio =
            new EstadoSolicitudesServiceImpl(
                    new FuentesEstadoFake(
                            EstadoSolicitud.CITADA));

    assertThrows(
            IllegalArgumentException.class,
            () -> servicio.consultarEstado(
                    0,
                    null));
}

@Test
void consultarAgendaCorrecta() {

    EstadoSolicitudesServiceImpl servicio =
            new EstadoSolicitudesServiceImpl(
                    new FuentesEstadoFake(
                            EstadoSolicitud.CITADA));

    String agenda =
            servicio.consultarAgenda(
                    1);

    assertEquals(
            "AGENDA",
            agenda);
}

@Test
void citaCanceladaNoCuentaComoActiva() {

    IFuentesEstado fuentes =
            new IFuentesEstado() {

                @Override
                public Optional<SolicitudConsultada> consultarSolicitud(
                        int id,
                        String auth) {

                    return Optional.of(
                            new SolicitudConsultada(
                                    id,
                                    1,
                                    "detalle"));
                }

                @Override
                public List<CitaSolicitud> citasDePaciente(
                        int idPaciente) {

                    return List.of(
                            new CitaSolicitud(
                                    10,
                                    1,
                                    "2026-01-01",
                                    "10:00",
                                    "CANCELADA"));
                }

                @Override
                public Optional<RealizacionSolicitud> realizacionDeCita(
                        int idCita,
                        String auth) {

                    return Optional.empty();
                }

                @Override
                public String agendaDeMedico(
                        int idMedico) {

                    return "AGENDA";
                }
            };

    EstadoSolicitudesServiceImpl servicio =
            new EstadoSolicitudesServiceImpl(
                    fuentes);

    ResultadoEstado resultado =
            servicio.consultarEstado(
                    1,
                    null)
                    .orElseThrow();

    assertEquals(
            EstadoSolicitud.PENDIENTE_DE_CITA,
            resultado.estado());
}

@Test
void consultarEstadoIdNegativo() {

    EstadoSolicitudesServiceImpl servicio =
            new EstadoSolicitudesServiceImpl(
                    new FuentesEstadoFake(
                            EstadoSolicitud.CITADA));

    assertThrows(
            IllegalArgumentException.class,
            () -> servicio.consultarEstado(
                    -1,
                    null));
}
}