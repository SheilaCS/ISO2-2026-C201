package com.sescam.radiodiagnostico.notificaciones;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Combinaciones válidas de publicar un aviso (CDU13), elegidas por pares.
 * Factores: tipo (4 valores), disponibilidad (pasada, límite y futura) y
 * textos con o sin espacios exteriores. Los 12 casos cubren todos los pares
 * frente a las 24 combinaciones completas. Las clases no válidas se prueban
 * por separado en NotificacionesServiceTest.
 */
@DisplayName("CDU13 · Servicio de notificaciones (pairwise)")
class NotificacionesServicePairwiseTest {

    private static final String USUARIO = "paciente.demo";

    private static final Clock RELOJ = Clock.fixed(
            Instant.parse("2026-11-30T12:00:00Z"),
            ZoneOffset.UTC);

    private static final LocalDateTime AHORA =
            LocalDateTime.now(RELOJ);

    @ParameterizedTest(name = "{0}: {1}, disponibilidad {2}, espacios {3}")
    @CsvSource(value = {
            "N1  | CITA         | PASADA | NO | true",
            "N2  | CITA         | LIMITE | SI | true",
            "N3  | CITA         | FUTURA | NO | false",
            "N4  | RECORDATORIO | PASADA | SI | true",
            "N5  | RECORDATORIO | LIMITE | NO | true",
            "N6  | RECORDATORIO | FUTURA | SI | false",
            "N7  | PREPARACION  | PASADA | NO | true",
            "N8  | PREPARACION  | LIMITE | SI | true",
            "N9  | PREPARACION  | FUTURA | NO | false",
            "N10 | INFORME      | PASADA | SI | true",
            "N11 | INFORME      | LIMITE | NO | true",
            "N12 | INFORME      | FUTURA | SI | false"
    }, delimiter = '|')
    @DisplayName("Publica avisos con combinaciones válidas de tipo, disponibilidad y textos")
    void publicaCombinacionesValidas(
            String caso,
            String tipo,
            String disponibilidad,
            String espacios,
            boolean visible) {

        // Preparar
        INotificacionesService servicio =
                new NotificacionesServiceImpl(RELOJ);

        LocalDateTime fecha = switch (disponibilidad) {
            case "PASADA" -> AHORA.minusDays(1);
            case "LIMITE" -> AHORA;
            default -> AHORA.plusSeconds(1);
        };

        String relleno = "SI".equals(espacios) ? "  " : "";

        // Ejecutar
        Notificacion aviso = servicio.publicar(
                relleno + "evento-" + caso + relleno,
                relleno + USUARIO + relleno,
                tipo,
                relleno + "Asunto " + caso + relleno,
                relleno + "Mensaje " + caso + relleno,
                fecha);

        // Comprobar
        assertAll(
                () -> assertNotNull(aviso.id()),
                () -> assertEquals(USUARIO, aviso.destinatario()),
                () -> assertEquals(tipo, aviso.tipo()),
                () -> assertEquals("Asunto " + caso, aviso.asunto()),
                () -> assertEquals("Mensaje " + caso, aviso.mensaje()),
                () -> assertEquals(fecha, aviso.fecha()),
                () -> assertFalse(aviso.leida()),
                () -> assertEquals(
                        visible ? List.of(aviso) : List.of(),
                        servicio.consultar(USUARIO)),
                () -> assertEquals(
                        visible,
                        servicio.marcarLeida(
                                aviso.id(), USUARIO).isPresent()));
    }
}