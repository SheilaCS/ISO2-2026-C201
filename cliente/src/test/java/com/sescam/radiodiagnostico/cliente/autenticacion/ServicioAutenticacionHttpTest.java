package com.sescam.radiodiagnostico.cliente.autenticacion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

/**
 * Pruebas del cliente HTTP del inicio de sesión (CDU1, RF01).
 * Se usa un servidor falso del JDK: el cliente no depende del servidor real.
 */
@DisplayName("CDU1 · Cliente · ServicioAutenticacionHttp")
class ServicioAutenticacionHttpTest {

    private HttpServer servidorFalso;
    private int codigo;
    private String cuerpo;
    private String cabeceraRecibida;

    @BeforeEach
    void setUp() throws Exception {
        codigo = 200;
        cuerpo = "identificador=medico.demo\nrol=MEDICO";
        servidorFalso = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidorFalso.createContext("/autenticacion/login", peticion -> {
            cabeceraRecibida = peticion.getRequestHeaders().getFirst("Authorization");
            byte[] datos = cuerpo.getBytes(StandardCharsets.UTF_8);
            peticion.sendResponseHeaders(codigo, datos.length);
            peticion.getResponseBody().write(datos);
            peticion.close();
        });
        servidorFalso.start();
    }

    @AfterEach
    void tearDown() {
        servidorFalso.stop(0);
    }

    private ServicioAutenticacionHttp servicio() {
        return new ServicioAutenticacionHttp("http://127.0.0.1:"
                + servidorFalso.getAddress().getPort() + "/autenticacion/login");
    }

    @Test
    @DisplayName("C1. Respuesta 200: se convierte en SesionUsuario")
    void respuestaCorrecta() {
        SesionUsuario sesion = servicio().iniciarSesion("medico.demo", "demo".toCharArray());

        assertAll(
                () -> assertEquals("medico.demo", sesion.identificador()),
                () -> assertEquals("MEDICO", sesion.rol()));
    }

    @Test
    @DisplayName("C2. El cliente envía usuario y clave con HTTP Basic")
    void enviaCabeceraBasic() {
        servicio().iniciarSesion("medico.demo", "demo".toCharArray());

        // base64("medico.demo:demo")
        assertEquals("Basic bWVkaWNvLmRlbW86ZGVtbw==", cabeceraRecibida);
    }

    @Test
    @DisplayName("C3. Respuesta 401: devuelve null")
    void credencialesRechazadas() {
        codigo = 401;
        cuerpo = "Credenciales incorrectas";

        assertNull(servicio().iniciarSesion("medico.demo", "mal".toCharArray()));
    }

    @Test
    @DisplayName("C4. Respuesta 200 con cuerpo incompleto: devuelve null")
    void cuerpoIncompleto() {
        cuerpo = "identificador=medico.demo";

        assertNull(servicio().iniciarSesion("medico.demo", "demo".toCharArray()));
    }

    @Test
    @DisplayName("C5. Servidor apagado: devuelve null")
    void servidorApagado() {
        ServicioAutenticacionHttp servicio = servicio();
        servidorFalso.stop(0);

        assertNull(servicio.iniciarSesion("medico.demo", "demo".toCharArray()));
    }
}
