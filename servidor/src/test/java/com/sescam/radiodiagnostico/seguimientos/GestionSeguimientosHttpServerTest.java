package com.sescam.radiodiagnostico.seguimientos;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import com.sescam.radiodiagnostico.autenticacion.AutenticacionServiceImpl;
import com.sescam.radiodiagnostico.roles.RepositorioRolesEnMemoria;
import com.sescam.radiodiagnostico.roles.RolesServiceImpl;
import com.sescam.radiodiagnostico.seguimientos.SeguimientosException.Codigo;
import com.sescam.radiodiagnostico.solicitudes.SolicitudHttpHandler;
import com.sun.net.httpserver.HttpServer;

/**
 * Pruebas del servidor HTTP arrancado en un puerto libre, con la
 * autenticación y los roles reales y un generador de solicitudes falso.
 */
@DisplayName("CDU16 · Servidor · GestionSeguimientosHttpServer")
class GestionSeguimientosHttpServerTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);
    private static final String FORMULARIO = "idPaciente=5&tipoPrueba=TAC%20de%20t%C3%B3rax"
            + "&indicacionClinica=Control%20de%20n%C3%B3dulo&prioridad=ORDINARIO"
            + "&fechaPrimeraRevision=2027-01-15&mesesEntreRevisiones=6&numeroRevisiones=4";

    private final HttpClient http = HttpClient.newHttpClient();
    private HttpServer servidor;
    private HttpServer solicitudes;
    private RepositorioSeguimientosEnMemoria repositorio;
    private GeneradorFalso generador;

    @BeforeEach
    void setUp() throws IOException {
        repositorio = new RepositorioSeguimientosEnMemoria();
        generador = new GeneradorFalso();
        Clock reloj = Clock.fixed(HOY.atStartOfDay(ZoneId.of("Europe/Madrid")).toInstant(),
                ZoneId.of("Europe/Madrid"));
        servidor = GestionSeguimientosHttpServer.crearServidor(0,
                new SeguimientosServiceImpl(repositorio, generador, reloj),
                new AutenticacionServiceImpl(),
                new RolesServiceImpl(new RepositorioRolesEnMemoria()));
        servidor.start();
    }

    @AfterEach
    void tearDown() {
        servidor.stop(0);
        if (solicitudes != null) {
            solicitudes.stop(0);
        }
    }

    private static String basic(String usuario, String clave) {
        return "Basic " + Base64.getEncoder().encodeToString(
                (usuario + ":" + clave).getBytes(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> enviar(HttpServer destino, String metodo, String ruta,
            String autorizacion, String cuerpo, String tipo) throws Exception {
        HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create(
                "http://127.0.0.1:" + destino.getAddress().getPort() + ruta))
                .method(metodo, cuerpo == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(cuerpo, StandardCharsets.UTF_8));
        if (autorizacion != null) {
            peticion.header("Authorization", autorizacion);
        }
        if (tipo != null) {
            peticion.header("Content-Type", tipo);
        }
        return http.send(peticion.build(), HttpResponse.BodyHandlers.ofString(
                StandardCharsets.UTF_8));
    }

    private HttpResponse<String> medico(String metodo, String ruta, String cuerpo)
            throws Exception {
        return enviar(servidor, metodo, ruta, basic("medico.demo", "demo"), cuerpo,
                cuerpo == null ? null : "application/x-www-form-urlencoded; charset=UTF-8");
    }

    private HttpResponse<String> prescribir() throws Exception {
        return medico("POST", "/seguimientos", FORMULARIO);
    }

    @Test
    @DisplayName("H1. El médico prescribe un seguimiento y se generan sus solicitudes")
    void prescribirSeguimiento() throws Exception {
        HttpResponse<String> r = prescribir();

        assertAll(
                () -> assertEquals(201, r.statusCode()),
                () -> assertTrue(r.body().startsWith("Seguimiento 1 prescrito.")),
                () -> assertTrue(r.body().contains("Solicitudes generadas: 4 de 4.")),
                () -> assertTrue(r.body().contains("Tipo de prueba: TAC de tórax")),
                () -> assertTrue(r.body().contains("Periodicidad: cada 6 meses")),
                () -> assertTrue(r.body().contains("- Revisión 2: 2027-07-15 | solicitud 2")),
                () -> assertEquals(basic("medico.demo", "demo"),
                        generador.llamadas.get(0).autorizacion(),
                        "las credenciales del médico se reenvían al CDU2"),
                () -> assertTrue(r.headers().firstValue("Content-Type").orElse("")
                        .startsWith("text/plain")));
    }

    @Test
    @DisplayName("H2. Consulta un seguimiento y los seguimientos de un paciente")
    void consultarYListar() throws Exception {
        prescribir();

        HttpResponse<String> uno = medico("GET", "/seguimientos?id=1", null);
        HttpResponse<String> paciente = medico("GET", "/seguimientos?paciente=5", null);
        HttpResponse<String> vacio = medico("GET", "/seguimientos?paciente=8", null);

        assertAll(
                () -> assertEquals(200, uno.statusCode()),
                () -> assertTrue(uno.body().startsWith("Seguimiento 1\nPaciente: 5")),
                () -> assertEquals(200, paciente.statusCode()),
                () -> assertTrue(paciente.body().startsWith("Seguimientos del paciente 5: 1")),
                () -> assertEquals(200, vacio.statusCode()),
                () -> assertEquals("El paciente 8 no tiene seguimientos.", vacio.body()));
    }

    @Test
    @DisplayName("H3. Con el CDU2 caído se guarda y después se generan las pendientes")
    void generarPendientes() throws Exception {
        generador.fallar(Codigo.SERVICIO_NO_DISPONIBLE);
        HttpResponse<String> prescrito = prescribir();
        HttpResponse<String> caido = medico("POST", "/seguimientos/1/generar", null);
        generador.recuperar();
        HttpResponse<String> generado = medico("POST", "/seguimientos/1/generar", null);
        HttpResponse<String> repetido = medico("POST", "/seguimientos/1/generar", null);

        assertAll(
                () -> assertEquals(201, prescrito.statusCode()),
                () -> assertTrue(prescrito.body().contains("Solicitudes generadas: 0 de 4.")),
                () -> assertTrue(prescrito.body().contains("pendiente de generar la solicitud")),
                () -> assertEquals(503, caido.statusCode()),
                () -> assertEquals(200, generado.statusCode()),
                () -> assertTrue(generado.body().startsWith("Solicitudes generadas: 4 de 4.")),
                () -> assertEquals(409, repetido.statusCode()),
                () -> assertTrue(repetido.body().contains("no tiene revisiones pendientes")));
    }

    @Test
    @DisplayName("H4. Rechaza un segundo seguimiento activo de la misma prueba (409)")
    void seguimientoDuplicado() throws Exception {
        prescribir();

        HttpResponse<String> r = prescribir();

        assertAll(
                () -> assertEquals(409, r.statusCode()),
                () -> assertTrue(r.body().contains("ya tiene un seguimiento activo")),
                () -> assertEquals(1, repositorio.buscarPorPaciente(5).size()));
    }

    @ParameterizedTest(name = "H5. {0} {1} -> {3}")
    @CsvSource(delimiter = '|', value = {
        "POST | /seguimientos         | idPaciente=0&tipoPrueba=TAC | 400",
        "POST | /seguimientos         | idPaciente                  | 400",
        "GET  | /seguimientos         |                             | 400",
        "GET  | /seguimientos?id=abc  |                             | 400",
        "GET  | /seguimientos?id=0    |                             | 400",
        "GET  | /seguimientos?paciente=-1 |                         | 400",
        "POST | /seguimientos/abc/generar |                         | 400",
        "GET  | /seguimientos?id=99   |                             | 404",
        "POST | /seguimientos/99/generar  |                         | 404",
        "GET  | /seguimientos/1/otra  |                             | 404",
        "DELETE | /seguimientos       |                             | 404"
    })
    void datosIncorrectosYRutas(String metodo, String ruta, String cuerpo, int codigo)
            throws Exception {
        HttpResponse<String> r = medico(metodo, ruta, cuerpo);

        assertAll(
                () -> assertEquals(codigo, r.statusCode()),
                () -> assertTrue(generador.llamadas.isEmpty()));
    }

    @Test
    @DisplayName("H6. Prescribir sin formulario (sin Content-Type) devuelve 400")
    void sinFormulario() throws Exception {
        HttpResponse<String> r = enviar(servidor, "POST", "/seguimientos",
                basic("medico.demo", "demo"), FORMULARIO, null);

        assertAll(
                () -> assertEquals(400, r.statusCode()),
                () -> assertTrue(repositorio.buscarPorPaciente(5).isEmpty()));
    }

    @ParameterizedTest(name = "H7. Credenciales no válidas: {0}")
    @CsvSource(delimiter = '|', value = {
        "sin cabecera        | ",
        "clave incorrecta    | Basic bWVkaWNvLmRlbW86bWFs",
        "esquema Bearer      | Bearer abc",
        "Base64 no válido    | Basic %%%",
        "sin separador       | Basic bWVkaWNvLmRlbW8="
    })
    void credencialesNoValidas(String caso, String cabecera) throws Exception {
        HttpResponse<String> r = enviar(servidor, "POST", "/seguimientos", cabecera,
                FORMULARIO, "application/x-www-form-urlencoded");

        assertAll(
                () -> assertEquals(401, r.statusCode(), caso),
                () -> assertTrue(r.headers().firstValue("WWW-Authenticate").isPresent()),
                () -> assertTrue(repositorio.buscarPorPaciente(5).isEmpty()));
    }

    static Stream<Arguments> accesosNoAutorizados() {
        List<String> usuarios = List.of("paciente.demo", "administrativo.demo", "admin.demo");
        List<String[]> operaciones = List.of(
                new String[] {"POST", "/seguimientos", FORMULARIO},
                new String[] {"GET", "/seguimientos?id=1", null},
                new String[] {"GET", "/seguimientos?paciente=5", null},
                new String[] {"POST", "/seguimientos/1/generar", null});
        return usuarios.stream().flatMap(usuario -> operaciones.stream()
                .map(o -> Arguments.of(usuario, o[0], o[1], o[2])));
    }

    @ParameterizedTest(name = "H8. {0} sin SOLICITAR_PRUEBAS: {1} {2} -> 403")
    @MethodSource("accesosNoAutorizados")
    void accesoNoAutorizado(String usuario, String metodo, String ruta, String cuerpo)
            throws Exception {
        generador.fallar(Codigo.SERVICIO_NO_DISPONIBLE);
        prescribir();
        generador.recuperar();
        int llamadas = generador.llamadas.size();

        HttpResponse<String> r = enviar(servidor, metodo, ruta, basic(usuario, "demo"),
                cuerpo, cuerpo == null ? null : "application/x-www-form-urlencoded");

        assertAll(
                () -> assertEquals(403, r.statusCode()),
                () -> assertEquals(1, repositorio.buscarPorPaciente(5).size()),
                () -> assertEquals(4, repositorio.buscar(1).orElseThrow().revisionesPendientes()),
                () -> assertEquals(llamadas, generador.llamadas.size()));
    }

    @Test
    @DisplayName("H9. Un error inesperado del servicio devuelve 500")
    void errorInterno() throws Exception {
        servidor.stop(0);
        ISeguimientosService roto = new ISeguimientosService() {
            @Override
            public Seguimiento prescribir(String m, String a, Prescripcion d) {
                throw new IllegalStateException("fallo");
            }

            @Override
            public Seguimiento consultar(int id) {
                throw new IllegalStateException("fallo");
            }

            @Override
            public List<Seguimiento> listarPorPaciente(int idPaciente) {
                throw new IllegalStateException("fallo");
            }

            @Override
            public Seguimiento generarPendientes(String m, String a, int id) {
                throw new IllegalStateException("fallo");
            }
        };
        servidor = GestionSeguimientosHttpServer.crearServidor(0, roto,
                new AutenticacionServiceImpl(),
                new RolesServiceImpl(new RepositorioRolesEnMemoria()));
        servidor.start();

        assertEquals(500, medico("GET", "/seguimientos?id=1", null).statusCode());
    }

    @Test
    @DisplayName("H10. De extremo a extremo: las revisiones quedan como solicitudes del CDU2")
    void extremoAExtremo() throws Exception {
        solicitudes = SolicitudHttpHandler.crearServidor(0);
        solicitudes.start();
        servidor.stop(0);
        servidor = GestionSeguimientosHttpServer.crearServidor(0,
                new SeguimientosServiceImpl(new RepositorioSeguimientosEnMemoria(),
                        new GeneradorSolicitudesHttp("http://127.0.0.1:"
                                + solicitudes.getAddress().getPort() + "/solicitudes"),
                        Clock.systemDefaultZone()),
                new AutenticacionServiceImpl(),
                new RolesServiceImpl(new RepositorioRolesEnMemoria()));
        servidor.start();
        String primera = LocalDate.now().plusDays(10).toString();

        HttpResponse<String> r = medico("POST", "/seguimientos",
                FORMULARIO.replace("2027-01-15", primera));
        HttpResponse<String> tercera = enviar(solicitudes, "GET",
                "/solicitudes/consultar?id=3", basic("medico.demo", "demo"), null, null);

        assertAll(
                () -> assertEquals(201, r.statusCode()),
                () -> assertTrue(r.body().contains("Solicitudes generadas: 4 de 4.")),
                () -> assertEquals(200, tercera.statusCode()),
                () -> assertTrue(tercera.body().contains("Paciente: 5")),
                () -> assertTrue(tercera.body().contains(
                        "Justificación: Seguimiento 1: revisión 3 de 4, prevista para "
                                + LocalDate.parse(primera).plusMonths(12))));
    }

    @Test
    @DisplayName("H11. El constructor por defecto crea el servidor sin arrancarlo")
    void servidorPorDefecto() throws IOException {
        HttpServer porDefecto = GestionSeguimientosHttpServer.crearServidor(0);
        try {
            assertNotNull(porDefecto.getAddress());
        } finally {
            porDefecto.stop(0);
        }
    }
}
