package com.sescam.radiodiagnostico.cliente.informesoperativos;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

class InformesOperativosHttpClientTest {

    private HttpServer servidor;

    private InformesOperativosHttpClient cliente;

    private String rutaRecibida;

    private String authRecibida;

    @BeforeEach
    void preparar()
            throws IOException {

        servidor = HttpServer.create(
                new InetSocketAddress(
                        "127.0.0.1",
                        0),
                0);

        servidor.createContext(
                "/informes-operativos",
                exchange -> {

                    rutaRecibida =
                            exchange.getRequestURI()
                                    .toString();

                    authRecibida =
                            exchange.getRequestHeaders()
                                    .getFirst(
                                            "Authorization");

                    byte[] contenido =
                            "OK".getBytes(
                                    StandardCharsets.UTF_8);

                    exchange.sendResponseHeaders(
                            200,
                            contenido.length);

                    exchange.getResponseBody()
                            .write(contenido);

                    exchange.close();
                });

        servidor.start();

        cliente =
                new InformesOperativosHttpClient(
                        "http://127.0.0.1:"
                                + servidor.getAddress().getPort()
                                + "/informes-operativos");
    }

    @AfterEach
    void finalizar() {

        servidor.stop(0);
    }

    @Test
    void constructorDefecto() {

        InformesOperativosHttpClient c =
                new InformesOperativosHttpClient();

        assertNotNull(
                c);
    }

    @Test
    void constructorParametrizado() {

        InformesOperativosHttpClient c =
                new InformesOperativosHttpClient(
                        "http://localhost");

        assertNotNull(
                c);
    }

    @Test
    void ocupacion()
            throws Exception {

        cliente.ocupacion(
                "2026-01-01",
                "2026-12-31",
                "1,2");

        assertTrue(
                rutaRecibida.contains(
                        "/ocupacion"));

        assertTrue(
                rutaRecibida.contains(
                        "medicos="));
    }

    @Test
    void esperas()
            throws Exception {

        cliente.esperas();

        assertEquals(
                "/informes-operativos/esperas",
                rutaRecibida);
    }

    @Test
    void cancelaciones()
            throws Exception {

        cliente.cancelaciones(
                "2026-01-01",
                "2026-12-31");

        assertTrue(
                rutaRecibida.contains(
                        "/cancelaciones"));
    }

    @Test
    void completo()
            throws Exception {

        cliente.completo(
                "2026-01-01",
                "2026-12-31",
                "1");

        assertTrue(
                rutaRecibida.contains(
                        "/completo"));
    }

    @Test
    void credencialesNulas() {

        cliente.setCredenciales(
                null,
                null);

        assertDoesNotThrow(
                () -> cliente.esperas());
    }

    @Test
    void credencialesConEspacios() {

        cliente.setCredenciales(
                " admin ",
                "demo");

        assertDoesNotThrow(
                () -> cliente.esperas());
    }

    @Test
    void ocupacionConAutorizacion()
            throws Exception {

        cliente.setCredenciales(
                "admin",
                "demo");

        cliente.ocupacion(
                "2026-01-01",
                "2026-12-31",
                "1");

        assertNotNull(
                authRecibida);
    }

    @Test
    void ocupacionSinAutorizacion()
            throws Exception {

        cliente.ocupacion(
                "2026-01-01",
                "2026-12-31",
                "1");

        assertEquals(
                null,
                authRecibida);
    }

    @Test
    void respuesta200() {

        InformesOperativosHttpClient.Respuesta r =
                new InformesOperativosHttpClient.Respuesta(
                        200,
                        "ok");

        assertTrue(
                r.correcta());
    }

    @Test
    void respuesta299() {

        InformesOperativosHttpClient.Respuesta r =
                new InformesOperativosHttpClient.Respuesta(
                        299,
                        "ok");

        assertTrue(
                r.correcta());
    }

    @Test
    void respuesta300() {

        InformesOperativosHttpClient.Respuesta r =
                new InformesOperativosHttpClient.Respuesta(
                        300,
                        "error");

        assertFalse(
                r.correcta());
    }

    @Test
    void respuesta403() {

        InformesOperativosHttpClient.Respuesta r =
                new InformesOperativosHttpClient.Respuesta(
                        403,
                        "error");

        assertFalse(
                r.correcta());
    }

    @Test
    void codificaEspacios()
            throws Exception {

        cliente.ocupacion(
                "2026-01-01",
                "2026-12-31",
                "1, 2");

        assertTrue(
                rutaRecibida.contains(
                        "%2C"));
    }

    // Test para la Imagen 3: Cubrir el 'false' de Respuesta.correcta()
@Test
void respuestaNoCorrecta() {
    InformesOperativosHttpClient.Respuesta respuesta = 
            new InformesOperativosHttpClient.Respuesta(400, "Error");
    
    // Al ser 400, el código >= 200 (true) && código < 300 (false) -> da false
    assertEquals(false, respuesta.correcta());
}

// Test para la Imagen 2: Cubrir las dos ramas de 'codificar'
@Test
void cubrirMetodoCodificar() throws Exception {
    // Obtenemos el método privado por reflexión
    Method codificar = InformesOperativosHttpClient.class.getDeclaredMethod("codificar", String.class);
    codificar.setAccessible(true);

    // Ramas: texto == null ? "" : texto.strip()
    // Caso 1: texto es null (debe devolver "")
    String resultadoNull = (String) codificar.invoke(null, (Object) null);
    assertEquals("", resultadoNull);

    // Caso 2: texto normal (debe devolver el string codificado)
    String resultadoNormal = (String) codificar.invoke(null, " hola mundo ");
    assertEquals("hola+mundo", resultadoNormal); // URLEncoder convierte espacios en '+'
}
}