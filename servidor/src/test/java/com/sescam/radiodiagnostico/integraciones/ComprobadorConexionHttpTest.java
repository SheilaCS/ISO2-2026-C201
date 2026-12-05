package com.sescam.radiodiagnostico.integraciones;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CDU22 · Disponibilidad HTTP de sistemas externos")
class ComprobadorConexionHttpTest {

    private HttpServer externo;

    @AfterEach
    void detener() {
        if (externo != null) {
            externo.stop(0);
        }
    }

    @ParameterizedTest(name = "HTTP {0} → disponible={1}")
    @CsvSource({
            "200, true",
            "204, true",
            "299, true",
            "300, false",
            "401, false",
            "403, false",
            "404, false",
            "405, false",
            "500, false",
            "503, false"
    })
    @DisplayName("Interpreta las respuestas del endpoint externo")
    void interpretaRespuesta(int codigo, boolean disponible)
            throws Exception {

        AtomicReference<String> metodo = new AtomicReference<>();

        externo = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        externo.createContext("/servicio", peticion -> {
            metodo.set(peticion.getRequestMethod());
            peticion.sendResponseHeaders(codigo, -1);
            peticion.close();
        });

        externo.start();

        ConfiguracionIntegracion configuracion =
                new ConfiguracionIntegracion(
                        SistemaExterno.HCE,
                        direccion("/servicio"),
                        true);

        ComprobadorConexionHttp.Resultado resultado =
                new ComprobadorConexionHttp().comprobar(configuracion);

        assertAll(
                () -> assertEquals(disponible, resultado.disponible()),
                () -> assertEquals(codigo, resultado.codigoHttp()),
                () -> assertEquals("HEAD", metodo.get()),
                () -> assertNotNull(resultado.mensaje()),
                () -> assertFalse(resultado.mensaje().isBlank())
        );

        if (codigo == 401 || codigo == 403) {
            assertTrue(resultado.mensaje().contains("autorización"));
        }

        if (codigo == 405) {
            assertTrue(resultado.mensaje().contains("no permite HEAD"));
        }
    }

    @Test
    @DisplayName("No sigue redirecciones a otro endpoint")
    void noSigueRedirecciones() throws Exception {
        AtomicInteger llamadasDestino = new AtomicInteger();

        externo = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        externo.createContext("/origen", peticion -> {
            peticion.getResponseHeaders().set("Location", "/destino");
            peticion.sendResponseHeaders(302, -1);
            peticion.close();
        });

        externo.createContext("/destino", peticion -> {
            llamadasDestino.incrementAndGet();
            peticion.sendResponseHeaders(200, -1);
            peticion.close();
        });

        externo.start();

        ConfiguracionIntegracion configuracion =
                new ConfiguracionIntegracion(
                        SistemaExterno.RIS_PACS,
                        direccion("/origen"),
                        true);

        var resultado =
                new ComprobadorConexionHttp().comprobar(configuracion);

        assertAll(
                () -> assertFalse(resultado.disponible()),
                () -> assertEquals(302, resultado.codigoHttp()),
                () -> assertEquals(0, llamadasDestino.get())
        );
    }

    @Test
    @DisplayName("Una configuración desactivada no provoca conexiones")
    void desactivadaNoRealizaPeticion() throws Exception {
        AtomicInteger peticiones = new AtomicInteger();

        externo = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        externo.createContext("/servicio", peticion -> {
            peticiones.incrementAndGet();
            peticion.sendResponseHeaders(200, -1);
            peticion.close();
        });

        externo.start();

        ConfiguracionIntegracion configuracion =
                new ConfiguracionIntegracion(
                        SistemaExterno.SSO,
                        direccion("/servicio"),
                        false);

        assertThrows(IllegalStateException.class,
                () -> new ComprobadorConexionHttp()
                        .comprobar(configuracion));

        assertEquals(0, peticiones.get());
    }

    @Test
    @DisplayName("Un endpoint detenido devuelve un fallo controlado")
    void endpointNoDisponible() throws Exception {
        externo = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);
        externo.start();

        String url = direccion("/servicio");

        externo.stop(0);
        externo = null;

        ConfiguracionIntegracion configuracion =
                new ConfiguracionIntegracion(
                        SistemaExterno.ADMISION, url, true);

        var resultado =
                new ComprobadorConexionHttp().comprobar(configuracion);

        assertAll(
                () -> assertFalse(resultado.disponible()),
                () -> assertEquals(0, resultado.codigoHttp()),
                () -> assertFalse(resultado.mensaje().isBlank())
        );
    }

    @Test
    @DisplayName("Rechaza una configuración nula")
    void rechazaConfiguracionNula() {
        assertThrows(NullPointerException.class,
                () -> new ComprobadorConexionHttp().comprobar(null));
    }

    private String direccion(String ruta) {
        return "http://127.0.0.1:"
                + externo.getAddress().getPort()
                + ruta;
    }
}