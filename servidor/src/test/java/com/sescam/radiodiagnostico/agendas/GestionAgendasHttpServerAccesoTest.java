package com.sescam.radiodiagnostico.agendas;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import com.sescam.radiodiagnostico.autenticacion.CredencialesServicio;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de acceso al servidor de agendas: 401 sin credenciales
 * validas y 403 si el rol no tiene permiso.
 */
public class GestionAgendasHttpServerAccesoTest {

    private HttpServer servidor;
    private HttpClient cliente;
    private String urlBase;

    @BeforeEach
    public void preparar() throws Exception {

        cliente = HttpClient.newHttpClient();
        servidor = GestionAgendasHttpServer.crearServidor(0);
        servidor.start();

        urlBase = "http://localhost:"
                + servidor.getAddress().getPort() + "/agendas";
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

    private String datosCrear() {
        return "idMedico=1&fecha=" + LocalDate.now().plusDays(3)
                + "&inicio=09:00&fin=14:00";
    }

    @Test
    @DisplayName("Rechazar con 401 las peticiones sin credenciales")
    public void testSinCredenciales() throws Exception {

        HttpResponse<String> consulta =
                enviar(null, "GET", "/consultar?idMedico=1", "");
        HttpResponse<String> crear =
                enviar(null, "POST", "/crear", datosCrear());

        assertAll(
                () -> assertEquals(401, consulta.statusCode()),
                () -> assertEquals("Credenciales incorrectas.",
                        consulta.body()),
                () -> assertTrue(consulta.headers()
                        .firstValue("WWW-Authenticate").isPresent()),
                () -> assertEquals(401, crear.statusCode())
        );
    }

    @Test
    @DisplayName("Rechazar con 401 las credenciales incorrectas")
    public void testCredencialesIncorrectas() throws Exception {

        assertAll(
                () -> assertEquals(401, enviar(
                        basic("administrativo.demo", "mal"), "GET",
                        "/consultar?idMedico=1", "").statusCode()),
                () -> assertEquals(401, enviar(
                        "Bearer abc", "GET",
                        "/consultar?idMedico=1", "").statusCode())
        );
    }

    @Test
    @DisplayName("El administrativo puede crear horarios y consultar agendas")
    public void testAdministrativoPuede() throws Exception {

        String administrativo = basic("administrativo.demo", "demo");

        HttpResponse<String> crear = enviar(
                administrativo, "POST", "/crear", datosCrear());
        HttpResponse<String> consulta = enviar(
                administrativo, "GET", "/consultar?idMedico=1", "");

        assertAll(
                () -> assertEquals(200, crear.statusCode()),
                () -> assertEquals(200, consulta.statusCode())
        );
    }

    @Test
    @DisplayName("El medico puede consultar pero no modificar agendas")
    public void testMedicoSoloConsulta() throws Exception {

        String medico = basic("medico.demo", "demo");

        assertAll(
                () -> assertEquals(200, enviar(medico, "GET",
                        "/consultar?idMedico=1", "").statusCode()),
                () -> assertEquals(403, enviar(medico, "POST",
                        "/crear", datosCrear()).statusCode())
        );
    }

    @Test
    @DisplayName("Rechazar con 403 a pacientes y administradores")
    public void testOtrosRolesRechazados() throws Exception {

        assertAll(
                () -> assertEquals(403, enviar(
                        basic("paciente.demo", "demo"), "GET",
                        "/consultar?idMedico=1", "").statusCode()),
                () -> assertEquals(403, enviar(
                        basic("admin.demo", "demo"), "GET",
                        "/consultar?idMedico=1", "").statusCode())
        );
    }
}
