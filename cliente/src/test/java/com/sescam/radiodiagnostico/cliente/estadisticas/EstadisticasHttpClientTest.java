package com.sescam.radiodiagnostico.cliente.estadisticas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.sun.net.httpserver.HttpServer;

@DisplayName("CDU19 · Cliente HTTP de estadísticas")
class EstadisticasHttpClientTest {

    private HttpServer servidor;
    private EstadisticasHttpClient cliente;
    private String rutaRecibida;
    private String authRecibida;
    private int codigo = 200;
    private String cuerpo = "Solicitudes: 2";

    @BeforeEach
    void preparar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/estadisticas", e -> {
            rutaRecibida = e.getRequestURI().toString();
            authRecibida = e.getRequestHeaders().getFirst("Authorization");
            byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
            e.sendResponseHeaders(codigo, bytes.length);
            e.getResponseBody().write(bytes);
            e.close();
        });
        servidor.start();
        cliente = new EstadisticasHttpClient(
                "http://127.0.0.1:" + servidor.getAddress().getPort() + "/estadisticas");
    }

    @AfterEach
    void cerrar() {
        servidor.stop(0);
    }

    @Test
    @DisplayName("Envía las credenciales del médico y devuelve el texto del servidor")
    void consultaCorrecta() throws Exception {
        cliente.setCredenciales("  medico.demo  ", "demo");

        EstadisticasHttpClient.Respuesta r = cliente.consultar("", "");

        assertTrue(r.correcta());
        assertEquals("Solicitudes: 2", r.texto());
        assertEquals("/estadisticas/medico", rutaRecibida);
        assertEquals("Basic " + Base64.getEncoder().encodeToString(
                "medico.demo:demo".getBytes(StandardCharsets.UTF_8)), authRecibida);
    }

    @ParameterizedTest(name = "desde=\"{0}\", hasta=\"{1}\" → {2}")
    @DisplayName("Solo se envían las fechas que no están vacías")
    @CsvSource({
        "'',         '',          /estadisticas/medico",
        "2026-12-01, '',          /estadisticas/medico?desde=2026-12-01",
        "'',         2026-12-31,  /estadisticas/medico?hasta=2026-12-31",
        "2026-12-01, 2026-12-31,  /estadisticas/medico?desde=2026-12-01&hasta=2026-12-31"
    })
    void periodo(String desde, String hasta, String ruta) throws Exception {
        cliente.setCredenciales("medico.demo", "demo");

        cliente.consultar(desde, hasta);

        assertEquals(ruta, rutaRecibida);
    }

    @Test
    @DisplayName("Sin usuario no se envía la cabecera Authorization")
    void sinCredenciales() throws Exception {
        cliente.setCredenciales(null, null);

        cliente.consultar(null, null);

        assertNull(authRecibida);
    }

    @Test
    @DisplayName("Una respuesta de error se devuelve con su código")
    void respuestaDeError() throws Exception {
        codigo = 403;
        cuerpo = "Acceso denegado";
        cliente.setCredenciales("paciente.demo", "demo");

        EstadisticasHttpClient.Respuesta r = cliente.consultar("", "");

        assertFalse(r.correcta());
        assertEquals(403, r.codigo());
        assertEquals("Acceso denegado", r.texto());
    }

    @Test
    @DisplayName("Si el servidor está apagado se lanza IOException")
    void servidorApagado() {
        servidor.stop(0);
        cliente.setCredenciales("medico.demo", "demo");

        assertThrows(IOException.class, () -> cliente.consultar("", ""));
    }
}
