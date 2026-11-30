package com.sescam.radiodiagnostico.cliente.notificaciones;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.sun.net.httpserver.HttpServer;

@DisplayName("CDU13 · Cliente HTTP de notificaciones")
class NotificacionesHttpClientTest {

    private HttpServer servidor;
    private NotificacionesHttpClient cliente;
    private String base;

    private volatile int codigo;
    private volatile String respuesta;

    private final AtomicReference<String> metodo = new AtomicReference<>();
    private final AtomicReference<String> ruta = new AtomicReference<>();
    private final AtomicReference<String> autorizacion = new AtomicReference<>();

    @BeforeEach
    void preparar() throws Exception {
        codigo = 200;
        respuesta = "";

        servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        servidor.createContext("/notificaciones", peticion -> {
            metodo.set(peticion.getRequestMethod());
            ruta.set(peticion.getRequestURI().toString());
            autorizacion.set(
                    peticion.getRequestHeaders().getFirst("Authorization"));

            byte[] cuerpo = respuesta.getBytes(StandardCharsets.UTF_8);

            try {
                peticion.sendResponseHeaders(
                        codigo, cuerpo.length == 0 ? -1 : cuerpo.length);

                if (cuerpo.length > 0) {
                    peticion.getResponseBody().write(cuerpo);
                }
            } finally {
                peticion.close();
            }
        });

        servidor.start();

        base = "http://127.0.0.1:"
                + servidor.getAddress().getPort()
                + "/notificaciones";

        cliente = new NotificacionesHttpClient(base);
    }

    @AfterEach
    void cerrar() {
        servidor.stop(0);
    }

    @Test
    @DisplayName("Consulta varios avisos con autenticación y decodifica los campos")
    void consultaAvisos() throws Exception {
        respuesta = "id=uno&tipo=CITA&mensaje=Ana+%26+Luis%3DOK&leida=false"
                + "\n\n"
                + "id=dos&tipo=INFORME&mensaje=Informe+disponible&leida=true";

        char[] clave = "demo".toCharArray();

        var avisos = cliente.consultar(" paciente.demo ", clave);

        String basic = "Basic " + Base64.getEncoder().encodeToString(
                "paciente.demo:demo".getBytes(StandardCharsets.UTF_8));

        assertAll(
                () -> assertEquals("GET", metodo.get()),
                () -> assertEquals("/notificaciones", ruta.get()),
                () -> assertEquals(basic, autorizacion.get()),
                () -> assertEquals(2, avisos.size()),
                () -> assertEquals(
                        "Ana & Luis=OK", avisos.get(0).get("mensaje")),
                () -> assertEquals("true", avisos.get(1).get("leida")),
                () -> assertArrayEquals("demo".toCharArray(), clave));
    }

    @Test
    @DisplayName("Una respuesta vacía produce una lista vacía")
    void consultaSinAvisos() throws Exception {
        respuesta = "\n  \n";

        assertTrue(cliente.consultar(
                "paciente.demo", "demo".toCharArray()).isEmpty());
    }

    @Test
    @DisplayName("Marca como leída usando POST y el UUID en la ruta")
    void marcaLeida() throws Exception {
        UUID id = UUID.randomUUID();

        cliente.marcarLeida(
                id, "paciente.demo", "demo".toCharArray());

        assertAll(
                () -> assertEquals("POST", metodo.get()),
                () -> assertEquals(
                        "/notificaciones/" + id + "/leida", ruta.get()));
    }

    @ParameterizedTest
    @ValueSource(ints = {401, 403, 404, 500})
    @DisplayName("Convierte los rechazos HTTP en errores comprensibles")
    void informaErroresHttp(int estado) {
        codigo = estado;

        IOException error = assertThrows(IOException.class,
                () -> cliente.consultar(
                        "paciente.demo", "demo".toCharArray()));

        assertTrue(error.getMessage().startsWith("Error " + estado + ":"));
    }

    @Test
    @DisplayName("Rechaza credenciales incompletas e identificadores nulos")
    void validaDatosAntesDeEnviar() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.consultar(null, "demo".toCharArray())),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.consultar(" ", "demo".toCharArray())),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.consultar("paciente.demo", null)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.consultar("paciente.demo", new char[0])),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.marcarLeida(
                                null, "paciente.demo", "demo".toCharArray())),
                () -> assertNull(metodo.get()));
    }

    @Test
    @DisplayName("Rechaza respuestas mal formadas o mal codificadas")
    void rechazaRespuestaIncorrecta() {
        assertAll(
                () -> assertThrows(IOException.class,
                        () -> NotificacionesHttpClient.leerCampos("sinIgual")),
                () -> assertThrows(IOException.class,
                        () -> NotificacionesHttpClient.leerCampos("mensaje=%ZZ")));
    }

    @Test
    @DisplayName("El constructor predeterminado respeta el puerto configurado")
    void constructorConPuertoConfigurado() throws Exception {
        String anterior = System.getProperty("notificaciones.puerto");

        try {
            System.setProperty(
                    "notificaciones.puerto",
                    Integer.toString(servidor.getAddress().getPort()));

            var predeterminado = new NotificacionesHttpClient();

            assertTrue(predeterminado.consultar(
                    "paciente.demo", "demo".toCharArray()).isEmpty());

            assertEquals("/notificaciones", ruta.get());
        } finally {
            if (anterior == null) {
                System.clearProperty("notificaciones.puerto");
            } else {
                System.setProperty("notificaciones.puerto", anterior);
            }
        }
    }
}