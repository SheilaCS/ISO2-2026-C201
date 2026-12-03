package com.sescam.radiodiagnostico.estadisticas;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.sun.net.httpserver.HttpServer;

@DisplayName("CDU19 · Fuentes HTTP de las estadísticas")
class FuentesEstadisticasHttpTest {

    private static final String AUTH = "Basic bWVkaWNvLmRlbW86ZGVtbw==";

    /** Respuestas del servidor de mentira: ruta (con query) → {código, cuerpo}. */
    private final Map<String, Object[]> respuestas = new HashMap<>();
    /** Cabecera Authorization recibida en cada ruta. */
    private final Map<String, String> autorizaciones = new HashMap<>();

    private HttpServer servidor;
    private FuentesEstadisticasHttp fuentes;

    @BeforeEach
    void preparar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", e -> {
            String ruta = e.getRequestURI().toString();
            autorizaciones.put(ruta, e.getRequestHeaders().getFirst("Authorization"));
            Object[] r = respuestas.getOrDefault(ruta, new Object[] {404, "No encontrado"});
            byte[] cuerpo = ((String) r[1]).getBytes(StandardCharsets.UTF_8);
            e.sendResponseHeaders((Integer) r[0], cuerpo.length == 0 ? -1 : cuerpo.length);
            if (cuerpo.length > 0) {
                e.getResponseBody().write(cuerpo);
            }
            e.close();
        });
        servidor.start();
        String base = "http://127.0.0.1:" + servidor.getAddress().getPort();
        fuentes = new FuentesEstadisticasHttp(base + "/solicitudes", base + "/citas",
                base + "/realizaciones");
    }

    @AfterEach
    void cerrar() {
        servidor.stop(0);
    }

    private void responder(String ruta, int codigo, String cuerpo) {
        respuestas.put(ruta, new Object[] {codigo, cuerpo});
    }

    @Test
    @DisplayName("Lee las solicitudes del médico y reenvía sus credenciales")
    void solicitudesDelMedico() {
        responder("/solicitudes/mias", 200, "Solicitud 1\nPaciente: 10\nMédico: medico.demo"
                + "\nTipo de prueba: RM lumbar\nIndicación clínica: Dolor\nJustificación: Control"
                + "\nPrioridad: URGENTE\nFecha: 2026-12-01T09:30:15"
                + "\n\nSolicitud 2\nPaciente: 20\nMédico: medico.demo"
                + "\nTipo de prueba: TAC\nIndicación clínica: Tos\nJustificación: Estudio"
                + "\nPrioridad: PREFERENTE\nFecha: 2026-12-02T10:00");

        List<SolicitudMedico> lista = fuentes.solicitudesDelMedico(AUTH);

        assertEquals(List.of(
                new SolicitudMedico(1, 10, "RM lumbar", "URGENTE", LocalDate.of(2026, 12, 1)),
                new SolicitudMedico(2, 20, "TAC", "PREFERENTE", LocalDate.of(2026, 12, 2))),
                lista);
        assertEquals(AUTH, autorizaciones.get("/solicitudes/mias"));
    }

    @Test
    @DisplayName("Un médico sin solicitudes obtiene una lista vacía")
    void sinSolicitudes() {
        responder("/solicitudes/mias", 200, "");

        assertTrue(fuentes.solicitudesDelMedico(AUTH).isEmpty());
    }

    @ParameterizedTest
    @DisplayName("Una solicitud mal formada se rechaza")
    @ValueSource(strings = {
        "Solicitud 1\nTipo de prueba: RM\nPrioridad: URGENTE\nFecha: 2026-12-01",
        "Solicitud 1\nPaciente: 10\nTipo de prueba: RM\nPrioridad: URGENTE\nFecha: 2026-13-45"
    })
    void solicitudMalFormada(String cuerpo) {
        responder("/solicitudes/mias", 200, cuerpo);

        assertThrows(IllegalStateException.class, () -> fuentes.solicitudesDelMedico(AUTH));
    }

    @Test
    @DisplayName("Lee las citas del paciente y descarta las que ya no existen")
    void citasDePaciente() {
        responder("/citas/paciente?paciente=10", 200,
                "Cita 5 | Fecha: 2026-12-03 | Hora: 10:00 | Estado: PROGRAMADA\n"
                + "Cita 6 | Fecha: 2026-12-04 | Hora: 11:00 | Estado: CANCELADA\n"
                + "Cita 7 | Fecha: 2026-12-05 | Hora: 12:00 | Estado: PROGRAMADA");
        responder("/citas/consultar?id=5", 200, "ID cita: 5\nID solicitud: 1\nID paciente: 10"
                + "\nFecha: 2026-12-03\nHora: 10:00\nEstado: PROGRAMADA");
        responder("/citas/consultar?id=6", 200, "ID cita: 6\nID solicitud: 2\nID paciente: 10"
                + "\nFecha: 2026-12-04\nHora: 11:00\nEstado: CANCELADA");
        responder("/citas/consultar?id=7", 200, "No existe una cita con ese ID.");

        assertEquals(List.of(
                new CitaMedico(5, 1, LocalDate.of(2026, 12, 3), "PROGRAMADA"),
                new CitaMedico(6, 2, LocalDate.of(2026, 12, 4), "CANCELADA")),
                fuentes.citasDePaciente(10));
    }

    @Test
    @DisplayName("Lee las realizaciones y reenvía las credenciales del médico")
    void realizaciones() {
        responder("/realizaciones", 200,
                "id=a&idCita=5&idSolicitud=1&fechaRealizacion=2026-12-04"
                + "&observaciones=Sin+novedad&incidencia=&estado=REALIZADA\n"
                + "id=b&idCita=8&idSolicitud=3&fechaRealizacion=2026-12-12"
                + "&observaciones=&incidencia=Movimiento&estado=REALIZADA_CON_INCIDENCIA");

        assertEquals(List.of(
                new RealizacionMedico(1, LocalDate.of(2026, 12, 4), "REALIZADA"),
                new RealizacionMedico(3, LocalDate.of(2026, 12, 12), "REALIZADA_CON_INCIDENCIA")),
                fuentes.realizaciones(AUTH));
        assertEquals(AUTH, autorizaciones.get("/realizaciones"));
    }

    @Test
    @DisplayName("Una realización mal formada se rechaza")
    void realizacionMalFormada() {
        responder("/realizaciones", 200, "id=a&idCita=5&fechaRealizacion=2026-12-04");

        assertThrows(IllegalStateException.class, () -> fuentes.realizaciones(AUTH));
    }

    @ParameterizedTest
    @DisplayName("Si el origen rechaza al usuario (401 o 403) se informa del rechazo")
    @ValueSource(ints = {401, 403})
    void origenRechaza(int codigo) {
        responder("/realizaciones", codigo, "No");

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> fuentes.realizaciones(AUTH));
        assertTrue(e.getMessage().contains("rechazado"));
    }

    @Test
    @DisplayName("Un error del origen se trata como servidor no disponible")
    void origenConError() {
        responder("/citas/paciente?paciente=10", 500, "Error");

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> fuentes.citasDePaciente(10));
        assertTrue(e.getMessage().contains("no disponible"));
    }

    @Test
    @DisplayName("Si el servidor de origen está apagado se informa de que no está disponible")
    void origenApagado() {
        servidor.stop(0);

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> fuentes.solicitudesDelMedico(AUTH));
        assertTrue(e.getMessage().contains("no disponible"));
    }
}
