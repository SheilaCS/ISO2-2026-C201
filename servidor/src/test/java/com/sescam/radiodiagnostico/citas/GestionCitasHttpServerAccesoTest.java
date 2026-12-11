package com.sescam.radiodiagnostico.citas;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;

import com.sescam.radiodiagnostico.autenticacion.CredencialesServicio;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de acceso al servidor de citas: 401 sin credenciales validas
 * y 403 si el rol no tiene permiso.
 */
public class GestionCitasHttpServerAccesoTest {

    private HttpServer servidor;
    private HttpClient cliente;
    private String urlBase;

    @BeforeEach
    public void preparar() throws Exception {

        cliente = HttpClient.newHttpClient();
        servidor = GestionCitasHttpServer.crearServidor(0);
        servidor.start();

        urlBase = "http://127.0.0.1:"
                + servidor.getAddress().getPort() + "/citas";
    }

    @AfterEach
    public void finalizar() {

        if (servidor != null) {
            servidor.stop(0);
        }
    }

    private static String basic(String usuario, String clave) {
        return CredencialesServicio.cabecera(usuario, clave);
    }

    private HttpResponse<String> enviar(
            String credenciales, String metodo, String ruta,
            String datos) throws Exception {

        HttpRequest.Builder peticion = HttpRequest.newBuilder()
                .uri(URI.create(urlBase + ruta));

        if (credenciales != null) {
            peticion.header("Authorization", credenciales);
        }

        if (metodo.equals("POST")) {
            peticion.header("Content-Type",
                    "application/x-www-form-urlencoded");
            peticion.POST(HttpRequest.BodyPublishers.ofString(
                    datos, StandardCharsets.UTF_8));
        } else {
            peticion.GET();
        }

        return cliente.send(peticion.build(),
                HttpResponse.BodyHandlers.ofString(
                        StandardCharsets.UTF_8));
    }

    private String datosAsignar() {
        return "solicitud=1&paciente=1&fecha="
                + LocalDate.now().plusDays(5) + "&hora=10:00";
    }

    @Test
    @DisplayName("Rechazar con 401 las peticiones sin credenciales")
    public void testSinCredenciales() throws Exception {

        HttpResponse<String> consulta =
                enviar(null, "GET", "/consultar?id=1", "");
        HttpResponse<String> asignar =
                enviar(null, "POST", "/asignar", datosAsignar());

        assertAll(
                () -> assertEquals(401, consulta.statusCode()),
                () -> assertEquals("Credenciales incorrectas.",
                        consulta.body()),
                () -> assertTrue(consulta.headers()
                        .firstValue("WWW-Authenticate").isPresent()),
                () -> assertEquals(401, asignar.statusCode())
        );
    }

    @Test
    @DisplayName("Rechazar con 401 las credenciales incorrectas")
    public void testCredencialesIncorrectas() throws Exception {

        assertAll(
                () -> assertEquals(401, enviar(
                        basic("administrativo.demo", "mal"), "GET",
                        "/consultar?id=1", "").statusCode()),
                () -> assertEquals(401, enviar(
                        basic("desconocido", "demo"), "GET",
                        "/consultar?id=1", "").statusCode()),
                () -> assertEquals(401, enviar(
                        "Bearer abc", "GET",
                        "/consultar?id=1", "").statusCode()),
                () -> assertEquals(401, enviar(
                        "Basic %%%", "GET",
                        "/consultar?id=1", "").statusCode()),
                () -> assertEquals(401, enviar(
                        "Basic " + Base64.getEncoder().encodeToString(
                                "sinseparador".getBytes(
                                        StandardCharsets.UTF_8)),
                        "GET", "/consultar?id=1", "").statusCode())
        );
    }

    @Test
    @DisplayName("El administrativo puede asignar y consultar citas")
    public void testAdministrativoPuede() throws Exception {

        String administrativo = basic("administrativo.demo", "demo");

        HttpResponse<String> asignar = enviar(
                administrativo, "POST", "/asignar", datosAsignar());
        HttpResponse<String> consulta = enviar(
                administrativo, "GET", "/consultar?id=1", "");

        assertAll(
                () -> assertEquals(200, asignar.statusCode()),
                () -> assertEquals(200, consulta.statusCode())
        );
    }

    @Test
    @DisplayName("El medico puede consultar pero no modificar citas")
    public void testMedicoSoloConsulta() throws Exception {

        String medico = basic("medico.demo", "demo");

        assertAll(
                () -> assertEquals(200, enviar(medico, "GET",
                        "/consultar?id=1", "").statusCode()),
                () -> assertEquals(200, enviar(medico, "GET",
                        "/paciente?paciente=1", "").statusCode()),
                () -> assertEquals(403, enviar(medico, "POST",
                        "/asignar", datosAsignar()).statusCode()),
                () -> assertEquals(403, enviar(medico, "POST",
                        "/cancelar", "id=1").statusCode())
        );
    }

    @Test
    @DisplayName("Rechazar con 403 a pacientes y administradores")
    public void testOtrosRolesRechazados() throws Exception {

        assertAll(
                () -> assertEquals(403, enviar(
                        basic("paciente.demo", "demo"), "GET",
                        "/consultar?id=1", "").statusCode()),
                () -> assertEquals(403, enviar(
                        basic("paciente.demo", "demo"), "POST",
                        "/asignar", datosAsignar()).statusCode()),
                () -> assertEquals(403, enviar(
                        basic("admin.demo", "demo"), "GET",
                        "/consultar?id=1", "").statusCode())
        );
    }

    @Test
    @DisplayName("La cuenta de servicio por defecto es el administrativo de demostracion")
    public void testCuentaDeServicio() throws Exception {

        assertEquals(basic("administrativo.demo", "demo"),
                CredencialesServicio.cabecera());

        assertEquals(200, enviar(CredencialesServicio.cabecera(), "GET",
                "/consultar?id=1", "").statusCode());
    }

    @Test
    @DisplayName("Cambiar la cuenta de servicio con las propiedades del sistema")
    public void testCuentaDeServicioConfigurable() {

        String usuarioAnterior = System.getProperty("servicio.usuario");
        String claveAnterior = System.getProperty("servicio.clave");

        System.setProperty("servicio.usuario", "otro.usuario");
        System.setProperty("servicio.clave", "otra");

        try {
            assertEquals(basic("otro.usuario", "otra"),
                    CredencialesServicio.cabecera());

        } finally {

            if (usuarioAnterior == null) {
                System.clearProperty("servicio.usuario");
            } else {
                System.setProperty("servicio.usuario", usuarioAnterior);
            }

            if (claveAnterior == null) {
                System.clearProperty("servicio.clave");
            } else {
                System.setProperty("servicio.clave", claveAnterior);
            }
        }
    }
}
