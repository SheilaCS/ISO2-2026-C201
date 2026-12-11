package com.sescam.radiodiagnostico.cliente.seguimientopaciente;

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

class SeguimientoPacienteHttpClientTest {

    private HttpServer servidor;

    private SeguimientoPacienteHttpClient cliente;

    private String rutaRecibida;
    private String metodoRecibido;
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
                "/seguimiento-paciente",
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
                new SeguimientoPacienteHttpClient(
                        "http://127.0.0.1:"
                                + servidor.getAddress().getPort()
                                + "/seguimiento-paciente");
    }

    @AfterEach
    void finalizar() {

        servidor.stop(0);
    }

    @Test
    void misSeguimientos()
            throws Exception {

        cliente.setCredenciales(
                "paciente.demo",
                "demo");

        SeguimientoPacienteHttpClient.Respuesta r =
                cliente.misSeguimientos();

        assertEquals(
                200,
                r.codigo());

        assertEquals(
                "/seguimiento-paciente/mis-seguimientos",
                rutaRecibida);

        assertEquals(
                "GET",
                metodoRecibido);
    }

    @Test
    void seguimiento()
            throws Exception {

        cliente.setCredenciales(
                "paciente.demo",
                "demo");

        SeguimientoPacienteHttpClient.Respuesta r =
                cliente.seguimiento(
                        7);

        assertEquals(
                200,
                r.codigo());

        assertEquals(
                "/seguimiento-paciente/seguimiento?id=7",
                rutaRecibida);

        assertEquals(
                "GET",
                metodoRecibido);
    }

    @Test
    void constructorNormal() {

        SeguimientoPacienteHttpClient c =
                new SeguimientoPacienteHttpClient();

        assertNotNull(c);
    }

    @Test
    void constructorParametrizado() {

        SeguimientoPacienteHttpClient c =
                new SeguimientoPacienteHttpClient(
                        "http://localhost");

        assertNotNull(c);
    }

    @Test
    void credencialesNulas() {

        cliente.setCredenciales(
                null,
                null);

        assertDoesNotThrow(
                () -> cliente.misSeguimientos());
    }

    @Test
    void credencialesConEspacios() {

        cliente.setCredenciales(
                " paciente.demo ",
                "demo");

        assertDoesNotThrow(
                () -> cliente.misSeguimientos());
    }

    @Test
    void respuesta200() {

        SeguimientoPacienteHttpClient.Respuesta r =
                new SeguimientoPacienteHttpClient.Respuesta(
                        200,
                        "ok");

        assertTrue(
                r.correcta());
    }

    @Test
    void respuesta299() {

        SeguimientoPacienteHttpClient.Respuesta r =
                new SeguimientoPacienteHttpClient.Respuesta(
                        299,
                        "ok");

        assertTrue(
                r.correcta());
    }

    @Test
    void respuesta300() {

        SeguimientoPacienteHttpClient.Respuesta r =
                new SeguimientoPacienteHttpClient.Respuesta(
                        300,
                        "error");

        assertFalse(
                r.correcta());
    }

    @Test
    void respuesta403() {

        SeguimientoPacienteHttpClient.Respuesta r =
                new SeguimientoPacienteHttpClient.Respuesta(
                        403,
                        "error");

        assertFalse(
                r.correcta());
    }

    @Test
    void seguimientoConCredenciales()
            throws Exception {

        cliente.setCredenciales(
                "paciente",
                "clave");

        cliente.seguimiento(
                1);

        assertNotNull(
                authRecibida);
    }

    @Test
    void misSeguimientosConCredenciales()
            throws Exception {

        cliente.setCredenciales(
                "paciente",
                "clave");

        cliente.misSeguimientos();

        assertNotNull(
                authRecibida);
    }
}