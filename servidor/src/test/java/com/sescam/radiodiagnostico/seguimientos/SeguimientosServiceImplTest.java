package com.sescam.radiodiagnostico.seguimientos;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.sescam.radiodiagnostico.seguimientos.SeguimientosException.Codigo;
import com.sescam.radiodiagnostico.solicitudes.Prioridad;

/**
 * Pruebas del servicio de seguimientos con un generador de solicitudes falso
 * y la fecha fija del 1 de diciembre de 2026.
 */
@DisplayName("CDU16 · Servidor · SeguimientosServiceImpl")
class SeguimientosServiceImplTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);
    private static final String MEDICO = "medico.demo";
    private static final String AUTORIZACION = "Basic bWVkaWNvLmRlbW86ZGVtbw==";

    private RepositorioSeguimientosEnMemoria repositorio;
    private GeneradorFalso generador;
    private SeguimientosServiceImpl servicio;

    @BeforeEach
    void setUp() {
        repositorio = new RepositorioSeguimientosEnMemoria();
        generador = new GeneradorFalso();
        servicio = servicioEnFecha(HOY);
    }

    private SeguimientosServiceImpl servicioEnFecha(LocalDate fecha) {
        Clock reloj = Clock.fixed(fecha.atStartOfDay(ZoneId.of("Europe/Madrid")).toInstant(),
                ZoneId.of("Europe/Madrid"));
        return new SeguimientosServiceImpl(repositorio, generador, reloj);
    }

    /** Prescripción válida: TAC de tórax cada 6 meses, 4 revisiones. */
    private static Prescripcion datos() {
        return new Prescripcion("5", "TAC de tórax", "Control de nódulo pulmonar",
                "ORDINARIO", "2027-01-15", "6", "4");
    }

    private static Prescripcion conPaciente(String valor) {
        Prescripcion d = datos();
        return new Prescripcion(valor, d.tipoPrueba(), d.indicacionClinica(), d.prioridad(),
                d.fechaPrimeraRevision(), d.mesesEntreRevisiones(), d.numeroRevisiones());
    }

    private static Prescripcion conTipo(String valor) {
        Prescripcion d = datos();
        return new Prescripcion(d.idPaciente(), valor, d.indicacionClinica(), d.prioridad(),
                d.fechaPrimeraRevision(), d.mesesEntreRevisiones(), d.numeroRevisiones());
    }

    private static Prescripcion conIndicacion(String valor) {
        Prescripcion d = datos();
        return new Prescripcion(d.idPaciente(), d.tipoPrueba(), valor, d.prioridad(),
                d.fechaPrimeraRevision(), d.mesesEntreRevisiones(), d.numeroRevisiones());
    }

    private static Prescripcion conPrioridad(String valor) {
        Prescripcion d = datos();
        return new Prescripcion(d.idPaciente(), d.tipoPrueba(), d.indicacionClinica(), valor,
                d.fechaPrimeraRevision(), d.mesesEntreRevisiones(), d.numeroRevisiones());
    }

    private static Prescripcion conFecha(String valor) {
        Prescripcion d = datos();
        return new Prescripcion(d.idPaciente(), d.tipoPrueba(), d.indicacionClinica(),
                d.prioridad(), valor, d.mesesEntreRevisiones(), d.numeroRevisiones());
    }

    private static Prescripcion conPeriodicidad(String meses, String revisiones) {
        Prescripcion d = datos();
        return new Prescripcion(d.idPaciente(), d.tipoPrueba(), d.indicacionClinica(),
                d.prioridad(), d.fechaPrimeraRevision(), meses, revisiones);
    }

    /** Comprueba que se rechaza con ese código y que no se guarda ni se genera nada. */
    private void assertRechazo(Codigo codigo, Executable operacion) {
        int antes = generador.llamadas.size();
        SeguimientosException e = assertThrows(SeguimientosException.class, operacion);
        assertAll(
                () -> assertEquals(codigo, e.getCodigo()),
                () -> assertEquals(antes, generador.llamadas.size()));
    }

    private void assertDatoInvalido(Prescripcion datos) {
        assertRechazo(Codigo.DATOS_INVALIDOS,
                () -> servicio.prescribir(MEDICO, AUTORIZACION, datos));
        assertTrue(repositorio.buscarPorPaciente(5).isEmpty());
    }

    private static String repetir(char c, int veces) {
        return String.valueOf(c).repeat(veces);
    }

    @Test
    @DisplayName("S1. Prescribe el seguimiento y genera una solicitud por revisión")
    void prescribirSeguimiento() {
        Seguimiento s = servicio.prescribir(MEDICO, AUTORIZACION, datos());

        assertAll(
                () -> assertEquals(1, s.id()),
                () -> assertEquals(5, s.idPaciente()),
                () -> assertEquals(MEDICO, s.medico()),
                () -> assertEquals("TAC de tórax", s.tipoPrueba()),
                () -> assertEquals(Prioridad.ORDINARIO, s.prioridad()),
                () -> assertEquals(6, s.mesesEntreRevisiones()),
                () -> assertEquals(HOY, s.fechaPrescripcion()),
                () -> assertEquals(List.of(LocalDate.of(2027, 1, 15), LocalDate.of(2027, 7, 15),
                        LocalDate.of(2028, 1, 15), LocalDate.of(2028, 7, 15)),
                        s.revisiones().stream().map(Revision::fechaPrevista).toList()),
                () -> assertEquals(List.of(1, 2, 3, 4),
                        s.revisiones().stream().map(Revision::idSolicitud).toList()),
                () -> assertEquals(0, s.revisionesPendientes()),
                () -> assertEquals(s, servicio.consultar(1)));

        GeneradorFalso.Llamada segunda = generador.llamadas.get(1);
        assertAll(
                () -> assertEquals(4, generador.llamadas.size()),
                () -> assertEquals(AUTORIZACION, segunda.autorizacion()),
                () -> assertEquals(5, segunda.idPaciente()),
                () -> assertEquals("TAC de tórax", segunda.tipoPrueba()),
                () -> assertEquals("Control de nódulo pulmonar", segunda.indicacionClinica()),
                () -> assertEquals(Prioridad.ORDINARIO, segunda.prioridad()),
                () -> assertEquals("Seguimiento 1: revisión 2 de 4, prevista para 2027-07-15.",
                        segunda.justificacion()));
    }

    @Test
    @DisplayName("S2. Ignora los espacios exteriores y no distingue mayúsculas en la prioridad")
    void espaciosYMayusculas() {
        Seguimiento s = servicio.prescribir(" medico.demo ", AUTORIZACION, new Prescripcion(
                " 5 ", "  TAC de tórax  ", " Control ", " Urgente ", " 2027-01-15 ", " 6 ", " 2 "));

        assertAll(
                () -> assertEquals(5, s.idPaciente()),
                () -> assertEquals(MEDICO, s.medico()),
                () -> assertEquals("TAC de tórax", s.tipoPrueba()),
                () -> assertEquals("Control", s.indicacionClinica()),
                () -> assertEquals(Prioridad.URGENTE, s.prioridad()),
                () -> assertEquals(2, s.revisiones().size()));
    }

    @ParameterizedTest(name = "S3. ID de paciente no válido: \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "0", "-3", "abc", "1.5", "99999999999"})
    void pacienteNoValido(String idPaciente) {
        assertDatoInvalido(conPaciente(idPaciente));
    }

    @ParameterizedTest(name = "S4. Tipo de prueba vacío: \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void tipoVacio(String tipo) {
        assertDatoInvalido(conTipo(tipo));
    }

    @ParameterizedTest(name = "S5. Indicación clínica vacía: \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void indicacionVacia(String indicacion) {
        assertDatoInvalido(conIndicacion(indicacion));
    }

    @Test
    @DisplayName("S6. Longitud máxima: tipo de 100 caracteres e indicación de 500")
    void longitudMaxima() {
        assertDatoInvalido(conTipo(repetir('T', 101)));
        assertDatoInvalido(conIndicacion(repetir('I', 501)));

        Seguimiento s = servicio.prescribir(MEDICO, AUTORIZACION, new Prescripcion("5",
                repetir('T', 100), repetir('I', 500), "ORDINARIO", "2027-01-15", "6", "1"));
        assertAll(
                () -> assertEquals(100, s.tipoPrueba().length()),
                () -> assertEquals(500, s.indicacionClinica().length()));
    }

    @ParameterizedTest(name = "S7. Prioridad no válida: \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"ALTA", "urgentisimo", "1"})
    void prioridadNoValida(String prioridad) {
        assertDatoInvalido(conPrioridad(prioridad));
    }

    @ParameterizedTest(name = "S8. Meses entre revisiones fuera de 1..24: \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"0", "25", "-1", "seis", "6.5"})
    void mesesNoValidos(String meses) {
        assertDatoInvalido(conPeriodicidad(meses, "4"));
    }

    @ParameterizedTest(name = "S9. Número de revisiones fuera de 1..12: \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"0", "13", "-2", "cuatro"})
    void revisionesNoValidas(String revisiones) {
        assertDatoInvalido(conPeriodicidad("6", revisiones));
    }

    @Test
    @DisplayName("S10. Valores límite aceptados de meses (1 y 24) y revisiones (1 y 12)")
    void limitesPeriodicidad() {
        Seguimiento minimo = servicio.prescribir(MEDICO, AUTORIZACION,
                new Prescripcion("5", "Ecografía", "Control", "ORDINARIO", "2027-01-15", "1", "1"));
        Seguimiento maximo = servicio.prescribir(MEDICO, AUTORIZACION,
                new Prescripcion("6", "Ecografía", "Control", "ORDINARIO", "2027-01-15", "24", "12"));

        assertAll(
                () -> assertEquals(1, minimo.revisiones().size()),
                () -> assertEquals(12, maximo.revisiones().size()),
                () -> assertEquals(LocalDate.of(2049, 1, 15), maximo.fechaFin()));
    }

    @ParameterizedTest(name = "S11. Fecha de la primera revisión no válida: \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"15/01/2027", "2027-13-01", "2027-02-30", "mañana",
        "2026-11-30", "2027-12-02"})
    void fechaNoValida(String fecha) {
        assertDatoInvalido(conFecha(fecha));
    }

    @Test
    @DisplayName("S12. Valores límite de la primera revisión: hoy y dentro de 365 días")
    void limitesFecha() {
        Seguimiento hoy = servicio.prescribir(MEDICO, AUTORIZACION, conFecha("2026-12-01"));
        Seguimiento dentroDeUnAnio = servicio.prescribir(MEDICO, AUTORIZACION,
                new Prescripcion("9", "TAC", "Control", "ORDINARIO", "2027-12-01", "6", "1"));

        assertAll(
                () -> assertEquals(HOY, hoy.revisiones().get(0).fechaPrevista()),
                () -> assertEquals(LocalDate.of(2027, 12, 1), dentroDeUnAnio.fechaFin()));
    }

    @Test
    @DisplayName("S13. Las fechas se calculan desde la primera, también a final de mes")
    void finDeMes() {
        Seguimiento s = servicio.prescribir(MEDICO, AUTORIZACION,
                new Prescripcion("5", "TAC", "Control", "ORDINARIO", "2027-01-31", "1", "3"));

        assertEquals(List.of(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 28),
                LocalDate.of(2027, 3, 31)),
                s.revisiones().stream().map(Revision::fechaPrevista).toList());
    }

    @Test
    @DisplayName("S14. No se permiten dos seguimientos activos del mismo paciente y prueba")
    void seguimientoDuplicado() {
        servicio.prescribir(MEDICO, AUTORIZACION, datos());

        assertRechazo(Codigo.OPERACION_NO_PERMITIDA, () -> servicio.prescribir(MEDICO,
                AUTORIZACION, conTipo("  tac DE TÓRAX ")));
        assertEquals(1, repositorio.buscarPorPaciente(5).size());

        Seguimiento otroPaciente = servicio.prescribir(MEDICO, AUTORIZACION, conPaciente("6"));
        Seguimiento otraPrueba = servicio.prescribir(MEDICO, AUTORIZACION, conTipo("Ecografía"));
        assertAll(
                () -> assertEquals(2, otroPaciente.id()),
                () -> assertEquals(3, otraPrueba.id()));
    }

    @Test
    @DisplayName("S15. Un seguimiento terminado permite prescribir otro de la misma prueba")
    void seguimientoTerminado() {
        servicio.prescribir(MEDICO, AUTORIZACION,
                new Prescripcion("5", "TAC", "Control", "ORDINARIO", "2026-12-01", "6", "1"));

        SeguimientosServiceImpl manana = servicioEnFecha(HOY.plusDays(1));
        Seguimiento nuevo = manana.prescribir(MEDICO, AUTORIZACION,
                new Prescripcion("5", "TAC", "Control", "ORDINARIO", "2026-12-02", "6", "1"));

        assertAll(
                () -> assertEquals(2, nuevo.id()),
                () -> assertFalse(servicio.consultar(1).activo(HOY.plusDays(1))),
                () -> assertTrue(nuevo.activo(HOY.plusDays(1))));
    }

    @Test
    @DisplayName("S16. Si el CDU2 no responde, guarda el seguimiento con las revisiones pendientes")
    void solicitudesCaidasDesdeElPrincipio() {
        generador.fallar(Codigo.SERVICIO_NO_DISPONIBLE);

        Seguimiento s = servicio.prescribir(MEDICO, AUTORIZACION, datos());

        assertAll(
                () -> assertEquals(4, s.revisionesPendientes()),
                () -> assertTrue(s.revisiones().stream().allMatch(r -> r.idSolicitud() == null)),
                () -> assertEquals(1, generador.llamadas.size(),
                        "tras el primer fallo no se insiste con el resto"),
                () -> assertEquals(s, servicio.consultar(1)));
    }

    @Test
    @DisplayName("S17. Si el CDU2 falla a mitad, conserva las solicitudes ya creadas")
    void falloAMitad() {
        generador.fallarTras(2, Codigo.SERVICIO_NO_DISPONIBLE);

        Seguimiento s = servicio.prescribir(MEDICO, AUTORIZACION, datos());

        assertAll(
                () -> assertEquals(1, s.revisiones().get(0).idSolicitud()),
                () -> assertEquals(2, s.revisiones().get(1).idSolicitud()),
                () -> assertNull(s.revisiones().get(2).idSolicitud()),
                () -> assertNull(s.revisiones().get(3).idSolicitud()),
                () -> assertEquals(2, servicio.consultar(1).revisionesPendientes()));
    }

    @Test
    @DisplayName("S18. Generar pendientes completa las revisiones cuando el CDU2 vuelve")
    void generarPendientes() {
        generador.fallarTras(1, Codigo.SERVICIO_NO_DISPONIBLE);
        servicio.prescribir(MEDICO, AUTORIZACION, datos());
        generador.recuperar();

        Seguimiento s = servicio.generarPendientes(MEDICO, AUTORIZACION, 1);

        assertAll(
                () -> assertEquals(0, s.revisionesPendientes()),
                () -> assertEquals(List.of(1, 2, 3, 4),
                        s.revisiones().stream().map(Revision::idSolicitud).toList()),
                () -> assertEquals("Seguimiento 1: revisión 4 de 4, prevista para 2028-07-15.",
                        generador.llamadas.get(generador.llamadas.size() - 1).justificacion()),
                () -> assertEquals(s, servicio.consultar(1)));
    }

    @Test
    @DisplayName("S19. Generar pendientes: otro médico, inexistente o sin pendientes")
    void generarPendientesRechazado() {
        generador.fallar(Codigo.SERVICIO_NO_DISPONIBLE);
        servicio.prescribir(MEDICO, AUTORIZACION, datos());
        generador.recuperar();

        assertRechazo(Codigo.OPERACION_NO_PERMITIDA,
                () -> servicio.generarPendientes("otro.medico", AUTORIZACION, 1));
        assertRechazo(Codigo.NO_ENCONTRADO,
                () -> servicio.generarPendientes(MEDICO, AUTORIZACION, 99));
        assertRechazo(Codigo.DATOS_INVALIDOS,
                () -> servicio.generarPendientes(" ", AUTORIZACION, 1));

        servicio.generarPendientes(MEDICO, AUTORIZACION, 1);
        assertRechazo(Codigo.OPERACION_NO_PERMITIDA,
                () -> servicio.generarPendientes(MEDICO, AUTORIZACION, 1));
    }

    @Test
    @DisplayName("S20. Generar pendientes con el CDU2 caído o rechazando: devuelve su error")
    void generarPendientesSinExito() {
        generador.fallar(Codigo.SERVICIO_NO_DISPONIBLE);
        Seguimiento antes = servicio.prescribir(MEDICO, AUTORIZACION, datos());

        SeguimientosException caido = assertThrows(SeguimientosException.class,
                () -> servicio.generarPendientes(MEDICO, AUTORIZACION, 1));
        generador.fallar(Codigo.OPERACION_NO_PERMITIDA);
        SeguimientosException rechazado = assertThrows(SeguimientosException.class,
                () -> servicio.generarPendientes(MEDICO, AUTORIZACION, 1));

        assertAll(
                () -> assertEquals(Codigo.SERVICIO_NO_DISPONIBLE, caido.getCodigo()),
                () -> assertEquals(Codigo.OPERACION_NO_PERMITIDA, rechazado.getCodigo()),
                () -> assertEquals(antes, servicio.consultar(1)));
    }

    @Test
    @DisplayName("S21. Consultar: existente, ID no válido e inexistente")
    void consultar() {
        Seguimiento s = servicio.prescribir(MEDICO, AUTORIZACION, datos());

        assertEquals(s, servicio.consultar(1));
        assertRechazo(Codigo.DATOS_INVALIDOS, () -> servicio.consultar(0));
        assertRechazo(Codigo.DATOS_INVALIDOS, () -> servicio.consultar(-1));
        assertRechazo(Codigo.NO_ENCONTRADO, () -> servicio.consultar(99));
    }

    @Test
    @DisplayName("S22. Listar por paciente: ordenados, vacío e ID no válido")
    void listarPorPaciente() {
        servicio.prescribir(MEDICO, AUTORIZACION, datos());
        servicio.prescribir(MEDICO, AUTORIZACION, conPaciente("7"));
        servicio.prescribir(MEDICO, AUTORIZACION, conTipo("Ecografía"));

        assertAll(
                () -> assertEquals(List.of(1, 3), servicio.listarPorPaciente(5).stream()
                        .map(Seguimiento::id).toList()),
                () -> assertEquals(1, servicio.listarPorPaciente(7).size()),
                () -> assertTrue(servicio.listarPorPaciente(8).isEmpty()));
        assertRechazo(Codigo.DATOS_INVALIDOS, () -> servicio.listarPorPaciente(0));
    }

    @Test
    @DisplayName("S23. Sin médico autenticado o sin datos se rechaza la prescripción")
    void sinMedicoNiDatos() {
        assertRechazo(Codigo.DATOS_INVALIDOS,
                () -> servicio.prescribir(null, AUTORIZACION, datos()));
        assertRechazo(Codigo.DATOS_INVALIDOS,
                () -> servicio.prescribir("  ", AUTORIZACION, datos()));
        assertRechazo(Codigo.DATOS_INVALIDOS,
                () -> servicio.prescribir(MEDICO, AUTORIZACION, null));
    }

    @Test
    @DisplayName("S24. Las revisiones devueltas no se pueden modificar desde fuera")
    void revisionesInmutables() {
        Seguimiento s = servicio.prescribir(MEDICO, AUTORIZACION, datos());
        Revision nueva = new Revision(1, HOY, 77);

        assertThrows(UnsupportedOperationException.class, () -> s.revisiones().add(nueva));
        Seguimiento copia = s.conRevision(nueva);
        assertAll(
                () -> assertEquals(1, s.revisiones().get(0).idSolicitud()),
                () -> assertEquals(77, copia.revisiones().get(0).idSolicitud()),
                () -> assertEquals(s, servicio.consultar(1)));
    }
}
