package com.sescam.radiodiagnostico.cliente.parametros;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

public class ParametrosHttpClientTest {

    private HttpServer servidor;
    private String urlBase;

    private String ultimaAuthorization;
    private String ultimoBody;
    private String ultimoQuery;

    @BeforeEach
    void preparar() throws Exception {

        servidor = HttpServer.create(
                new InetSocketAddress(0),
                0);

        servidor.createContext(
                "/parametros/guardar",
                exchange -> {

                    ultimaAuthorization =
                            exchange.getRequestHeaders()
                                    .getFirst("Authorization");

                    ultimoBody = new String(
                            exchange.getRequestBody()
                                    .readAllBytes());

                    responder(
                            exchange,
                            200,
                            "PARAMETRO GUARDADO");
                });

        servidor.createContext(
                "/parametros/consultar",
                exchange -> {

                    ultimaAuthorization =
                            exchange.getRequestHeaders()
                                    .getFirst("Authorization");

                    ultimoQuery =
                            exchange.getRequestURI()
                                    .getRawQuery();

                    responder(
                            exchange,
                            200,
                            "VALOR PARAMETRO");
                });

        servidor.createContext(
                "/parametros/listar",
                exchange -> {

                    ultimaAuthorization =
                            exchange.getRequestHeaders()
                                    .getFirst("Authorization");

                    ultimoQuery =
                            exchange.getRequestURI()
                                    .getRawQuery();

                    responder(
                            exchange,
                            200,
                            "LISTA PARAMETROS");
                });

        servidor.start();

        urlBase =
                "http://localhost:"
                        + servidor.getAddress().getPort()
                        + "/parametros";
    }

    @AfterEach
    void finalizar() {

        if (servidor != null) {
            servidor.stop(0);
        }
    }

    private void responder(
            HttpExchange exchange,
            int codigo,
            String cuerpo)
            throws IOException {

        exchange.sendResponseHeaders(
                codigo,
                cuerpo.getBytes().length);

        try (OutputStream os =
                     exchange.getResponseBody()) {

            os.write(cuerpo.getBytes());
        }
    }

    // ------------------------------------
    // CONSTRUCTORES
    // ------------------------------------

    @Test
    @DisplayName("Constructor por defecto")
    void testConstructorDefecto() {

        ParametrosHttpClient cliente =
                new ParametrosHttpClient();

        assertNotNull(cliente);
    }

    @Test
    @DisplayName("Constructor parametrizado")
    void testConstructorParametrizado() {

        ParametrosHttpClient cliente =
                new ParametrosHttpClient(urlBase);

        assertNotNull(cliente);
    }

    // ------------------------------------
    // RESPUESTA
    // ------------------------------------

    @Test
    @DisplayName("Respuesta correcta con 200")
    void testRespuesta200() {

        ParametrosHttpClient.Respuesta respuesta =
                new ParametrosHttpClient.Respuesta(
                        200,
                        "OK");

        assertTrue(respuesta.correcta());
    }

    @Test
    @DisplayName("Respuesta correcta con 299")
    void testRespuesta299() {

        ParametrosHttpClient.Respuesta respuesta =
                new ParametrosHttpClient.Respuesta(
                        299,
                        "OK");

        assertTrue(respuesta.correcta());
    }

    @Test
    @DisplayName("Respuesta incorrecta con 300")
    void testRespuesta300() {

        ParametrosHttpClient.Respuesta respuesta =
                new ParametrosHttpClient.Respuesta(
                        300,
                        "ERROR");

        assertFalse(respuesta.correcta());
    }

    @Test
    @DisplayName("Respuesta incorrecta con 404")
    void testRespuesta404() {

        ParametrosHttpClient.Respuesta respuesta =
                new ParametrosHttpClient.Respuesta(
                        404,
                        "ERROR");

        assertFalse(respuesta.correcta());
    }

    // ------------------------------------
    // CREDENCIALES
    // ------------------------------------

    @Test
    @DisplayName("Aceptar credenciales nulas")
    void testCredencialesNulas() {

        ParametrosHttpClient cliente =
                new ParametrosHttpClient(urlBase);

        assertDoesNotThrow(() ->
                cliente.setCredenciales(
                        null,
                        null));
    }

    @Test
    @DisplayName("Enviar cabecera Authorization")
    void testAuthorization() throws Exception {

        ParametrosHttpClient cliente =
                new ParametrosHttpClient(urlBase);

        cliente.setCredenciales(
                "admin.demo",
                "demo");

        cliente.listarParametros(
                "TIPO_PRUEBA");

        assertNotNull(ultimaAuthorization);

        assertTrue(
                ultimaAuthorization.startsWith(
                        "Basic "));
    }

    // ------------------------------------
    // GUARDAR
    // ------------------------------------

    @Test
    @DisplayName("Guardar parámetro")
    void testGuardarParametro()
            throws Exception {

        ParametrosHttpClient cliente =
                new ParametrosHttpClient(
                        urlBase);

        ParametrosHttpClient.Respuesta respuesta =
                cliente.guardarParametro(
                        "TIPO_PRUEBA",
                        "RM",
                        "Resonancia");

        assertEquals(
                200,
                respuesta.codigo());

        assertEquals(
                "PARAMETRO GUARDADO",
                respuesta.texto());

        assertTrue(
                ultimoBody.contains(
                        "categoria=TIPO_PRUEBA"));

        assertTrue(
                ultimoBody.contains(
                        "clave=RM"));

        assertTrue(
                ultimoBody.contains(
                        "valor=Resonancia"));
    }

    // ------------------------------------
    // CONSULTAR
    // ------------------------------------

    @Test
    @DisplayName("Consultar parámetro")
    void testConsultarParametro()
            throws Exception {

        ParametrosHttpClient cliente =
                new ParametrosHttpClient(
                        urlBase);

        ParametrosHttpClient.Respuesta respuesta =
                cliente.consultarParametro(
                        "TIPO_PRUEBA",
                        "RM");

        assertEquals(
                200,
                respuesta.codigo());

        assertEquals(
                "VALOR PARAMETRO",
                respuesta.texto());

        assertTrue(
                ultimoQuery.contains(
                        "categoria=TIPO_PRUEBA"));

        assertTrue(
                ultimoQuery.contains(
                        "clave=RM"));
    }

    // ------------------------------------
    // LISTAR
    // ------------------------------------

    @Test
    @DisplayName("Listar parámetros")
    void testListarParametros()
            throws Exception {

        ParametrosHttpClient cliente =
                new ParametrosHttpClient(
                        urlBase);

        ParametrosHttpClient.Respuesta respuesta =
                cliente.listarParametros(
                        "TIPO_PRUEBA");

        assertEquals(
                200,
                respuesta.codigo());

        assertEquals(
                "LISTA PARAMETROS",
                respuesta.texto());

        assertTrue(
                ultimoQuery.contains(
                        "categoria=TIPO_PRUEBA"));
    }

    // ------------------------------------
    // CODIFICACION
    // ------------------------------------

    @Test
    @DisplayName("Codificar espacios como %20")
    void testCodificacionEspacios()
            throws Exception {

        ParametrosHttpClient cliente =
                new ParametrosHttpClient(
                        urlBase);

        cliente.consultarParametro(
                "TIPO PRUEBA",
                "RM cerebral");

        assertTrue(
                ultimoQuery.contains(
                        "TIPO%20PRUEBA"));

        assertTrue(
                ultimoQuery.contains(
                        "RM%20cerebral"));
    }
}