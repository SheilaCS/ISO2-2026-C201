package com.sescam.radiodiagnostico.cliente.solicitudes;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

class SolicitudHttpClientTest {

    private HttpServer servidor;
    private String urlBase;

    @BeforeEach
    void iniciarServidor() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress(0), 0);

        servidor.createContext("/solicitudes/crear", exchange -> {
            responder(exchange, 201, "SOLICITUD CREADA");
        });

        servidor.createContext("/solicitudes/consultar", exchange -> {
            responder(exchange, 200, "SOLICITUD ENCONTRADA");
        });

        servidor.start();

        int puerto = servidor.getAddress().getPort();
        urlBase = "http://localhost:" + puerto + "/solicitudes";
    }

    @AfterEach
    void detenerServidor() {
        servidor.stop(0);
    }

    @Test
    void respuestaCorrectaDevuelveTrueParaCodigo2xx() {
        SolicitudHttpClient.Respuesta r =
                new SolicitudHttpClient.Respuesta(200, "OK");

        assertTrue(r.correcta());
    }

    @Test
    void respuestaCorrectaDevuelveFalseParaCodigoError() {
        SolicitudHttpClient.Respuesta r =
                new SolicitudHttpClient.Respuesta(404, "ERROR");

        assertFalse(r.correcta());
    }

    @Test
    void crearSolicitudDebeEnviarPeticionYRecibirRespuesta()
            throws Exception {

        SolicitudHttpClient cliente =
                new SolicitudHttpClient(urlBase);

        SolicitudHttpClient.Respuesta respuesta =
                cliente.crearSolicitud(
                        1,
                        "RM",
                        "Dolor lumbar",
                        "Estudio urgente",
                        "ALTA");

        assertEquals(201, respuesta.codigo());
        assertEquals("SOLICITUD CREADA", respuesta.texto());
        assertTrue(respuesta.correcta());
    }

    @Test
    void consultarSolicitudDebeObtenerRespuesta()
            throws Exception {

        SolicitudHttpClient cliente =
                new SolicitudHttpClient(urlBase);

        SolicitudHttpClient.Respuesta respuesta =
                cliente.consultarSolicitud(123);

        assertEquals(200, respuesta.codigo());
        assertEquals("SOLICITUD ENCONTRADA", respuesta.texto());
    }

    @Test
    void debeAceptarCredenciales()
            throws Exception {

        servidor.removeContext("/solicitudes/consultar");

        servidor.createContext("/solicitudes/consultar", exchange -> {

            String auth =
                    exchange.getRequestHeaders()
                            .getFirst("Authorization");

            if (auth != null && auth.startsWith("Basic ")) {
                responder(exchange, 200, "AUTORIZADO");
            } else {
                responder(exchange, 401, "NO AUTORIZADO");
            }
        });

        SolicitudHttpClient cliente =
                new SolicitudHttpClient(urlBase);

        cliente.setCredenciales("usuario", "clave");

        SolicitudHttpClient.Respuesta respuesta =
                cliente.consultarSolicitud(5);

        assertEquals(200, respuesta.codigo());
        assertEquals("AUTORIZADO", respuesta.texto());
    }

    @Test
    void sinCredencialesDebeRecibir401()
            throws Exception {

        servidor.removeContext("/solicitudes/consultar");

        servidor.createContext("/solicitudes/consultar", exchange -> {

            String auth =
                    exchange.getRequestHeaders()
                            .getFirst("Authorization");

            if (auth == null) {
                responder(exchange, 401, "NO AUTORIZADO");
            } else {
                responder(exchange, 200, "AUTORIZADO");
            }
        });

        SolicitudHttpClient cliente =
                new SolicitudHttpClient(urlBase);

        SolicitudHttpClient.Respuesta respuesta =
                cliente.consultarSolicitud(5);

        assertEquals(401, respuesta.codigo());
        assertFalse(respuesta.correcta());
    }

    @Test
    void setCredencialesDebeAceptarValoresNulos()
            throws Exception {

        SolicitudHttpClient cliente =
                new SolicitudHttpClient(urlBase);

        assertDoesNotThrow(() ->
                cliente.setCredenciales(null, null));
    }

    private void responder(HttpExchange exchange,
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
}