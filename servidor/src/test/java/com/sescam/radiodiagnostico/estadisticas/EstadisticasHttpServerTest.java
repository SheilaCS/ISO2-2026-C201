package com.sescam.radiodiagnostico.estadisticas;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.sescam.radiodiagnostico.autenticacion.AutenticacionServiceImpl;
import com.sescam.radiodiagnostico.roles.RepositorioRolesEnMemoria;
import com.sescam.radiodiagnostico.roles.RolesServiceImpl;
import com.sun.net.httpserver.HttpServer;

@DisplayName("CDU19 · Servidor HTTP de estadísticas del médico")
class EstadisticasHttpServerTest {

    /** Servicio de mentira: apunta con qué datos le llaman y devuelve un resultado fijo. */
    private static class ServicioFalso implements IEstadisticasService {
        boolean llamado;
        String autorizacion;
        LocalDate desde;
        LocalDate hasta;
        RuntimeException fallo;

        @Override
        public EstadisticasMedico calcular(String autorizacion, LocalDate desde, LocalDate hasta) {
            llamado = true;
            this.autorizacion = autorizacion;
            this.desde = desde;
            this.hasta = hasta;
            if (fallo != null) {
                throw fallo;
            }
            return new EstadisticasMedico(2, Map.of("RM", 2), Map.of("URGENTE", 2),
                    2, 1, 0, 0, 3.0, 5.0);
        }
    }

    private ServicioFalso servicio;
    private HttpServer servidor;
    private String base;
    private final HttpClient cliente = HttpClient.newHttpClient();

    @BeforeEach
    void preparar() throws Exception {
        servicio = new ServicioFalso();
        servidor = HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        // Autenticación (CDU1) y roles (CDU10) reales, con los usuarios de demostración
        servidor.createContext("/estadisticas", new EstadisticasHttpServer(servicio,
                new AutenticacionServiceImpl(),
                new RolesServiceImpl(new RepositorioRolesEnMemoria())));
        servidor.start();
        base = "http://127.0.0.1:" + servidor.getAddress().getPort();
    }

    @AfterEach
    void cerrar() {
        servidor.stop(0);
    }

    private static String basic(String usuario, String clave) {
        return "Basic " + Base64.getEncoder().encodeToString(
                (usuario + ":" + clave).getBytes(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> get(String ruta, String autorizacion) throws Exception {
        HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create(base + ruta)).GET();
        if (autorizacion != null) {
            peticion.header("Authorization", autorizacion);
        }
        return cliente.send(peticion.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    @DisplayName("El servidor responde que está funcionando")
    void servidorActivo() throws Exception {
        HttpResponse<String> r = get("/estadisticas", null);

        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("funcionando"));
    }

    @Test
    @DisplayName("El médico consulta sus estadísticas y se reenvían sus credenciales")
    void medicoConsulta() throws Exception {
        String auth = basic("medico.demo", "demo");

        HttpResponse<String> r = get("/estadisticas/medico", auth);

        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("Solicitudes: 2"));
        assertTrue(r.body().contains("Adherencia: 50.0 %"));
        assertEquals(auth, servicio.autorizacion);
        assertNull(servicio.desde);
        assertNull(servicio.hasta);
    }

    @Test
    @DisplayName("Las fechas del periodo llegan al servicio; una fecha vacía es sin límite")
    void periodo() throws Exception {
        HttpResponse<String> r = get("/estadisticas/medico?desde=2026-12-01&hasta=",
                basic("medico.demo", "demo"));

        assertEquals(200, r.statusCode());
        assertEquals(LocalDate.of(2026, 12, 1), servicio.desde);
        assertNull(servicio.hasta);
    }

    @ParameterizedTest
    @DisplayName("Una fecha con formato incorrecto devuelve 400 sin calcular nada")
    @ValueSource(strings = {"desde=01/12/2026", "hasta=2026-13-01", "desde=abc"})
    void fechaIncorrecta(String query) throws Exception {
        HttpResponse<String> r = get("/estadisticas/medico?" + query,
                basic("medico.demo", "demo"));

        assertEquals(400, r.statusCode());
        assertFalse(servicio.llamado);
    }

    @Test
    @DisplayName("Un periodo invertido devuelve 400 con el mensaje del servicio")
    void periodoInvertido() throws Exception {
        servicio.fallo = new IllegalArgumentException("La fecha inicial no puede ser posterior");

        HttpResponse<String> r = get("/estadisticas/medico?desde=2026-12-10&hasta=2026-12-01",
                basic("medico.demo", "demo"));

        assertEquals(400, r.statusCode());
        assertTrue(r.body().contains("posterior"));
    }

    @Test
    @DisplayName("Si un servidor de origen no responde devuelve 503")
    void origenNoDisponible() throws Exception {
        servicio.fallo = new IllegalStateException("Servidor de citas no disponible");

        HttpResponse<String> r = get("/estadisticas/medico", basic("medico.demo", "demo"));

        assertEquals(503, r.statusCode());
        assertTrue(r.body().contains("citas"));
    }

    @Test
    @DisplayName("Un fallo interno devuelve 500 sin mostrar detalles")
    void errorInterno() throws Exception {
        servicio.fallo = new NullPointerException("detalle secreto");

        HttpResponse<String> r = get("/estadisticas/medico", basic("medico.demo", "demo"));

        assertEquals(500, r.statusCode());
        assertFalse(r.body().contains("secreto"));
    }

    @ParameterizedTest
    @DisplayName("Sin credenciales válidas devuelve 401 sin calcular nada")
    @ValueSource(strings = {
        "-",                                  // sin cabecera
        "Bearer abc",                         // no es Basic
        "Basic %%%",                          // Base64 incorrecto
        "Basic bWVkaWNv",                     // "medico", sin dos puntos
        "Basic bWVkaWNvLmRlbW86bWFsYQ=="      // "medico.demo:mala", contraseña incorrecta
    })
    void sinCredenciales(String cabecera) throws Exception {
        HttpResponse<String> r = get("/estadisticas/medico",
                cabecera.equals("-") ? null : cabecera);

        assertEquals(401, r.statusCode());
        assertFalse(servicio.llamado);
    }

    @ParameterizedTest
    @DisplayName("Los roles que no son médico reciben 403 sin calcular nada")
    @ValueSource(strings = {"paciente.demo", "administrativo.demo", "admin.demo"})
    void rolSinPermiso(String usuario) throws Exception {
        HttpResponse<String> r = get("/estadisticas/medico", basic(usuario, "demo"));

        assertEquals(403, r.statusCode());
        assertFalse(servicio.llamado);
    }

    @Test
    @DisplayName("Las rutas y métodos desconocidos devuelven 404")
    void rutaDesconocida() throws Exception {
        assertEquals(404, get("/estadisticas/otra", basic("medico.demo", "demo")).statusCode());

        HttpRequest post = HttpRequest.newBuilder(URI.create(base + "/estadisticas/medico"))
                .header("Authorization", basic("medico.demo", "demo"))
                .POST(HttpRequest.BodyPublishers.noBody()).build();
        assertEquals(404, cliente.send(post, HttpResponse.BodyHandlers.ofString()).statusCode());
        assertFalse(servicio.llamado);
    }

    @Test
    @DisplayName("Se puede crear el servidor real en un puerto libre")
    void crearServidor() throws Exception {
        HttpServer real = EstadisticasHttpServer.crearServidor(0);
        assertNotNull(real);
        real.stop(0);
    }
}