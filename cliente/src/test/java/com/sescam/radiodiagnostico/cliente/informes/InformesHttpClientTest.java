package com.sescam.radiodiagnostico.cliente.informes;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

class InformesHttpClientTest {

    private HttpServer servidor;

    private InformesHttpClient cliente;

    private String rutaRecibida;
    private String metodoRecibido;
    private String cuerpoRecibido;
    private String authRecibida;

    @BeforeEach
    void preparar()
            throws IOException {

        servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0);

        servidor.createContext(
                "/informes",
                exchange -> {

                    rutaRecibida =
                            exchange.getRequestURI()
                                    .toString();

                    metodoRecibido =
                            exchange.getRequestMethod();

                    authRecibida =
                            exchange.getRequestHeaders()
                                    .getFirst(
                                            "Authorization");

                    cuerpoRecibido =
                            new String(
                                    exchange.getRequestBody()
                                            .readAllBytes(),
                                    StandardCharsets.UTF_8);

                    byte[] respuesta =
                            "OK".getBytes(
                                    StandardCharsets.UTF_8);

                    exchange.sendResponseHeaders(
                            200,
                            respuesta.length);

                    exchange.getResponseBody()
                            .write(respuesta);

                    exchange.close();
                });

        servidor.start();

        cliente =
                new InformesHttpClient(
                        "http://127.0.0.1:"
                        + servidor.getAddress().getPort()
                        + "/informes");
    }

    @AfterEach
    void finalizar() {

        servidor.stop(0);
    }

    @Test
    void crearInforme()
            throws Exception {

        cliente.setCredenciales(
                "medico.demo",
                "demo");

        InformesHttpClient.Respuesta r =
                cliente.crearInforme(
                        10,
                        20,
                        "RX",
                        "Normal",
                        "img1");

        assertEquals(
                200,
                r.codigo());

        assertEquals(
                "/informes/crear",
                rutaRecibida);

        assertEquals(
                "POST",
                metodoRecibido);

        assertNotNull(
                authRecibida);

        assertTrue(
                cuerpoRecibido.contains(
                        "idPaciente=10"));

        assertTrue(
                cuerpoRecibido.contains(
                        "idPrueba=20"));
    }

    @Test
    void consultarInforme()
            throws Exception {

        InformesHttpClient.Respuesta r =
                cliente.consultarInforme(
                        7);

        assertEquals(
                200,
                r.codigo());

        assertEquals(
                "/informes/consultar?id=7",
                rutaRecibida);

        assertEquals(
                "GET",
                metodoRecibido);
    }

    @Test
    void consultarInformesPaciente()
            throws Exception {

        InformesHttpClient.Respuesta r =
                cliente.consultarInformesPaciente(
                        5);

        assertEquals(
                200,
                r.codigo());

        assertEquals(
                "/informes/paciente?idPaciente=5",
                rutaRecibida);

        assertEquals(
                "GET",
                metodoRecibido);
    }

    @Test
    void constructorNormal() {

        InformesHttpClient c =
                new InformesHttpClient();

        assertNotNull(c);
    }

    @Test
    void constructorParametrizado() {

        InformesHttpClient c =
                new InformesHttpClient(
                        "http://localhost");

        assertNotNull(c);
    }

    @Test
    void credencialesNulas() {

        cliente.setCredenciales(
                null,
                null);

        assertDoesNotThrow(
                () -> cliente.consultarInforme(
                        1));
    }

    @Test
    void respuesta200() {

        InformesHttpClient.Respuesta r =
                new InformesHttpClient.Respuesta(
                        200,
                        "ok");

        assertTrue(
                r.correcta());
    }

    @Test
    void respuesta299() {

        InformesHttpClient.Respuesta r =
                new InformesHttpClient.Respuesta(
                        299,
                        "ok");

        assertTrue(
                r.correcta());
    }

    @Test
    void respuesta300() {

        InformesHttpClient.Respuesta r =
                new InformesHttpClient.Respuesta(
                        300,
                        "error");

        assertFalse(
                r.correcta());
    }

    @Test
    void respuesta403() {

        InformesHttpClient.Respuesta r =
                new InformesHttpClient.Respuesta(
                        403,
                        "error");

        assertFalse(
                r.correcta());
    }

    @Test
    void parametrosNulos()
            throws Exception {

        cliente.crearInforme(
                1,
                1,
                null,
                null,
                null);

        assertNotNull(
                cuerpoRecibido);
    }
}