package com.sescam.radiodiagnostico.cliente.estadosolicitudes;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

class EstadoSolicitudesHttpClientTest {

    private HttpServer servidor;

    private EstadoSolicitudesHttpClient cliente;

    private String rutaRecibida;
    private String metodoRecibido;
    private String authRecibida;

    @BeforeEach
    void preparar()
            throws IOException {

        servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0);

        servidor.createContext(
                "/estado-solicitudes",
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
                new EstadoSolicitudesHttpClient(
                        "http://127.0.0.1:"
                                + servidor.getAddress().getPort()
                                + "/estado-solicitudes");
    }

    @AfterEach
    void finalizar() {

        servidor.stop(0);
    }

    @Test
    void consultarEstado()
            throws Exception {

        cliente.setCredenciales(
                "medico.demo",
                "demo");

        EstadoSolicitudesHttpClient.Respuesta r =
                cliente.consultarEstado(
                        7);

        assertEquals(
                200,
                r.codigo());

        assertEquals(
                "/estado-solicitudes/solicitud?id=7",
                rutaRecibida);

        assertEquals(
                "GET",
                metodoRecibido);

        assertNotNull(
                authRecibida);
    }

    @Test
    void consultarAgenda()
            throws Exception {

        EstadoSolicitudesHttpClient.Respuesta r =
                cliente.consultarAgenda(
                        15);

        assertEquals(
                200,
                r.codigo());

        assertEquals(
                "/estado-solicitudes/agenda?idMedico=15",
                rutaRecibida);

        assertEquals(
                "GET",
                metodoRecibido);
    }

    @Test
    void constructorNormal() {

        EstadoSolicitudesHttpClient c =
                new EstadoSolicitudesHttpClient();

        assertNotNull(c);
    }

    @Test
    void constructorParametrizado() {

        EstadoSolicitudesHttpClient c =
                new EstadoSolicitudesHttpClient(
                        "http://localhost");

        assertNotNull(c);
    }

    @Test
    void credencialesNulas() {

        cliente.setCredenciales(
                null,
                null);

        assertDoesNotThrow(
                () -> cliente.consultarEstado(
                        1));
    }

    @Test
    void respuesta200() {

        EstadoSolicitudesHttpClient.Respuesta r =
                new EstadoSolicitudesHttpClient.Respuesta(
                        200,
                        "ok");

        assertTrue(
                r.correcta());
    }

    @Test
    void respuesta299() {

        EstadoSolicitudesHttpClient.Respuesta r =
                new EstadoSolicitudesHttpClient.Respuesta(
                        299,
                        "ok");

        assertTrue(
                r.correcta());
    }

    @Test
    void respuesta300() {

        EstadoSolicitudesHttpClient.Respuesta r =
                new EstadoSolicitudesHttpClient.Respuesta(
                        300,
                        "error");

        assertFalse(
                r.correcta());
    }

    @Test
    void respuesta403() {

        EstadoSolicitudesHttpClient.Respuesta r =
                new EstadoSolicitudesHttpClient.Respuesta(
                        403,
                        "error");

        assertFalse(
                r.correcta());
    }

    @Test
    void consultarEstadoConCredenciales()
            throws Exception {

        cliente.setCredenciales(
                "medico",
                "clave");

        cliente.consultarEstado(
                1);

        assertNotNull(
                authRecibida);
    }

    @Test
    void consultarAgendaConCredenciales()
            throws Exception {

        cliente.setCredenciales(
                "medico",
                "clave");

        cliente.consultarAgenda(
                1);

        assertNotNull(
                authRecibida);
    }
}