package com.sescam.radiodiagnostico.autenticacion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

/**
 * Pruebas del servidor HTTP del inicio de sesión (CDU1, RF01).
 */
@DisplayName("CDU1 · Servidor · AutenticacionHttpHandler")
class AutenticacionHttpHandlerTest {

    private HttpServer servidor;
    private String url;
    private final HttpClient cliente = HttpClient.newHttpClient();

    @BeforeEach
    void setUp() throws Exception {
        servidor = AutenticacionHttpHandler.crearServidor(0);
        servidor.start();
        url = "http://127.0.0.1:" + servidor.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        servidor.stop(0);
    }

    private HttpResponse<String> enviar(String metodo, String ruta, String credenciales)
            throws Exception {
        HttpRequest.Builder peticion = HttpRequest.newBuilder()
                .uri(URI.create(url + ruta))
                .method(metodo, HttpRequest.BodyPublishers.noBody());
        if (credenciales != null) {
            peticion.header("Authorization", "Basic " + Base64.getEncoder()
                    .encodeToString(credenciales.getBytes(StandardCharsets.UTF_8)));
        }
        return cliente.send(peticion.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    @DisplayName("H1. Credenciales correctas: 200 con identificador y rol")
    void credencialesCorrectas() throws Exception {
        HttpResponse<String> r = enviar("POST", "/autenticacion/login", "medico.demo:demo");

        assertAll(
                () -> assertEquals(200, r.statusCode()),
                () -> assertTrue(r.body().contains("identificador=medico.demo")),
                () -> assertTrue(r.body().contains("rol=MEDICO")));
    }

    @Test
    @DisplayName("H2. Contraseña incorrecta: 401 y cabecera WWW-Authenticate")
    void claveIncorrecta() throws Exception {
        HttpResponse<String> r = enviar("POST", "/autenticacion/login", "medico.demo:mal");

        assertAll(
                () -> assertEquals(401, r.statusCode()),
                () -> assertNotNull(r.headers().firstValue("WWW-Authenticate").orElse(null)));
    }

    @Test
    @DisplayName("H3. Sin cabecera Authorization: 401")
    void sinCredenciales() throws Exception {
        assertEquals(401, enviar("POST", "/autenticacion/login", null).statusCode());
    }

    @Test
    @DisplayName("H4. Con GET en el login: 405")
    void metodoNoPermitido() throws Exception {
        assertEquals(405,
                enviar("GET", "/autenticacion/login", "medico.demo:demo").statusCode());
    }

    @Test
    @DisplayName("H5. Ruta desconocida: 404")
    void rutaDesconocida() throws Exception {
        assertEquals(404,
                enviar("POST", "/autenticacion/otra", "medico.demo:demo").statusCode());
    }

    @Test
    @DisplayName("H6. Si el servicio falla, responde 500")
    void errorInterno() throws Exception {
        servidor.stop(0);
        IAutenticacionService roto = (usuario, clave) -> {
            throw new IllegalStateException("fallo");
        };
        servidor = AutenticacionHttpHandler.crearServidor(0, roto);
        servidor.start();
        url = "http://127.0.0.1:" + servidor.getAddress().getPort();

        assertEquals(500,
                enviar("POST", "/autenticacion/login", "medico.demo:demo").statusCode());
    }

    @Test
    @DisplayName("H7. Cada rol de demostración recibe su rol")
    void cadaRol() throws Exception {
        for (Rol rol : Rol.values()) {
            servidor.stop(0);
            servidor = AutenticacionHttpHandler.crearServidor(0,
                    (usuario, clave) -> Optional.of(new Sesion("u.demo", rol)));
            servidor.start();
            url = "http://127.0.0.1:" + servidor.getAddress().getPort();

            HttpResponse<String> r = enviar("POST", "/autenticacion/login", "u.demo:demo");
            assertTrue(r.body().contains("rol=" + rol.name()), "Rol: " + rol);
        }
    }
}
