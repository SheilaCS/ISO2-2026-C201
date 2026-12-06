package com.sescam.radiodiagnostico.notificaciones;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sescam.radiodiagnostico.autenticacion.Rol;
import com.sescam.radiodiagnostico.autenticacion.Sesion;
import com.sun.net.httpserver.HttpServer;

@DisplayName("CDU13 · Integración HTTP de notificaciones")
class IntegracionNotificacionesTest {

    private static final Clock RELOJ = Clock.fixed(
            Instant.parse("2026-11-30T12:00:00Z"),
            ZoneOffset.UTC);

    private static final Sesion PACIENTE =
            new Sesion("paciente.demo", Rol.PACIENTE);

    private static final Sesion MEDICO =
            new Sesion("medico.demo", Rol.MEDICO);

    private static final String[] MODULOS = {
            "citas", "solicitudes", "informes", "parametros"
    };

    private final Map<String, String> propiedades = new HashMap<>();

    private final Map<String, String> autorizaciones =
            new java.util.concurrent.ConcurrentHashMap<>();

    private HttpServer origen;
    private IntegracionNotificaciones integracion;

    private volatile String listado;
    private volatile String cita;
    private volatile String solicitud;
    private volatile String informes;
    private volatile int codigoParametros;
    private volatile int codigoInformes;

    @BeforeEach
    void preparar() throws Exception {
        listado = "Cita 1 | Fecha: 2026-12-01"
                + " | Hora: 10:00 | Estado: PROGRAMADA";

        cita = "ID cita: 1"
                + "\nID solicitud: 2"
                + "\nID paciente: 1"
                + "\nFecha: 2026-12-01"
                + "\nHora: 10:00"
                + "\nEstado: PROGRAMADA";

        solicitud = "Solicitud 2"
                + "\nPaciente: 1"
                + "\nMédico: medico.demo"
                + "\nTipo de prueba: TAC";

        informes = "Informe 3"
                + "\nPaciente: 1"
                + "\nPrueba: 1 (TAC)"
                + "\nMédico: medico.demo"
                + "\nFecha: 2026-11-30T10:00"
                + "\nInforme: Texto"
                + "\nImágenes: ninguna";

        codigoParametros = 200;
        codigoInformes = 200;

        origen = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        origen.createContext("/", peticion -> {
            String ruta = peticion.getRequestURI().getPath();

            autorizaciones.put(
                    ruta,
                    Objects.toString(
                            peticion.getRequestHeaders()
                                    .getFirst("Authorization"),
                            ""));

            int codigo = 200;
            String cuerpo;

            switch (ruta) {
                case "/citas/paciente" ->
                        cuerpo = listado;

                case "/citas/consultar" ->
                        cuerpo = cita;

                case "/solicitudes/consultar" ->
                        cuerpo = solicitud;

                case "/informes/paciente" -> {
                    cuerpo = informes;
                    codigo = codigoInformes;
                }

                case "/parametros/consultar" -> {
                    cuerpo = "Instrucciones configuradas por el centro";
                    codigo = codigoParametros;
                }

                default -> {
                    cuerpo = "Ruta incorrecta";
                    codigo = 404;
                }
            }

            byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);

            try {
                peticion.sendResponseHeaders(
                        codigo, bytes.length == 0 ? -1 : bytes.length);

                if (bytes.length > 0) {
                    peticion.getResponseBody().write(bytes);
                }
            } finally {
                peticion.close();
            }
        });

        origen.start();

        for (String modulo : MODULOS) {
            String clave = modulo + ".puerto";

            propiedades.put(clave, System.getProperty(clave));

            System.setProperty(
                    clave,
                    Integer.toString(origen.getAddress().getPort()));
        }

        integracion = new IntegracionNotificaciones(
                "paciente.demo=1",
                "medico.demo",
                "demo",
                RELOJ,
                24);
    }

    @AfterEach
    void cerrar() {
        origen.stop(0);

        propiedades.forEach((clave, valor) -> {
            if (valor == null) {
                System.clearProperty(clave);
            } else {
                System.setProperty(clave, valor);
            }
        });
    }

    @Test
    @DisplayName("Genera cita, recordatorio, preparación e informe desde los contratos HTTP")
    void generaAvisos() throws Exception {
        var avisos = integracion.consultar(PACIENTE);

        var tipos = avisos.stream()
                .map(IntegracionNotificaciones.Aviso::tipo)
                .collect(java.util.stream.Collectors.toSet());

        var recordatorio = avisos.stream()
                .filter(a -> a.tipo().equals("RECORDATORIO"))
                .findFirst()
                .orElseThrow();

        assertAll(
                () -> assertEquals(
                        Set.of(
                                "CITA", "RECORDATORIO",
                                "PREPARACION", "INFORME"),
                        tipos),
                () -> assertEquals(
                        LocalDateTime.parse("2026-11-30T10:00"),
                        recordatorio.fecha()),
                () -> assertTrue(
                        autorizaciones.values().stream().allMatch(
                                auth -> auth.equals(
                                        "Basic bWVkaWNvLmRlbW86ZGVtbw=="))));

        var servicio = new NotificacionesServiceImpl(RELOJ);

        servicio.sincronizar(PACIENTE.identificador(), avisos);

        assertEquals(
                4,
                servicio.consultar(PACIENTE.identificador()).size());
    }

    @Test
    @DisplayName("El médico recibe solo avisos de sus solicitudes e informes")
    void filtraMedico() throws Exception {
        assertFalse(
                integracion.consultar(MEDICO).stream()
                        .anyMatch(a -> a.tipo().equals("PREPARACION")));

        solicitud = solicitud.replace("medico.demo", "otro.medico");
        informes = informes.replace("medico.demo", "otro.medico");

        assertTrue(integracion.consultar(MEDICO).isEmpty());
    }

    @Test
    @DisplayName("Reprogramar o cancelar retira los recordatorios de la fecha anterior")
    void cambiosYCancelaciones() throws Exception {
        var servicio = new NotificacionesServiceImpl(RELOJ);

        servicio.sincronizar(
                "paciente.demo", integracion.consultar(PACIENTE));

        var anterior = servicio.consultar("paciente.demo").stream()
                .filter(n -> n.tipo().equals("RECORDATORIO"))
                .findFirst()
                .orElseThrow();

        cita = cita.replace("2026-12-01", "2026-12-03");

        servicio.sincronizar(
                "paciente.demo", integracion.consultar(PACIENTE));

        assertTrue(
                servicio.marcarLeida(
                        anterior.id(), "paciente.demo").isEmpty());

        assertFalse(
                servicio.consultar("paciente.demo").stream()
                        .anyMatch(n -> n.tipo().equals("RECORDATORIO")));

        cita = cita.replace("PROGRAMADA", "CANCELADA");

        var cancelada = integracion.consultar(PACIENTE);

        assertAll(
                () -> assertTrue(
                        cancelada.stream().anyMatch(
                                a -> a.asunto().equals("Cita cancelada"))),
                () -> assertFalse(
                        cancelada.stream().anyMatch(
                                a -> a.tipo().equals("RECORDATORIO")
                                        || a.tipo().equals("PREPARACION"))));
    }

    @Test
    @DisplayName("No inventa preparación ni informes cuando no existen")
    void datosOpcionalesAusentes() throws Exception {
        codigoParametros = 404;
        informes = "El paciente no tiene informes.";

        assertEquals(2, integracion.consultar(PACIENTE).size());

        listado = "";

        assertTrue(integracion.consultar(PACIENTE).isEmpty());
    }

    @Test
    @DisplayName("Rechaza respuestas de otro paciente y formatos inesperados")
    void rechazaDatosIncoherentes() {
        cita = cita.replace("ID paciente: 1", "ID paciente: 9");

        assertThrows(
                IOException.class,
                () -> integracion.consultar(PACIENTE));

        listado = "Respuesta desconocida";

        assertThrows(
                IOException.class,
                () -> integracion.consultar(PACIENTE));
    }

    @Test
    @DisplayName("Un fallo HTTP de un origen no devuelve una lista parcial")
    void origenRechaza() {
        codigoInformes = 503;

        assertThrows(
                IOException.class,
                () -> integracion.consultar(PACIENTE));
    }

    @Test
    @DisplayName("Rechaza usuarios sin vínculo, roles ajenos y configuración incorrecta")
    void validaIdentidadYConfiguracion() {
        assertAll(
                () -> assertThrows(
                        IllegalStateException.class,
                        () -> integracion.consultar(
                                new Sesion(
                                        "otro.paciente",
                                        Rol.PACIENTE))),
                () -> assertThrows(
                        IllegalArgumentException.class,
                        () -> integracion.consultar(
                                new Sesion(
                                        "admin.demo",
                                        Rol.ADMINISTRADOR))),
                () -> assertThrows(
                        IllegalArgumentException.class,
                        () -> new IntegracionNotificaciones(
                                "paciente.demo=1",
                                "u", "c", RELOJ, 0)),
                () -> assertThrows(
                        IllegalArgumentException.class,
                        () -> new IntegracionNotificaciones(
                                "entradaIncorrecta",
                                "u", "c", RELOJ, 24)),
                () -> assertThrows(
                        IllegalArgumentException.class,
                        () -> new IntegracionNotificaciones(
                                "p=1,p=2",
                                "u", "c", RELOJ, 24)));
    }
}