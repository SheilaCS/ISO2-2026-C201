package com.sescam.radiodiagnostico.informesoperativos;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

class InformesOperativosServiceImplTest {

    private static class FuentesStub
            implements IFuentesOperativas {

        @Override
        public List<HorarioAgenda> horariosDe(int idMedico) {

            return List.of(
                    new HorarioAgenda(
                            1,
                            idMedico,
                            LocalDate.of(2026, 1, 10),
                            LocalTime.of(9, 0),
                            LocalTime.of(10, 0)));
        }

        @Override
        public List<CitaOperativa> citas() {

            return List.of(
                    new CitaOperativa(
                            1,
                            1,
                            LocalDate.of(2026, 1, 10),
                            LocalTime.of(9, 30),
                            "CONFIRMADA"));
        }

        @Override
        public List<SolicitudPendiente> listaEspera(String autorizacion) {

            return List.of(
                    new SolicitudPendiente(
                            1,
                            "URGENTE",
                            LocalDate.of(2026,1,1)));
        }
    }

    @Test
    void informeOcupacionCorrecto() {

        InformesOperativosServiceImpl servicio =
                new InformesOperativosServiceImpl(
                        new FuentesStub());

        InformeOcupacion informe =
                servicio.informeOcupacion(
                        PeriodoInforme.de(
                                "2026-01-01",
                                "2026-12-31"),
                        List.of(1));

        assertEquals(
                1,
                informe.totalOcupados());
    }

    @Test
    void periodoNull() {

        InformesOperativosServiceImpl servicio =
                new InformesOperativosServiceImpl(
                        new FuentesStub());

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.informeOcupacion(
                        null,
                        List.of(1)));
    }

    @Test
    void medicosNull() {

        InformesOperativosServiceImpl servicio =
                new InformesOperativosServiceImpl(
                        new FuentesStub());

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.informeOcupacion(
                        PeriodoInforme.de(
                                "2026-01-01",
                                "2026-12-31"),
                        null));
    }

    @Test
    void medicoNegativo() {

        InformesOperativosServiceImpl servicio =
                new InformesOperativosServiceImpl(
                        new FuentesStub());

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.informeOcupacion(
                        PeriodoInforme.de(
                                "2026-01-01",
                                "2026-12-31"),
                        List.of(-1)));
    }

    @Test
    void informeEsperas() {

        InformesOperativosServiceImpl servicio =
                new InformesOperativosServiceImpl(
                        new FuentesStub(),
                        Clock.fixed(
                                Instant.parse(
                                        "2026-12-31T00:00:00Z"),
                                ZoneId.systemDefault()));

        assertEquals(
                1,
                servicio.informeEsperas(
                        "Basic x")
                        .total());
    }

    @Test
    void informeCancelaciones() {

        InformesOperativosServiceImpl servicio =
                new InformesOperativosServiceImpl(
                        new FuentesStub());

        assertNotNull(
                servicio.informeCancelaciones(
                        PeriodoInforme.de(
                                "2026-01-01",
                                "2026-12-31")));
    }

    @Test
    void informeCancelacionesPeriodoNull() {

        InformesOperativosServiceImpl servicio =
                new InformesOperativosServiceImpl(
                        new FuentesStub());

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.informeCancelaciones(
                        null));
    }

    
}