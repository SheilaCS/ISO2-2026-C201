package com.sescam.radiodiagnostico.cliente.integraciones;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CDU22 · Cliente HTTP de integraciones")
class IntegracionesHttpClientTest {

    private HttpServer servidor;
    private IntegracionesHttpClient cliente;
    private String base;

    private final AtomicInteger codigo = new AtomicInteger(200);
    private final AtomicInteger peticiones = new AtomicInteger();

    private final AtomicReference<String> respuesta =
            new AtomicReference<>("");

    private final AtomicReference<String> metodo =
            new AtomicReference<>();

    private final AtomicReference<String> ruta =
            new AtomicReference<>();

    private final AtomicReference<String> query =
            new AtomicReference<>();

    private final AtomicReference<String> cuerpo =
            new AtomicReference<>();

    private final AtomicReference<String> autorizacion =
            new AtomicReference<>();

    private final AtomicReference<String> tipo =
            new AtomicReference<>();

    @BeforeEach
    void preparar() throws Exception {
        servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        servidor.createContext("/integraciones", intercambio -> {
            peticiones.incrementAndGet();

            metodo.set(intercambio.getRequestMethod());
            ruta.set(intercambio.getRequestURI().getPath());
            query.set(intercambio.getRequestURI().getRawQuery());

            autorizacion.set(
                    intercambio.getRequestHeaders()
                            .getFirst("Authorization"));

            tipo.set(
                    intercambio.getRequestHeaders()
                            .getFirst("Content-Type"));

            cuerpo.set(new String(
                    intercambio.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8));

            byte[] contenido = respuesta.get()
                    .getBytes(StandardCharsets.UTF_8);

            intercambio.getResponseHeaders().set(
                    "Content-Type", "text/plain; charset=UTF-8");

            if (contenido.length == 0) {
                intercambio.sendResponseHeaders(codigo.get(), -1);
            } else {
                intercambio.sendResponseHeaders(
                        codigo.get(), contenido.length);

                intercambio.getResponseBody().write(contenido);
            }

            intercambio.close();
        });

        servidor.start();

        base = "http://127.0.0.1:"
                + servidor.getAddress().getPort()
                + "/integraciones";

        cliente = new IntegracionesHttpClient(base);
        cliente.setCredenciales("admin.demo", "demo".toCharArray());
    }

    @AfterEach
    void detener() {
        cliente.limpiarCredenciales();

        if (servidor != null) {
            servidor.stop(0);
        }
    }

    @Test
    @DisplayName("Lista configuraciones mediante GET")
    void listaConfiguraciones() throws Exception {
        String esperado =
                "sistema=SSO&url=https%3A%2F%2Flocalhost&activa=true";

        respuesta.set(esperado);

        String resultado = cliente.listar();

        assertAll(
                () -> assertEquals(esperado, resultado),
                () -> assertEquals("GET", metodo.get()),
                () -> assertEquals("/integraciones", ruta.get()),
                () -> assertNull(query.get()),
                () -> assertEquals("", cuerpo.get()),
                () -> assertEquals(basic("admin.demo", "demo"),
                        autorizacion.get())
        );
    }

    @Test
    @DisplayName("Consulta el sistema seleccionado")
    void consultaSistema() throws Exception {
        cliente.consultar("HCE");

        assertAll(
                () -> assertEquals("GET", metodo.get()),
                () -> assertEquals("sistema=HCE", query.get())
        );
    }

    @Test
    @DisplayName("Guarda el formulario conservando los caracteres especiales")
    void guardaConfiguracion() throws Exception {
        String direccion = "https://localhost/ruta con ñ";

        cliente.guardar("HCE", direccion, true);

        Map<String, String> datos =
                IntegracionesHttpClient.parsearLinea(cuerpo.get());

        assertAll(
                () -> assertEquals("POST", metodo.get()),
                () -> assertEquals("/integraciones", ruta.get()),
                () -> assertTrue(tipo.get().startsWith(
                        "application/x-www-form-urlencoded")),
                () -> assertEquals("HCE", datos.get("sistema")),
                () -> assertEquals(direccion, datos.get("url")),
                () -> assertEquals("true", datos.get("activa"))
        );
    }

    @Test
    @DisplayName("Envía el cambio de estado")
    void cambiaEstado() throws Exception {
        cliente.cambiarEstado("ADMISION", false);

        Map<String, String> datos =
                IntegracionesHttpClient.parsearLinea(cuerpo.get());

        assertAll(
                () -> assertEquals("POST", metodo.get()),
                () -> assertEquals("/integraciones/estado", ruta.get()),
                () -> assertEquals("ADMISION", datos.get("sistema")),
                () -> assertEquals("false", datos.get("activa"))
        );
    }

    @Test
    @DisplayName("Solicita la comprobación de disponibilidad")
    void compruebaDisponibilidad() throws Exception {
        respuesta.set(
                "disponible=true&codigoHttp=200&mensaje=Correcto");

        String resultado = cliente.comprobar("RIS_PACS");

        assertAll(
                () -> assertEquals("POST", metodo.get()),
                () -> assertEquals(
                        "/integraciones/comprobar", ruta.get()),
                () -> assertEquals(
                        "RIS_PACS",
                        IntegracionesHttpClient.parsearLinea(
                                cuerpo.get()).get("sistema")),
                () -> assertEquals(respuesta.get(), resultado)
        );
    }

    @Test
    @DisplayName("Consulta la auditoría mediante GET")
    void consultaAuditoria() throws Exception {
        respuesta.set("registro=Configuracion+guardada");

        String resultado = cliente.consultarAuditoria();

        assertAll(
                () -> assertEquals("GET", metodo.get()),
                () -> assertEquals(
                        "/integraciones/auditoria", ruta.get()),
                () -> assertEquals(respuesta.get(), resultado)
        );
    }

    @Test
    @DisplayName("Interpreta correctamente un listado vacío")
    void aceptaListadoVacio() throws Exception {
        assertEquals("", cliente.listar());
    }

    @ParameterizedTest(name = "HTTP {0}")
    @CsvSource({
            "400, Los datos enviados no son válidos.",
            "401, Usuario o contraseña incorrectos.",
            "403, No tienes permiso para realizar esta operación.",
            "404, La configuración o la ruta no existe.",
            "405, La operación no está permitida.",
            "409, La configuración no permite realizar la operación.",
            "413, La petición es demasiado grande.",
            "415, El formato de la petición no es válido.",
            "500, Se ha producido un error interno en el servidor.",
            "503, No se ha podido completar la operación."
    })
    @DisplayName("Traduce los errores HTTP")
    void interpretaErrores(int estado, String mensaje) {
        codigo.set(estado);
        respuesta.set("");

        IOException error = assertThrows(
                IOException.class, () -> cliente.listar());

        assertEquals(
                "Error " + estado + ": " + mensaje,
                error.getMessage());
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 409})
    @DisplayName("Conserva los mensajes controlados de validación")
    void conservaDetalleValidacion(int estado) {
        codigo.set(estado);
        respuesta.set("error=El+sistema+es+obligatorio.");

        IOException error = assertThrows(
                IOException.class, () -> cliente.listar());

        assertEquals(
                "Error " + estado + ": El sistema es obligatorio.",
                error.getMessage());
    }

    @Test
    @DisplayName("Una respuesta de error mal formada no oculta el código HTTP")
    void gestionaErrorMalFormado() {
        codigo.set(400);
        respuesta.set("error=%ZZ");

        IOException error = assertThrows(
                IOException.class, () -> cliente.listar());

        assertEquals(
                "Error 400: Los datos enviados no son válidos.",
                error.getMessage());
    }

    @Test
    @DisplayName("Limpiar las credenciales impide enviar otra petición")
    void limpiaCredenciales() {
        cliente.limpiarCredenciales();

        assertThrows(IllegalStateException.class,
                () -> cliente.listar());

        assertEquals(0, peticiones.get());
    }

    @Test
    @DisplayName("Una credencial incorrecta elimina la autorización anterior")
    void invalidaCredencialesAnteriores() {
        assertThrows(IllegalArgumentException.class,
                () -> cliente.setCredenciales(
                        "", "demo".toCharArray()));

        assertThrows(IllegalStateException.class,
                () -> cliente.listar());

        assertEquals(0, peticiones.get());
    }

    @Test
    @DisplayName("Preparar credenciales no modifica la contraseña recibida")
    void conservaClaveRecibida() {
        char[] clave = "demo".toCharArray();

        cliente.setCredenciales("admin.demo", clave);

        assertArrayEquals("demo".toCharArray(), clave);
    }

    @Test
    @DisplayName("Codifica las credenciales y elimina espacios del usuario")
    void preparaCredenciales() throws Exception {
        cliente.setCredenciales(
                "  admin.demo  ", "demo".toCharArray());

        cliente.listar();

        assertEquals(
                basic("admin.demo", "demo"), autorizacion.get());
    }

    @Test
    @DisplayName("Rechaza usuario nulo, vacío, con dos puntos o contraseña ausente")
    void rechazaCredencialesInvalidas() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.setCredenciales(
                                null, "demo".toCharArray())),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.setCredenciales(
                                " ", "demo".toCharArray())),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.setCredenciales(
                                "admin:demo", "demo".toCharArray())),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.setCredenciales(
                                "admin.demo", null)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.setCredenciales(
                                "admin.demo", new char[0]))
        );
    }

    @Test
    @DisplayName("Rechaza operaciones con datos obligatorios ausentes")
    void rechazaDatosAusentes() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.consultar(null)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.guardar(
                                "", "https://localhost", true)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.guardar("SSO", " ", true)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.cambiarEstado("", true)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> cliente.comprobar(null))
        );

        assertEquals(0, peticiones.get());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "ftp://localhost/integraciones",
            "http:///integraciones",
            "http://usuario:clave@localhost/integraciones",
            "http://localhost/integraciones?dato=1",
            "http://localhost/integraciones#fragmento",
            "http://localhost:0/integraciones",
            "http://localhost:65536/integraciones"
    })
    @DisplayName("Rechaza direcciones base incorrectas")
    void rechazaDireccionBase(String direccion) {
        assertThrows(IllegalArgumentException.class,
                () -> new IntegracionesHttpClient(direccion));
    }

    @Test
    @DisplayName("Rechaza una dirección base nula")
    void rechazaDireccionBaseNula() {
        assertThrows(IllegalArgumentException.class,
                () -> new IntegracionesHttpClient(null));
    }

    @Test
    @DisplayName("Acepta una dirección base con barra final")
    void aceptaBarraFinal() throws Exception {
        IntegracionesHttpClient otro =
                new IntegracionesHttpClient(base + "/");

        try {
            otro.setCredenciales(
                    "admin.demo", "demo".toCharArray());

            otro.listar();

            assertEquals("/integraciones", ruta.get());
        } finally {
            otro.limpiarCredenciales();
        }
    }

    @Test
    @DisplayName("Interpreta formularios UTF-8 y valores vacíos")
    void interpretaFormulario() {
        Map<String, String> datos =
                IntegracionesHttpClient.parsearLinea(
                        "mensaje=Configuraci%C3%B3n+correcta&vacio=");

        assertAll(
                () -> assertEquals(
                        "Configuración correcta", datos.get("mensaje")),
                () -> assertEquals("", datos.get("vacio")),
                () -> assertTrue(
                        IntegracionesHttpClient.parsearLinea(null).isEmpty()),
                () -> assertTrue(
                        IntegracionesHttpClient.parsearLinea("").isEmpty())
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "sinSeparador",
            "sistema=SSO&sistema=HCE",
            "mensaje=%ZZ"
    })
    @DisplayName("Rechaza respuestas mal formadas o con campos repetidos")
    void rechazaRespuestaIncorrecta(String linea) {
        assertThrows(IllegalArgumentException.class,
                () -> IntegracionesHttpClient.parsearLinea(linea));
    }

    @Test
    @DisplayName("Una conexión rechazada produce IOException")
    void gestionaServidorDetenido() {
        servidor.stop(0);
        servidor = null;

        assertThrows(IOException.class,
                () -> cliente.listar());
    }

    private static String basic(String usuario, String clave) {
        return "Basic " + Base64.getEncoder().encodeToString(
                (usuario + ":" + clave).getBytes(StandardCharsets.UTF_8));
    }
}