package com.sescam.radiodiagnostico.notificaciones;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.sescam.radiodiagnostico.autenticacion.AutenticacionServiceImpl;
import com.sescam.radiodiagnostico.autenticacion.Sesion;
import com.sun.net.httpserver.HttpServer;

@DisplayName("CDU13 · Servidor HTTP de notificaciones")
class NotificacionesHttpServerTest {

    private HttpServer servidor;
    private String base;
    private INotificacionesService servicio;
    private UUID id;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void preparar() throws Exception {
        servicio = new NotificacionesServiceImpl();

        id = servicio.publicar(
                "evento",
                "paciente.demo",
                "CITA",
                "Asunto",
                "Ana & Luis",
                LocalDateTime.now().minusMinutes(1)).id();

        arrancar(NotificacionesHttpServer.crearServidor(
                0, servicio, new AutenticacionServiceImpl()));
    }

    @AfterEach
    void cerrar() {
        servidor.stop(0);
    }

    @Test
    @DisplayName("Consulta avisos propios y marca como leído con credenciales reales")
    void flujoCorrecto() throws Exception {
        var lista = enviar(
                "GET", "", basic("paciente.demo:demo"));

        var marca = enviar(
                "POST",
                "/" + id + "/leida",
                basic("paciente.demo:demo"));

        assertAll(
                () -> assertEquals(200, lista.statusCode()),
                () -> assertTrue(
                        lista.body().contains("Ana+%26+Luis")),
                () -> assertEquals(200, marca.statusCode()),
                () -> assertTrue(
                        servicio.consultar(
                                "paciente.demo").get(0).leida()),
                () -> assertEquals(
                        "no-store",
                        lista.headers()
                                .firstValue("Cache-Control")
                                .orElseThrow()));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "Bearer abc", "Basic %%%", "Basic YWJj"
    })
    @DisplayName("Una cabecera ausente o mal formada devuelve 401")
    void cabecerasInvalidas(String cabecera) throws Exception {
        var respuesta = enviar("GET", "", cabecera);

        assertAll(
                () -> assertEquals(401, respuesta.statusCode()),
                () -> assertTrue(
                        respuesta.headers()
                                .firstValue("WWW-Authenticate")
                                .isPresent()));
    }

    @Test
    @DisplayName("Una contraseña incorrecta devuelve 401")
    void claveIncorrecta() throws Exception {
        assertEquals(
                401,
                enviar(
                        "GET", "",
                        basic("paciente.demo:mala")).statusCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "admin.demo", "administrativo.demo"
    })
    @DisplayName("Los roles no destinatarios reciben 403 sin modificar datos")
    void rolSinPermiso(String usuario) throws Exception {
        assertEquals(
                403,
                enviar(
                        "POST",
                        "/" + id + "/leida",
                        basic(usuario + ":demo")).statusCode());

        assertFalse(
                servicio.consultar("paciente.demo").get(0).leida());
    }

    @Test
    @DisplayName("El médico no ve ni marca el aviso de otro destinatario")
    void aislamiento() throws Exception {
        String auth = basic("medico.demo:demo");

        assertAll(
                () -> assertEquals(
                        "", enviar("GET", "", auth).body()),
                () -> assertEquals(
                        404,
                        enviar(
                                "POST", "/" + id + "/leida",
                                auth).statusCode()),
                () -> assertEquals(
                        404,
                        enviar(
                                "POST",
                                "/" + UUID.randomUUID() + "/leida",
                                auth).statusCode()));

        assertFalse(
                servicio.consultar("paciente.demo").get(0).leida());
    }

    @Test
    @DisplayName("Rechaza filtros ajenos, UUID inválidos, rutas y métodos incorrectos")
    void erroresDePeticion() throws Exception {
        String auth = basic("paciente.demo:demo");
        var metodo = enviar("DELETE", "", auth);

        assertAll(
                () -> assertEquals(
                        400,
                        enviar(
                                "GET", "?usuario=otro",
                                auth).statusCode()),
                () -> assertEquals(
                        400,
                        enviar(
                                "POST", "/no-es-uuid/leida",
                                auth).statusCode()),
                () -> assertEquals(
                        404,
                        enviar("GET", "/otra", auth).statusCode()),
                () -> assertEquals(405, metodo.statusCode()),
                () -> assertEquals(
                        "GET",
                        metodo.headers()
                                .firstValue("Allow").orElseThrow()),
                () -> assertEquals(
                        405,
                        enviar(
                                "GET", "/" + id + "/leida",
                                auth).statusCode()));
    }

    @Test
    @DisplayName("Un fallo del origen devuelve 503 y conserva los avisos anteriores")
    void origenCaido() throws Exception {
        servidor.stop(0);

        var integracion = new IntegracionNotificaciones() {
            @Override
            public List<Aviso> consultar(Sesion sesion)
                    throws IOException {
                throw new IOException("Origen caído");
            }
        };

        arrancar(NotificacionesHttpServer.crearServidor(
                0,
                servicio,
                new AutenticacionServiceImpl(),
                integracion));

        assertEquals(
                503,
                enviar(
                        "GET", "",
                        basic("paciente.demo:demo")).statusCode());

        assertEquals(
                id, servicio.consultar("paciente.demo").get(0).id());
    }

    @Test
    @DisplayName("Los fallos internos no exponen sus detalles al usuario")
    void errorInterno() throws Exception {
        servidor.stop(0);

        arrancar(NotificacionesHttpServer.crearServidor(
                0,
                servicio,
                (usuario, clave) -> {
                    throw new IllegalStateException("Detalle privado");
                }));

        var respuesta = enviar(
                "GET", "", basic("paciente.demo:demo"));

        assertAll(
                () -> assertEquals(500, respuesta.statusCode()),
                () -> assertFalse(
                        respuesta.body().contains("Detalle")));
    }

    private void arrancar(HttpServer nuevo) {
        servidor = nuevo;
        servidor.start();

        base = "http://127.0.0.1:"
                + servidor.getAddress().getPort()
                + "/notificaciones";
    }

    private HttpResponse<String> enviar(
            String metodo, String ruta, String auth)
            throws Exception {

        var peticion = HttpRequest.newBuilder(
                        URI.create(base + ruta))
                .timeout(Duration.ofSeconds(5));

        if (!auth.isEmpty()) {
            peticion.header("Authorization", auth);
        }

        return http.send(
                peticion.method(
                        metodo,
                        HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString(
                        StandardCharsets.UTF_8));
    }

    private static String basic(String texto) {
        return "Basic " + Base64.getEncoder().encodeToString(
                texto.getBytes(StandardCharsets.UTF_8));
    }
}