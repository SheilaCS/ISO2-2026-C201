package com.sescam.radiodiagnostico.cliente.estadisticasglobales;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CDU21 · Cliente · Cliente HTTP de estadísticas globales")
class EstadisticasGlobalesHttpClientTest {

    private HttpServer servidor;

    private EstadisticasGlobalesHttpClient cliente;

    private int codigo;

    private String respuesta;

    private String autorizacionRecibida;

    private String consultaRecibida;

    private String metodoRecibido;

    private String rutaRecibida;

    @BeforeEach
    void preparar() throws IOException {

        codigo = 200;

        respuesta = "INFORME GLOBAL DE ESTADÍSTICAS SESCAM";

        servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        servidor.createContext(
                "/estadisticas-globales/reporte",
                peticion -> {

                    autorizacionRecibida =
                            peticion.getRequestHeaders()
                                    .getFirst("Authorization");

                    consultaRecibida =
                            peticion.getRequestURI().getQuery();

                    rutaRecibida =
                            peticion.getRequestURI().getPath();

                    metodoRecibido =
                            peticion.getRequestMethod();

                    byte[] contenido = respuesta.getBytes(
                            StandardCharsets.UTF_8);

                    peticion.sendResponseHeaders(
                            codigo, contenido.length);

                    try (var salida =
                            peticion.getResponseBody()) {

                        salida.write(contenido);
                    }

                    peticion.close();
                });

        servidor.start();

        cliente = new EstadisticasGlobalesHttpClient(
                "http://127.0.0.1:"
                + servidor.getAddress().getPort()
                + "/estadisticas-globales");
    }

    @AfterEach
    void finalizar() {

        if (servidor != null) {

            servidor.stop(0);
        }
    }

    @Test
    @DisplayName("Constructor por defecto")
    void constructorPorDefecto() {

        assertNotNull(
                new EstadisticasGlobalesHttpClient());
    }

    @Test
    @DisplayName("Generar informe correctamente")
    void generarInformeCorrectamente() throws Exception {

        var resultado = cliente.generarReporte(
                "admin.demo",
                "demo",
                "2026-01-01",
                "2026-12-31");

        assertEquals(200, resultado.codigo());

        assertEquals(respuesta, resultado.texto());

        assertEquals("GET", metodoRecibido);

        assertEquals(
                "/estadisticas-globales/reporte",
                rutaRecibida);

        assertEquals(
                "desde=2026-01-01&hasta=2026-12-31",
                consultaRecibida);
    }

    @Test
    @DisplayName("Comprobar cabecera de autorización")
    void comprobarAutorizacion() throws Exception {

        cliente.generarReporte(
                "admin.demo",
                "demo",
                "2026-01-01",
                "2026-12-31");

        String esperada = "Basic "
                + Base64.getEncoder().encodeToString(
                        "admin.demo:demo".getBytes(
                                StandardCharsets.UTF_8));

        assertEquals(
                esperada, autorizacionRecibida);
    }

    @Test
    @DisplayName("Usuario no autenticado")
    void usuarioNoAutenticado() throws Exception {

        codigo = 401;

        respuesta = "Debe autenticarse";

        var resultado = cliente.generarReporte(
                "usuario",
                "incorrecta",
                "2026-01-01",
                "2026-12-31");

        assertEquals(401, resultado.codigo());

        assertEquals(
                "Debe autenticarse", resultado.texto());
    }

    @Test
    @DisplayName("Usuario sin permisos")
    void usuarioSinPermisos() throws Exception {

        codigo = 403;

        respuesta =
                "Solo los administradores pueden generar informes globales";

        var resultado = cliente.generarReporte(
                "medico.demo",
                "demo",
                "2026-01-01",
                "2026-12-31");

        assertEquals(403, resultado.codigo());

        assertEquals(respuesta, resultado.texto());
    }

    @Test
    @DisplayName("Periodo incorrecto")
    void periodoIncorrecto() throws Exception {

        codigo = 400;

        respuesta = "Periodo incorrecto";

        var resultado = cliente.generarReporte(
                "admin.demo",
                "demo",
                "2026-12-31",
                "2026-01-01");

        assertEquals(400, resultado.codigo());

        assertEquals(respuesta, resultado.texto());
    }

    @Test
    @DisplayName("Error interno del servidor")
    void errorInterno() throws Exception {

        codigo = 500;

        respuesta = "Error interno del servidor";

        var resultado = cliente.generarReporte(
                "admin.demo",
                "demo",
                "2026-01-01",
                "2026-12-31");

        assertEquals(500, resultado.codigo());

        assertEquals(respuesta, resultado.texto());
    }

    @Test
    @DisplayName("Servicio no disponible")
    void servicioNoDisponible() throws Exception {

        codigo = 503;

        respuesta = "Servicio no disponible";

        var resultado = cliente.generarReporte(
                "admin.demo",
                "demo",
                "2026-01-01",
                "2026-12-31");

        assertEquals(503, resultado.codigo());

        assertEquals(respuesta, resultado.texto());
    }

    @Test
    @DisplayName("Conexión incorrecta")
    void conexionIncorrecta() {

        servidor.stop(0);

        servidor = null;

        assertThrows(IOException.class,
                () -> cliente.generarReporte(
                        "admin.demo",
                        "demo",
                        "2026-01-01",
                        "2026-12-31"));
    }

    @Test
    @DisplayName("Consulta interrumpida")
    void consultaInterrumpida() {

        Thread.currentThread().interrupt();

        try {

            assertThrows(InterruptedException.class,
                    () -> cliente.generarReporte(
                            "admin.demo",
                            "demo",
                            "2026-01-01",
                            "2026-12-31"));

        } finally {

            Thread.interrupted();
        }
    }

    @Test
    @DisplayName("Comprobar registro de respuesta")
    void comprobarRegistroRespuesta() {

        var resultado =
                new EstadisticasGlobalesHttpClient.Respuesta(
                        200, "Informe correcto");

        assertEquals(200, resultado.codigo());

        assertEquals(
                "Informe correcto", resultado.texto());
    }

    // Nueva prueba solicitada en la revisión del CDU21.

    @Test
    @DisplayName("Autorización con caracteres especiales")
    void autorizacionConCaracteresEspeciales()
            throws Exception {

        cliente.generarReporte(
                "médico.ñ",
                "cláve:ñ",
                "2026-01-01",
                "2026-12-31");

        assertNotNull(autorizacionRecibida);

        assertTrue(
                autorizacionRecibida.startsWith("Basic "));

        String credenciales = new String(
                Base64.getDecoder().decode(
                        autorizacionRecibida.substring(6)),
                StandardCharsets.UTF_8);

        assertEquals(
                "médico.ñ:cláve:ñ",
                credenciales);
    }
}