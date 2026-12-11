package com.sescam.radiodiagnostico.estadisticas;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("CDU19 · Servicio de estadísticas del médico")
class EstadisticasServiceImplTest {

    private static final LocalDate D = LocalDate.of(2026, 12, 1);

    /** Fuentes de mentira: devuelven los datos que preparamos en cada prueba. */
    private static class FuentesFalsas implements IFuentesEstadisticas {
        List<SolicitudMedico> solicitudes = new ArrayList<>();
        Map<Integer, List<CitaMedico>> citas = new HashMap<>();
        List<RealizacionMedico> realizaciones = new ArrayList<>();
        RuntimeException fallo;
        int llamadas;

        @Override
        public List<SolicitudMedico> solicitudesDelMedico(String autorizacion) {
            llamadas++;
            if (fallo != null) {
                throw fallo;
            }
            return solicitudes;
        }

        @Override
        public List<CitaMedico> citasDePaciente(int idPaciente) {
            llamadas++;
            return citas.getOrDefault(idPaciente, List.of());
        }

        @Override
        public List<RealizacionMedico> realizaciones(String autorizacion) {
            llamadas++;
            return realizaciones;
        }
    }

    private FuentesFalsas fuentes;
    private EstadisticasServiceImpl servicio;

    /*
     * Datos de ejemplo:
     *  S1  paciente 10  RM   URGENTE     día D     cita D+2,  realizada D+4
     *  S2  paciente 10  TAC  PREFERENTE  día D+1   cita D+3 cancelada y cita D+5
     *  S3  paciente 20  RM   URGENTE     día D+10  cita D+11, realizada D+12 con incidencia
     *  La solicitud 99 es de otro médico: su cita y su realización no deben contar.
     */
    @BeforeEach
    void preparar() {
        fuentes = new FuentesFalsas();
        servicio = new EstadisticasServiceImpl(fuentes);

        fuentes.solicitudes.add(new SolicitudMedico(1, 10, "RM", "URGENTE", D));
        fuentes.solicitudes.add(new SolicitudMedico(2, 10, "TAC", "PREFERENTE", D.plusDays(1)));
        fuentes.solicitudes.add(new SolicitudMedico(3, 20, "RM", "URGENTE", D.plusDays(10)));

        fuentes.citas.put(10, List.of(
                new CitaMedico(101, 1, D.plusDays(2), "PROGRAMADA"),
                new CitaMedico(102, 2, D.plusDays(3), "CANCELADA"),
                new CitaMedico(103, 2, D.plusDays(5), "CONFIRMADA")));
        fuentes.citas.put(20, List.of(
                new CitaMedico(104, 3, D.plusDays(11), "PROGRAMADA"),
                new CitaMedico(105, 99, D.plusDays(11), "CANCELADA")));

        fuentes.realizaciones.add(new RealizacionMedico(1, D.plusDays(4), "REALIZADA"));
        fuentes.realizaciones.add(new RealizacionMedico(3, D.plusDays(12),
                "REALIZADA_CON_INCIDENCIA"));
        fuentes.realizaciones.add(new RealizacionMedico(99, D.plusDays(12), "REALIZADA"));
    }

    @Test
    @DisplayName("Sin periodo calcula recursos, tiempos y adherencia de todas las solicitudes")
    void calcularSinPeriodo() {
        EstadisticasMedico e = servicio.calcular("auth", null, null);

        assertEquals(3, e.totalSolicitudes());
        assertEquals(Map.of("RM", 2, "TAC", 1), e.porTipoPrueba());
        assertEquals(Map.of("URGENTE", 2, "PREFERENTE", 1), e.porPrioridad());
        assertEquals(3, e.conCita());
        assertEquals(2, e.realizadas());
        assertEquals(1, e.conIncidencia());
        assertEquals(1, e.citasCanceladas());
        assertEquals(7.0 / 3, e.mediaDiasHastaCita(), 0.001);
        assertEquals(3.0, e.mediaDiasHastaRealizacion(), 0.001);
        assertEquals(200.0 / 3, e.adherencia(), 0.001);
    }

    @Test
    @DisplayName("Las citas y realizaciones de solicitudes ajenas no cuentan")
    void ignoraDatosAjenos() {
        fuentes.solicitudes.remove(2);
        fuentes.solicitudes.remove(1);

        EstadisticasMedico e = servicio.calcular("auth", null, null);

        assertEquals(1, e.totalSolicitudes());
        assertEquals(0, e.citasCanceladas());
        assertEquals(1, e.realizadas());
    }

    @ParameterizedTest(name = "desde={0}, hasta={1} → {2} solicitudes")
    @DisplayName("Combinaciones de periodo (pairwise de desde y hasta)")
    @CsvSource(nullValues = "-", value = {
        "-, -,  3",
        "-, 1,  2",
        "-, 10, 3",
        "0, -,  3",
        "0, 1,  2",
        "0, 10, 3",
        "1, -,  2",
        "1, 1,  1",
        "1, 10, 2"
    })
    void periodoValido(Integer desde, Integer hasta, int esperadas) {
        EstadisticasMedico e = servicio.calcular("auth",
                desde == null ? null : D.plusDays(desde),
                hasta == null ? null : D.plusDays(hasta));

        assertEquals(esperadas, e.totalSolicitudes());
    }

    @Test
    @DisplayName("Un periodo de un solo día incluye ese día (valor límite)")
    void periodoDeUnDia() {
        EstadisticasMedico e = servicio.calcular("auth", D, D);

        assertEquals(1, e.totalSolicitudes());
        assertEquals(Map.of("RM", 1), e.porTipoPrueba());
    }

    @Test
    @DisplayName("Una fecha inicial posterior a la final se rechaza sin consultar nada")
    void periodoInvertido() {
        assertThrows(IllegalArgumentException.class,
                () -> servicio.calcular("auth", D.plusDays(1), D));
        assertEquals(0, fuentes.llamadas);
    }

    @Test
    @DisplayName("Un médico sin solicitudes obtiene ceros y no se consultan realizaciones")
    void sinSolicitudes() {
        fuentes.solicitudes.clear();

        EstadisticasMedico e = servicio.calcular("auth", null, null);

        assertEquals(0, e.totalSolicitudes());
        assertNull(e.adherencia());
        assertNull(e.mediaDiasHastaCita());
        assertNull(e.mediaDiasHastaRealizacion());
        assertEquals(1, fuentes.llamadas);
        assertTrue(e.texto().contains("Por tipo de prueba: sin datos"));
        assertTrue(e.texto().contains("Adherencia: sin datos"));
    }

    @Test
    @DisplayName("Si un servidor de origen falla, el error se propaga")
    void fuenteNoDisponible() {
        fuentes.fallo = new IllegalStateException("Servidor de solicitudes no disponible");

        assertThrows(IllegalStateException.class,
                () -> servicio.calcular("auth", null, null));
    }

    @Test
    @DisplayName("El texto muestra los datos ordenados y con un decimal")
    void texto() {
        String texto = servicio.calcular("auth", null, null).texto();

        assertTrue(texto.contains("Solicitudes: 3"));
        assertTrue(texto.contains("Por tipo de prueba: RM = 2, TAC = 1"));
        assertTrue(texto.contains("Por prioridad: PREFERENTE = 1, URGENTE = 2"));
        assertTrue(texto.contains("Adherencia: 66.7 %"));
        assertTrue(texto.contains("Media de días hasta la cita: 2.3"));
        assertTrue(texto.contains("Media de días hasta la realización: 3.0"));
    }
}