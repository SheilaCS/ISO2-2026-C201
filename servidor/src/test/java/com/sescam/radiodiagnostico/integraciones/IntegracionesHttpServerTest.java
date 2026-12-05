package com.sescam.radiodiagnostico.integraciones;

import com.sescam.radiodiagnostico.autenticacion.AutenticacionServiceImpl;
import com.sescam.radiodiagnostico.autenticacion.Rol;
import com.sescam.radiodiagnostico.roles.IRolesService;
import com.sescam.radiodiagnostico.roles.Permiso;
import com.sescam.radiodiagnostico.roles.RepositorioRolesEnMemoria;
import com.sescam.radiodiagnostico.roles.RolesServiceImpl;
import com.sescam.radiodiagnostico.seguridad.SeguridadServiceImpl;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CDU22 · Servidor HTTP de integraciones")
class IntegracionesHttpServerTest {

    private HttpServer servidor;
    private HttpClient cliente;
    private String base;

    private IntegracionesService servicio;
    private IRolesService roles;
    private SeguridadServiceImpl auditoria;

    @BeforeEach
    void preparar() throws Exception {
        servicio = new IntegracionesService();
        roles = new RolesServiceImpl(new RepositorioRolesEnMemoria());
        auditoria = new SeguridadServiceImpl(roles);

        servidor = IntegracionesHttpServer.crearServidor(
                0,
                servicio,
                new AutenticacionServiceImpl(),
                roles,
                auditoria);

        servidor.start();

        base = "http://127.0.0.1:"
                + servidor.getAddress().getPort()
                + "/integraciones";

        cliente = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    @AfterEach
    void detener() {
        if (servidor != null) {
            servidor.stop(0);
        }
    }

    @Test
    @DisplayName("El administrador guarda, consulta y cambia el estado")
    void flujoCompletoAdministrador() throws Exception {
        var guardado = enviar(
                "POST", "",
                formulario("SSO", "https://localhost/sso", true),
                "admin.demo", "demo");

        var consulta = enviar(
                "GET", "?sistema=SSO", null,
                "admin.demo", "demo");

        var estado = enviar(
                "POST", "/estado",
                "sistema=SSO&activa=false",
                "admin.demo", "demo");

        var listado = enviar(
                "GET", "", null,
                "admin.demo", "demo");

        assertAll(
                () -> assertEquals(200, guardado.statusCode()),
                () -> assertEquals(200, consulta.statusCode()),
                () -> assertTrue(consulta.body().contains("sistema=SSO")),
                () -> assertEquals(200, estado.statusCode()),
                () -> assertTrue(estado.body().contains("activa=false")),
                () -> assertEquals(200, listado.statusCode()),
                () -> assertTrue(listado.body().contains("activa=false")),
                () -> assertFalse(
                        servicio.consultar(SistemaExterno.SSO)
                                .orElseThrow().activa()),
                () -> assertEquals(2, auditoria.consultarLogs().size())
        );
    }

    @ParameterizedTest(name = "{0}, {2} → {3}")
    @CsvSource({
            "paciente.demo,       demo, GET,  403",
            "paciente.demo,       demo, POST, 403",
            "medico.demo,         demo, GET,  403",
            "medico.demo,         demo, POST, 403",
            "administrativo.demo, demo, GET,  403",
            "administrativo.demo, demo, POST, 403",
            "admin.demo,          mal,  GET,  401",
            "admin.demo,          mal,  POST, 401",
            "desconocido,         demo, GET,  401"
    })
    @DisplayName("Rechaza credenciales incorrectas y roles no autorizados")
    void rechazaAcceso(
            String usuario,
            String clave,
            String metodo,
            int esperado) throws Exception {

        var respuesta = enviar(
                metodo, "",
                metodo.equals("POST")
                        ? formulario("SSO", "https://localhost/sso", true)
                        : null,
                usuario, clave);

        assertAll(
                () -> assertEquals(esperado, respuesta.statusCode()),
                () -> assertTrue(servicio.listar().isEmpty()),
                () -> assertTrue(auditoria.consultarLogs().isEmpty())
        );
    }

    @Test
    @DisplayName("Sin credenciales devuelve 401 y solicita HTTP Basic")
    void rechazaSinCredenciales() throws Exception {
        var respuesta = enviar("GET", "", null, null, null);

        assertAll(
                () -> assertEquals(401, respuesta.statusCode()),
                () -> assertTrue(
                        respuesta.headers()
                                .firstValue("WWW-Authenticate")
                                .orElseThrow()
                                .startsWith("Basic"))
        );
    }

    @Test
    @DisplayName("Rechaza una cabecera Basic mal formada")
    void rechazaBasicIncorrecto() throws Exception {
        HttpRequest peticion = HttpRequest.newBuilder()
                .uri(URI.create(base))
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", "Basic %%%")
                .GET()
                .build();

        var respuesta = cliente.send(
                peticion, HttpResponse.BodyHandlers.ofString());

        assertEquals(401, respuesta.statusCode());
    }

    @Test
    @DisplayName("Rechaza al administrador si se retira el permiso")
    void rechazaSinPermiso() throws Exception {
        roles.retirarPermiso(
                Rol.ADMINISTRADOR, Permiso.CONFIGURAR_PARAMETROS);

        var respuesta = enviar(
                "POST", "",
                formulario("SSO", "https://localhost/sso", true),
                "admin.demo", "demo");

        assertAll(
                () -> assertEquals(403, respuesta.statusCode()),
                () -> assertTrue(servicio.listar().isEmpty())
        );
    }

    @Test
    @DisplayName("Conceder el permiso a un médico no lo convierte en administrador")
    void exigeTambienRolAdministrador() throws Exception {
        roles.concederPermiso(
                Rol.MEDICO, Permiso.CONFIGURAR_PARAMETROS);

        var respuesta = enviar(
                "GET", "", null,
                "medico.demo", "demo");

        assertEquals(403, respuesta.statusCode());
    }

    @ParameterizedTest(name = "{0} {1} → {2}")
    @CsvSource({
            "GET,    /inexistente,         404",
            "DELETE, /,                    405",
            "GET,    /estado,              405",
            "GET,    /comprobar,           405",
            "POST,   /auditoria,           405",
            "GET,    ?sistema=SSO,         404",
            "POST,   /estado,              409",
            "POST,   /comprobar,           404"
    })
    @DisplayName("Gestiona rutas, métodos y configuraciones inexistentes")
    void gestionaErroresHttp(
            String metodo,
            String ruta,
            int esperado) throws Exception {

        // "/" representa aquí la ruta base exacta.
        String sufijo = ruta.equals("/") ? "" : ruta;

        var respuesta = enviar(
                metodo, sufijo,
                metodo.equals("POST")
                        ? "sistema=SSO&activa=true" : null,
                "admin.demo", "demo");

        assertEquals(esperado, respuesta.statusCode());
    }

    @ParameterizedTest
    @CsvSource({
            "sistema=OTRO&url=https%3A%2F%2Flocalhost&activa=true",
            "sistema=SSO&url=incorrecta&activa=true",
            "sistema=SSO&url=https%3A%2F%2Flocalhost&activa=si",
            "sistema=SSO&activa=true",
            "sistema=SSO&sistema=HCE&activa=true",
            "sistema=%ZZ&activa=true"
    })
    @DisplayName("Rechaza formularios incorrectos sin guardar cambios")
    void rechazaFormularioIncorrecto(String cuerpo) throws Exception {
        var respuesta = enviar(
                "POST", "", cuerpo,
                "admin.demo", "demo");

        assertAll(
                () -> assertEquals(400, respuesta.statusCode()),
                () -> assertTrue(servicio.listar().isEmpty()),
                () -> assertTrue(auditoria.consultarLogs().isEmpty())
        );
    }

    @Test
    @DisplayName("Exige el formato de formulario")
    void rechazaFormatoIncorrecto() throws Exception {
        var respuesta = enviarConCabeceras(
                "POST", "", "{}",
                basic("admin.demo", "demo"),
                "application/json");

        assertEquals(415, respuesta.statusCode());
    }

    @Test
    @DisplayName("Rechaza cuerpos superiores al máximo")
    void rechazaCuerpoGrande() throws Exception {
        var respuesta = enviar(
                "POST", "", "a".repeat(16_385),
                "admin.demo", "demo");

        assertEquals(413, respuesta.statusCode());
    }

    @Test
    @DisplayName("No comprueba una integración desactivada")
    void rechazaComprobacionDesactivada() throws Exception {
        servicio.guardar(
                SistemaExterno.SSO, "http://localhost:1/sso", false);

        var respuesta = enviar(
                "POST", "/comprobar", "sistema=SSO",
                "admin.demo", "demo");

        assertEquals(409, respuesta.statusCode());
    }

    @Test
    @DisplayName("La auditoría registra el cambio sin incluir la dirección")
    void registraAuditoria() throws Exception {
        enviar(
                "POST", "",
                formulario("HCE", "https://localhost/ruta-privada", true),
                "admin.demo", "demo");

        var respuesta = enviar(
                "GET", "/auditoria", null,
                "admin.demo", "demo");

        String registros = String.join("\n", auditoria.consultarLogs());

        assertAll(
                () -> assertEquals(200, respuesta.statusCode()),
                () -> assertTrue(respuesta.body().contains("registro=")),
                () -> assertTrue(registros.contains("admin.demo")),
                () -> assertTrue(registros.contains("GUARDAR_INTEGRACION")),
                () -> assertTrue(registros.contains("HCE")),
                () -> assertFalse(registros.contains("ruta-privada")),
                () -> assertEquals(
                        "no-store",
                        respuesta.headers()
                                .firstValue("Cache-Control")
                                .orElseThrow())
        );
    }

    @Test
    @DisplayName("Consultar auditoría exige su permiso específico")
    void exigePermisoAuditoria() throws Exception {
        roles.retirarPermiso(
                Rol.ADMINISTRADOR, Permiso.CONSULTAR_AUDITORIA);

        var respuesta = enviar(
                "GET", "/auditoria", null,
                "admin.demo", "demo");

        assertEquals(403, respuesta.statusCode());
    }

    @Test
    @DisplayName("Un listado vacío devuelve 200 sin configuraciones")
    void listaVacia() throws Exception {
        var respuesta = enviar(
                "GET", "", null,
                "admin.demo", "demo");

        assertAll(
                () -> assertEquals(200, respuesta.statusCode()),
                () -> assertEquals("", respuesta.body())
        );
    }

    private HttpResponse<String> enviar(
            String metodo,
            String ruta,
            String cuerpo,
            String usuario,
            String clave) throws Exception {

        return enviarConCabeceras(
                metodo,
                ruta,
                cuerpo,
                usuario == null ? null : basic(usuario, clave),
                cuerpo == null ? null
                        : "application/x-www-form-urlencoded; charset=UTF-8");
    }

    private HttpResponse<String> enviarConCabeceras(
            String metodo,
            String ruta,
            String cuerpo,
            String autorizacion,
            String tipo) throws Exception {

        HttpRequest.Builder peticion = HttpRequest.newBuilder()
                .uri(URI.create(base + ruta))
                .timeout(Duration.ofSeconds(5));

        if (autorizacion != null) {
            peticion.header("Authorization", autorizacion);
        }

        if (tipo != null) {
            peticion.header("Content-Type", tipo);
        }

        peticion.method(
                metodo,
                cuerpo == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(
                                cuerpo, StandardCharsets.UTF_8));

        return cliente.send(
                peticion.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static String basic(String usuario, String clave) {
        return "Basic " + Base64.getEncoder().encodeToString(
                (usuario + ":" + clave).getBytes(StandardCharsets.UTF_8));
    }

    private static String formulario(
            String sistema, String url, boolean activa) {

        return "sistema=" + sistema
                + "&url=" + URLEncoder.encode(
                        url, StandardCharsets.UTF_8)
                + "&activa=" + activa;
    }
}