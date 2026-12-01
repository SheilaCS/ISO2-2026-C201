package com.sescam.radiodiagnostico.seguimientos;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.sescam.radiodiagnostico.seguimientos.SeguimientosException.Codigo;
import com.sescam.radiodiagnostico.solicitudes.Prioridad;
import com.sescam.radiodiagnostico.solicitudes.SolicitudHttpHandler;
import com.sun.net.httpserver.HttpServer;

/**
 * Pruebas del generador contra un servidor de solicitudes falso y contra el
 * servidor real del CDU2.
 */
@DisplayName("CDU16 · Servidor · GeneradorSolicitudesHttp")
class GeneradorSolicitudesHttpTest {

    private static final String MEDICO = "Basic " + Base64.getEncoder()
            .encodeToString("medico.demo:demo".getBytes(StandardCharsets.UTF_8));

    private HttpServer servidor;

    // Última petición recibida por el servidor falso.
    private String metodo;
    private String ruta;
    private String tipoContenido;
    private String autorizacion;
    private Map<String, String> formulario;

    @AfterEach
    void tearDown() {
        if (servidor != null) {
            servidor.stop(0);
        }
    }

    /** Arranca un servidor de solicitudes falso que responde siempre lo mismo. */
    private String servidorFalso(int codigo, String cuerpo) throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/solicitudes", peticion -> {
            metodo = peticion.getRequestMethod();
            ruta = peticion.getRequestURI().getPath();
            tipoContenido = peticion.getRequestHeaders().getFirst("Content-Type");
            autorizacion = peticion.getRequestHeaders().getFirst("Authorization");
            formulario = leer(new String(peticion.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8));
            byte[] respuesta = cuerpo.getBytes(StandardCharsets.UTF_8);
            peticion.sendResponseHeaders(codigo, respuesta.length);
            peticion.getResponseBody().write(respuesta);
            peticion.close();
        });
        servidor.start();
        return url();
    }

    private String url() {
        return "http://127.0.0.1:" + servidor.getAddress().getPort() + "/solicitudes";
    }

    private static Map<String, String> leer(String cuerpo) {
        Map<String, String> datos = new HashMap<>();
        for (String parte : cuerpo.split("&")) {
            String[] par = parte.split("=", 2);
            datos.put(URLDecoder.decode(par[0], StandardCharsets.UTF_8),
                    par.length > 1 ? URLDecoder.decode(par[1], StandardCharsets.UTF_8) : "");
        }
        return datos;
    }

    private static int generar(GeneradorSolicitudesHttp generador, String autorizacion) {
        return generador.generarSolicitud(autorizacion, 5, "TAC de tórax",
                "Nódulo & control", "Seguimiento 1: revisión 1 de 2, prevista para 2027-01-15.",
                Prioridad.PREFERENTE);
    }

    @Test
    @DisplayName("G1. Envía el formulario al CDU2 y devuelve el ID de la solicitud creada")
    void creaSolicitud() throws IOException {
        GeneradorSolicitudesHttp generador = new GeneradorSolicitudesHttp(
                servidorFalso(201, "Solicitud 7 creada correctamente"));

        int id = generar(generador, MEDICO);

        assertAll(
                () -> assertEquals(7, id),
                () -> assertEquals("POST", metodo),
                () -> assertEquals("/solicitudes/crear", ruta),
                () -> assertTrue(tipoContenido.startsWith("application/x-www-form-urlencoded")),
                () -> assertEquals(MEDICO, autorizacion),
                () -> assertEquals("5", formulario.get("idPaciente")),
                () -> assertEquals("TAC de tórax", formulario.get("tipoPrueba")),
                () -> assertEquals("Nódulo & control", formulario.get("indicacionClinica")),
                () -> assertEquals("Seguimiento 1: revisión 1 de 2, prevista para 2027-01-15.",
                        formulario.get("justificacion")),
                () -> assertEquals("PREFERENTE", formulario.get("prioridad")));
    }

    @Test
    @DisplayName("G2. Sin autorización no envía la cabecera Authorization")
    void sinAutorizacion() throws IOException {
        GeneradorSolicitudesHttp generador = new GeneradorSolicitudesHttp(
                servidorFalso(201, "Solicitud 1 creada correctamente"));

        generar(generador, null);

        assertNull(autorizacion);
    }

    @ParameterizedTest(name = "G3. Respuesta {0} del CDU2 -> {1}")
    @CsvSource({
        "400, DATOS_INVALIDOS",
        "401, OPERACION_NO_PERMITIDA",
        "403, OPERACION_NO_PERMITIDA",
        "404, SERVICIO_NO_DISPONIBLE",
        "500, SERVICIO_NO_DISPONIBLE",
        "503, SERVICIO_NO_DISPONIBLE"
    })
    void respuestaDeError(int codigoHttp, String codigoEsperado) throws IOException {
        GeneradorSolicitudesHttp generador = new GeneradorSolicitudesHttp(
                servidorFalso(codigoHttp, "Error simulado"));

        SeguimientosException e = assertThrows(SeguimientosException.class,
                () -> generar(generador, MEDICO));

        assertEquals(Codigo.valueOf(codigoEsperado), e.getCodigo());
    }

    @Test
    @DisplayName("G4. Una respuesta correcta sin número de solicitud se trata como fallo")
    void respuestaSinIdentificador() throws IOException {
        GeneradorSolicitudesHttp generador = new GeneradorSolicitudesHttp(
                servidorFalso(201, "Creada"));

        SeguimientosException e = assertThrows(SeguimientosException.class,
                () -> generar(generador, MEDICO));

        assertEquals(Codigo.SERVICIO_NO_DISPONIBLE, e.getCodigo());
    }

    @Test
    @DisplayName("G5. Si el servidor de solicitudes está parado, el servicio no está disponible")
    void servidorParado() throws IOException {
        String direccion = servidorFalso(201, "Solicitud 1 creada correctamente");
        servidor.stop(0);
        servidor = null;
        GeneradorSolicitudesHttp generador = new GeneradorSolicitudesHttp(direccion);

        SeguimientosException e = assertThrows(SeguimientosException.class,
                () -> generar(generador, MEDICO));

        assertEquals(Codigo.SERVICIO_NO_DISPONIBLE, e.getCodigo());
    }

    @Test
    @DisplayName("G6. Contra el servidor real del CDU2: la solicitud queda guardada")
    void servidorRealDeSolicitudes() throws Exception {
        servidor = SolicitudHttpHandler.crearServidor(0);
        servidor.start();
        GeneradorSolicitudesHttp generador = new GeneradorSolicitudesHttp(url());

        int primera = generar(generador, MEDICO);
        int segunda = generar(generador, MEDICO);

        HttpResponse<String> consulta = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create(url() + "/consultar?id=" + segunda))
                        .header("Authorization", MEDICO).build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertAll(
                () -> assertEquals(1, primera),
                () -> assertEquals(2, segunda),
                () -> assertEquals(200, consulta.statusCode()),
                () -> assertTrue(consulta.body().contains("Paciente: 5")),
                () -> assertTrue(consulta.body().contains("Médico: medico.demo")),
                () -> assertTrue(consulta.body().contains("Prioridad: PREFERENTE")),
                () -> assertTrue(consulta.body().contains(
                        "Justificación: Seguimiento 1: revisión 1 de 2")));
    }

    @Test
    @DisplayName("G7. Contra el servidor real del CDU2 sin permiso: operación no permitida")
    void servidorRealSinPermiso() throws Exception {
        servidor = SolicitudHttpHandler.crearServidor(0);
        servidor.start();
        String paciente = "Basic " + Base64.getEncoder()
                .encodeToString("paciente.demo:demo".getBytes(StandardCharsets.UTF_8));

        SeguimientosException e = assertThrows(SeguimientosException.class,
                () -> generar(new GeneradorSolicitudesHttp(url()), paciente));

        assertEquals(Codigo.OPERACION_NO_PERMITIDA, e.getCodigo());
    }
}
