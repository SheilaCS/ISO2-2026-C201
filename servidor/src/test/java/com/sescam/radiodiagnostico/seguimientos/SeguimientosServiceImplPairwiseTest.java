package com.sescam.radiodiagnostico.seguimientos;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.sescam.radiodiagnostico.seguimientos.SeguimientosException.Codigo;
import com.sescam.radiodiagnostico.solicitudes.Prioridad;

/**
 * Casos de prueba del CDU16 diseñados con clases de equivalencia y pairwise.
 * Los valores válidos se combinan por pairwise y cada valor no válido se
 * prueba por separado (en {@link SeguimientosServiceImplTest}). La tabla de
 * casos está en la wiki, página "Iteración 16".
 */
@DisplayName("CDU16 · Servidor · SeguimientosServiceImpl (pairwise)")
class SeguimientosServiceImplPairwiseTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);
    private static final String MEDICO = "medico.demo";
    private static final String AUTORIZACION = "Basic bWVkaWNvLmRlbW86ZGVtbw==";

    private GeneradorFalso generador;
    private SeguimientosServiceImpl servicio;

    @BeforeEach
    void setUp() {
        generador = new GeneradorFalso();
        Clock reloj = Clock.fixed(HOY.atStartOfDay(ZoneId.of("Europe/Madrid")).toInstant(),
                ZoneId.of("Europe/Madrid"));
        servicio = new SeguimientosServiceImpl(new RepositorioSeguimientosEnMemoria(),
                generador, reloj);
    }

    // ---------- prescribir(medico, autorizacion, datos) ----------

    /*
     * Cuatro parámetros con tres valores de sus clases válidas:
     *   prioridad (CV4, CV5, CV6): URGENTE, PREFERENTE, ORDINARIO
     *   primera revisión (CV7): hoy (2026-12-01), 2027-01-15, hoy + 365 (2027-12-01)
     *   meses entre revisiones (CV8): 1, 6, 24
     *   número de revisiones (CV9): 1, 4, 12
     * Las 9 filas son la matriz ortogonal L9(3^4): cubren todos los pares de
     * valores frente a las 81 combinaciones del producto cartesiano. Cada fila
     * usa un paciente distinto para no chocar con la regla de duplicados.
     */
    @ParameterizedTest(name = "PS{0}. {1}, {2}, cada {3} meses, {4} revisiones -> fin {5}")
    @CsvSource({
        "1, URGENTE,    2026-12-01,  1,  1, 2026-12-01",
        "2, URGENTE,    2027-01-15,  6,  4, 2028-07-15",
        "3, URGENTE,    2027-12-01, 24, 12, 2049-12-01",
        "4, PREFERENTE, 2026-12-01,  6, 12, 2032-06-01",
        "5, PREFERENTE, 2027-01-15, 24,  1, 2027-01-15",
        "6, PREFERENTE, 2027-12-01,  1,  4, 2028-03-01",
        "7, ORDINARIO,  2026-12-01, 24,  4, 2032-12-01",
        "8, ORDINARIO,  2027-01-15,  1, 12, 2027-12-15",
        "9, ORDINARIO,  2027-12-01,  6,  1, 2027-12-01"
    })
    @DisplayName("PS1-PS9. Combinaciones válidas de la prescripción (pairwise)")
    void prescribirPairwise(int caso, String prioridad, String primera, int meses,
            int revisiones, String fin) {
        Seguimiento s = servicio.prescribir(MEDICO, AUTORIZACION, new Prescripcion(
                String.valueOf(caso), "TAC", "Control", prioridad, primera,
                String.valueOf(meses), String.valueOf(revisiones)));

        assertAll(
                () -> assertEquals(caso, s.idPaciente()),
                () -> assertEquals(Prioridad.valueOf(prioridad), s.prioridad()),
                () -> assertEquals(meses, s.mesesEntreRevisiones()),
                () -> assertEquals(revisiones, s.revisiones().size()),
                () -> assertEquals(LocalDate.parse(primera), s.revisiones().get(0).fechaPrevista()),
                () -> assertEquals(LocalDate.parse(fin), s.fechaFin()),
                () -> assertEquals(revisiones, generador.llamadas.size(),
                        "una solicitud por revisión"),
                () -> assertEquals(0, s.revisionesPendientes()));
    }

    // ---------- generarPendientes(medico, autorizacion, id) ----------

    /*
     * Tres parámetros con dos clases cada uno (incluye el estado del sistema):
     *   médico: el que prescribió (CV16) / otro (CNV31)
     *   revisiones pendientes: sí (CV17) / no (CNV32)
     *   servidor de solicitudes: disponible (CV18) / caído (CNV33)
     * Las 4 filas son la matriz ortogonal L4(2^3) y cubren todos los pares.
     * Cada clase no válida se prueba además por separado en S19 y S20.
     */
    @ParameterizedTest(name = "GP{0}. médico {1}, pendientes {2}, CDU2 {3} -> {4}")
    @CsvSource({
        "1, propio, si, disponible, GENERADA",
        "2, propio, no, caido,      OPERACION_NO_PERMITIDA",
        "3, otro,   si, caido,      OPERACION_NO_PERMITIDA",
        "4, otro,   no, disponible, OPERACION_NO_PERMITIDA"
    })
    @DisplayName("GP1-GP4. Combinaciones de generar solicitudes pendientes (pairwise)")
    void generarPendientesPairwise(int caso, String medico, String pendientes, String cdu2,
            String esperado) {
        if (pendientes.equals("si")) {
            generador.fallar(Codigo.SERVICIO_NO_DISPONIBLE);
        }
        servicio.prescribir(MEDICO, AUTORIZACION, new Prescripcion("5", "TAC de tórax",
                "Control de nódulo pulmonar", "ORDINARIO", "2027-01-15", "6", "4"));
        generador.recuperar();
        if (cdu2.equals("caido")) {
            generador.fallar(Codigo.SERVICIO_NO_DISPONIBLE);
        }
        String quien = medico.equals("propio") ? MEDICO : "otro.medico";
        Seguimiento antes = servicio.consultar(1);

        if (esperado.equals("GENERADA")) {
            Seguimiento s = servicio.generarPendientes(quien, AUTORIZACION, 1);
            assertEquals(0, s.revisionesPendientes(), "caso " + caso);
        } else {
            SeguimientosException e = assertThrows(SeguimientosException.class,
                    () -> servicio.generarPendientes(quien, AUTORIZACION, 1));
            assertAll(
                    () -> assertEquals(Codigo.valueOf(esperado), e.getCodigo()),
                    () -> assertEquals(antes, servicio.consultar(1), "no se modifica"));
        }
    }
}
