package com.sescam.radiodiagnostico.notificaciones;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("CDU13 · Servicio de notificaciones")
class NotificacionesServiceTest {

    private static final String USUARIO = "paciente.demo";

    private static final Clock RELOJ = Clock.fixed(
            Instant.parse("2026-11-30T12:00:00Z"),
            ZoneOffset.UTC);

    private static final LocalDateTime AHORA =
            LocalDateTime.now(RELOJ);

    private INotificacionesService servicio;

    @BeforeEach
    void preparar() {
        servicio = new NotificacionesServiceImpl(RELOJ);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "CITA", "RECORDATORIO", "PREPARACION", "INFORME"
    })
    @DisplayName("Publica los tipos admitidos sin duplicar eventos")
    void publicaSinDuplicar(String tipo) {
        var aviso = servicio.publicar(
                "evento", USUARIO, tipo,
                "Asunto", "Mensaje", AHORA);

        var repetido = servicio.publicar(
                "evento", USUARIO, tipo,
                "Otro", "Otro", AHORA);

        assertAll(
                () -> assertNotNull(aviso.id()),
                () -> assertEquals(aviso, repetido),
                () -> assertEquals(tipo, aviso.tipo()),
                () -> assertEquals(
                        List.of(aviso), servicio.consultar(USUARIO)),
                () -> assertFalse(aviso.leida()));
    }

    @Test
    @DisplayName("Separa destinatarios y rechaza marcar avisos ajenos o inexistentes")
    void separaDestinatarios() {
        var propio = publicar("uno", USUARIO, AHORA);
        var ajeno = publicar("uno", "medico.demo", AHORA);

        assertAll(
                () -> assertEquals(
                        List.of(propio), servicio.consultar(USUARIO)),
                () -> assertEquals(
                        List.of(ajeno), servicio.consultar("medico.demo")),
                () -> assertTrue(
                        servicio.marcarLeida(
                                ajeno.id(), USUARIO).isEmpty()),
                () -> assertTrue(
                        servicio.marcarLeida(
                                UUID.randomUUID(), USUARIO).isEmpty()),
                () -> assertFalse(
                        servicio.consultar("medico.demo").get(0).leida()));
    }

    @Test
    @DisplayName("Respeta el instante de disponibilidad y ordena del reciente al antiguo")
    void fechasYOrden() {
        var antiguo = publicar(
                "antiguo", USUARIO, AHORA.minusDays(1));
        var actual = publicar("actual", USUARIO, AHORA);
        var futuro = publicar(
                "futuro", USUARIO, AHORA.plusSeconds(1));

        assertAll(
                () -> assertEquals(
                        List.of(actual, antiguo),
                        servicio.consultar(USUARIO)),
                () -> assertTrue(
                        servicio.marcarLeida(
                                futuro.id(), USUARIO).isEmpty()));
    }

    @Test
    @DisplayName("Marcar como leído es repetible y no modifica el record original")
    void marcaLeida() {
        var original = publicar("uno", USUARIO, AHORA);

        var leida = servicio.marcarLeida(
                original.id(), USUARIO).orElseThrow();

        assertAll(
                () -> assertTrue(leida.leida()),
                () -> assertFalse(original.leida()),
                () -> assertEquals(original.id(), leida.id()),
                () -> assertEquals(
                        leida,
                        servicio.marcarLeida(
                                original.id(), USUARIO).orElseThrow()));
    }

    @Test
    @DisplayName("Sincronizar conserva lecturas y retira recordatorios obsoletos")
    void sincronizaCambios() {
        var cita = aviso("cita:1", "CITA", "Original");
        var recuerdo = aviso(
                "recordatorio:1", "RECORDATORIO", "Recordatorio");

        var ajeno = publicar("otro", "medico.demo", AHORA);

        servicio.sincronizar(USUARIO, List.of(cita, recuerdo));

        var primera = servicio.consultar(USUARIO).stream()
                .filter(n -> n.tipo().equals("CITA"))
                .findFirst()
                .orElseThrow();

        servicio.marcarLeida(primera.id(), USUARIO);
        servicio.sincronizar(USUARIO, List.of(cita));

        assertAll(
                () -> assertEquals(
                        1, servicio.consultar(USUARIO).size()),
                () -> assertTrue(
                        servicio.consultar(USUARIO).get(0).leida()),
                () -> assertEquals(
                        primera.id(),
                        servicio.consultar(USUARIO).get(0).id()),
                () -> assertEquals(
                        List.of(ajeno),
                        servicio.consultar("medico.demo")));

        servicio.sincronizar(
                USUARIO,
                List.of(aviso("cita:1", "CITA", "Modificada")));

        assertFalse(servicio.consultar(USUARIO).get(0).leida());

        servicio.sincronizar(USUARIO, List.of());

        assertTrue(servicio.consultar(USUARIO).isEmpty());
    }

    @Test
    @DisplayName("Una sincronización incorrecta no deja cambios parciales")
    void sincronizacionAtomica() {
        var valido = aviso("uno", "CITA", "Mensaje");

        servicio.sincronizar(USUARIO, List.of(valido));
        var antes = servicio.consultar(USUARIO);

        assertAll(
                () -> assertThrows(
                        IllegalArgumentException.class,
                        () -> servicio.sincronizar(
                                USUARIO, List.of(valido, valido))),
                () -> assertThrows(
                        IllegalArgumentException.class,
                        () -> servicio.sincronizar(
                                USUARIO,
                                List.of(aviso(
                                        "dos", "INVENTADO", "Mensaje")))));

        assertEquals(antes, servicio.consultar(USUARIO));
    }

    @Test
    @DisplayName("Valida campos obligatorios y tipos sin guardar avisos inválidos")
    void datosInvalidos() {
        assertAll(
                () -> assertThrows(
                        IllegalArgumentException.class,
                        () -> publicar("", USUARIO, AHORA)),
                () -> assertThrows(
                        IllegalArgumentException.class,
                        () -> publicar("uno", " ", AHORA)),
                () -> assertThrows(
                        IllegalArgumentException.class,
                        () -> servicio.publicar(
                                "uno", USUARIO, "OTRO",
                                "A", "M", AHORA)),
                () -> assertThrows(
                        IllegalArgumentException.class,
                        () -> servicio.publicar(
                                "uno", USUARIO, "CITA",
                                " ", "M", AHORA)),
                () -> assertThrows(
                        IllegalArgumentException.class,
                        () -> servicio.publicar(
                                "uno", USUARIO, "CITA",
                                "A", null, AHORA)),
                () -> assertThrows(
                        NullPointerException.class,
                        () -> publicar("uno", USUARIO, null)),
                () -> assertThrows(
                        IllegalArgumentException.class,
                        () -> servicio.consultar(null)),
                () -> assertThrows(
                        NullPointerException.class,
                        () -> servicio.marcarLeida(null, USUARIO)));

        assertTrue(servicio.consultar(USUARIO).isEmpty());
    }

    private Notificacion publicar(
            String evento, String usuario, LocalDateTime fecha) {

        return servicio.publicar(
                evento, usuario, "CITA",
                "Asunto", "Mensaje", fecha);
    }

    private IntegracionNotificaciones.Aviso aviso(
            String evento, String tipo, String mensaje) {

        return new IntegracionNotificaciones.Aviso(
                evento, tipo, "Asunto", mensaje, AHORA);
    }
}