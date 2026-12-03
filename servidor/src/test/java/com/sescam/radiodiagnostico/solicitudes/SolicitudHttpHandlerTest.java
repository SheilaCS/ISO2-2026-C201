package com.sescam.radiodiagnostico.solicitudes;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sescam.radiodiagnostico.autenticacion.IAutenticacionService;
import com.sescam.radiodiagnostico.autenticacion.Rol;
import com.sescam.radiodiagnostico.autenticacion.Sesion;
import com.sescam.radiodiagnostico.roles.IRolesService;
import com.sescam.radiodiagnostico.roles.Permiso;
import com.sun.net.httpserver.HttpServer;

public class SolicitudHttpHandlerTest {

    private HttpServer servidor;
    private int puerto;

    private ServicioFalso servicio;
    private AutenticacionFalsa autenticacion;
    private RolesFalso roles;

    private HttpClient cliente;

    // -------------------------------------------------
    // DOBLES DE PRUEBA
    // -------------------------------------------------
    private static class ServicioFalso implements ISolicitudService {

        Solicitud solicitud;
        RuntimeException excepcion;
        String medicoConsultado;

        @Override
        public Solicitud solicitarPrueba(
                String medico,
                String idPaciente,
                String tipoPrueba,
                String indicacionClinica,
                String justificacion,
                String prioridad) {

            if (excepcion != null) {
                throw excepcion;
            }

            return solicitud;
        }

        @Override
        public Optional<Solicitud> consultarSolicitud(int id) {

            if (excepcion != null) {
                throw excepcion;
            }

            return Optional.ofNullable(solicitud);
        }

        @Override
        public List<Solicitud> listarPorMedico(String medico) {
            medicoConsultado = medico;
            return solicitud == null ? List.of() : List.of(solicitud);
        }
    }

    private static class AutenticacionFalsa
            implements IAutenticacionService {

        boolean autenticar = true;

        @Override
        public Optional<Sesion> iniciarSesion(
                String usuario,
                char[] clave) {

            if (!autenticar) {
                return Optional.empty();
            }

            return Optional.of(
                    new Sesion(
                            usuario,
                            Rol.MEDICO));
        }
    }

    private static class RolesFalso
            implements IRolesService {

        boolean tienePermiso = true;

        @Override
        public boolean tienePermiso(
                String usuario,
                Permiso permiso) {

            return tienePermiso;
        }

        @Override
        public Rol consultarRol(String usuario) {
            return Rol.MEDICO;
        }

        @Override
        public java.util.Map<String, Rol> listarUsuarios() {
            return java.util.Map.of();
        }

        @Override
        public Rol cambiarRol(
                String administrador,
                String usuario,
                Rol nuevoRol) {
            return nuevoRol;
        }

        @Override
        public java.util.Set<Permiso> consultarPermisos(Rol rol) {
            return java.util.Set.of();
        }

        @Override
        public java.util.Set<Permiso> concederPermiso(
                Rol rol,
                Permiso permiso) {
            return java.util.Set.of();
        }

        @Override
        public java.util.Set<Permiso> retirarPermiso(
                Rol rol,
                Permiso permiso) {
            return java.util.Set.of();
        }
    }

    // -------------------------------------------------
    // PREPARACION
    // -------------------------------------------------
    @BeforeEach
    public void preparar() throws Exception {

        servicio = new ServicioFalso();
        autenticacion = new AutenticacionFalsa();
        roles = new RolesFalso();

        servidor = HttpServer.create(
                new InetSocketAddress(0),
                0);

        servidor.createContext(
                "/solicitudes",
                new SolicitudHttpHandler(
                        servicio,
                        autenticacion,
                        roles));

        servidor.start();

        puerto = servidor.getAddress().getPort();

        cliente = HttpClient.newHttpClient();
    }

    @AfterEach
    public void finalizar() {

        if (servidor != null) {
            servidor.stop(0);
        }
    }

    // -------------------------------------------------
    // AUXILIARES
    // -------------------------------------------------
    private String auth() {

        return "Basic "
                + Base64.getEncoder()
                        .encodeToString(
                                "medico.demo:demo"
                                        .getBytes(
                                                StandardCharsets.UTF_8));
    }

    private HttpResponse<String> get(
            String ruta)
            throws Exception {

        HttpRequest request
                = HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:"
                                + puerto
                                + ruta))
                        .header("Authorization",
                                auth())
                        .GET()
                        .build();

        return cliente.send(
                request,
                HttpResponse.BodyHandlers.ofString());
    }

    // -------------------------------------------------
    // TESTS
    // -------------------------------------------------
    @Test
    @DisplayName("Comprobar que el servidor funciona")
    public void testServidorActivo()
            throws Exception {

        HttpRequest request
                = HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:"
                                + puerto
                                + "/solicitudes"))
                        .GET()
                        .build();

        HttpResponse<String> respuesta
                = cliente.send(
                        request,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                200,
                respuesta.statusCode());

        assertEquals(
                "Servidor de solicitudes SESCAM funcionando",
                respuesta.body());
    }

    @Test
    @DisplayName("Devolver 404 para rutas desconocidas")
    public void testRutaDesconocida()
            throws Exception {

        HttpResponse<String> respuesta
                = get("/solicitudes/x");

        assertEquals(
                404,
                respuesta.statusCode());
    }

    @Test
    @DisplayName("Rechazar peticiones sin credenciales")
    public void testSinCredenciales()
            throws Exception {

        HttpRequest request
                = HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:"
                                + puerto
                                + "/solicitudes/consultar?id=1"))
                        .GET()
                        .build();

        HttpResponse<String> respuesta
                = cliente.send(
                        request,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                401,
                respuesta.statusCode());
    }

    @Test
    @DisplayName("Rechazar credenciales incorrectas")
    public void testCredencialesIncorrectas()
            throws Exception {

        autenticacion.autenticar = false;

        HttpResponse<String> respuesta
                = get("/solicitudes/consultar?id=1");

        assertEquals(
                401,
                respuesta.statusCode());

        assertTrue(
                respuesta.body()
                        .contains("Credenciales"));
    }

    @Test
    @DisplayName("Rechazar usuarios sin permiso")
    public void testSinPermiso()
            throws Exception {

        roles.tienePermiso = false;

        HttpResponse<String> respuesta
                = get("/solicitudes/consultar?id=1");

        assertEquals(
                403,
                respuesta.statusCode());

        assertTrue(
                respuesta.body()
                        .contains("Acceso denegado"));
    }

    @Test
    @DisplayName("Crear solicitud correctamente")
    public void testCrearCorrecto()
            throws Exception {

        servicio.solicitud
                = new Solicitud(
                        7,
                        12,
                        "medico.demo",
                        "RM",
                        "Dolor",
                        "Control",
                        Prioridad.URGENTE,
                        LocalDateTime.now());

        String cuerpo
                = "idPaciente=12"
                + "&tipoPrueba=RM"
                + "&indicacionClinica=Dolor"
                + "&justificacion=Control"
                + "&prioridad=URGENTE";

        HttpRequest request
                = HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:"
                                + puerto
                                + "/solicitudes/crear"))
                        .header("Authorization",
                                auth())
                        .POST(
                                HttpRequest.BodyPublishers
                                        .ofString(cuerpo))
                        .build();

        HttpResponse<String> respuesta
                = cliente.send(
                        request,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                201,
                respuesta.statusCode());

        assertTrue(
                respuesta.body()
                        .contains("Solicitud 7 creada"));
    }

    @Test
    @DisplayName("Crear solicitud con error de validacion")
    public void testCrearErrorValidacion()
            throws Exception {

        servicio.excepcion
                = new IllegalArgumentException(
                        "Datos incorrectos");

        String cuerpo
                = "idPaciente=x";

        HttpRequest request
                = HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:"
                                + puerto
                                + "/solicitudes/crear"))
                        .header("Authorization",
                                auth())
                        .POST(
                                HttpRequest.BodyPublishers
                                        .ofString(cuerpo))
                        .build();

        HttpResponse<String> respuesta
                = cliente.send(
                        request,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                400,
                respuesta.statusCode());

        assertEquals(
                "Datos incorrectos",
                respuesta.body());
    }

    @Test
    @DisplayName("Consultar solicitud existente")
    public void testConsultarCorrecto()
            throws Exception {

        servicio.solicitud
                = new Solicitud(
                        5,
                        12,
                        "medico.demo",
                        "RM",
                        "Dolor",
                        "Control",
                        Prioridad.URGENTE,
                        LocalDateTime.now());

        HttpResponse<String> respuesta
                = get("/solicitudes/consultar?id=5");

        assertEquals(
                200,
                respuesta.statusCode());

        assertTrue(
                respuesta.body()
                        .contains("Solicitud 5"));
    }

    @Test
    @DisplayName("Consultar solicitud inexistente")
    public void testConsultarInexistente()
            throws Exception {

        servicio.solicitud = null;

        HttpResponse<String> respuesta
                = get("/solicitudes/consultar?id=5");

        assertEquals(
                404,
                respuesta.statusCode());

        assertTrue(
                respuesta.body()
                        .contains("No existe"));
    }

    @Test
    @DisplayName("Consultar con ID incorrecto")
    public void testConsultarIdIncorrecto()
            throws Exception {

        HttpResponse<String> respuesta
                = get("/solicitudes/consultar?id=abc");

        assertEquals(
                400,
                respuesta.statusCode());

        assertTrue(
                respuesta.body()
                        .contains("número entero"));
    }

    @Test
    @DisplayName("Devolver 500 ante error interno")
    public void testErrorInterno()
            throws Exception {

        servicio.excepcion
                = new RuntimeException(
                        "Fallo inesperado");

        HttpResponse<String> respuesta
                = get("/solicitudes/consultar?id=1");

        assertEquals(
                500,
                respuesta.statusCode());

        assertEquals(
                "Error interno del servidor",
                respuesta.body());
    }

    @Test
    @DisplayName("Rechazar Authorization que no es Basic")
    public void testAuthorizationNoBasic() throws Exception {

        HttpRequest request
                = HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:" + puerto
                                + "/solicitudes/consultar?id=1"))
                        .header("Authorization",
                                "Bearer token")
                        .GET()
                        .build();

        HttpResponse<String> respuesta
                = cliente.send(
                        request,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(401, respuesta.statusCode());
    }

    @Test
    @DisplayName("Rechazar Base64 invalido")
    public void testBase64Invalido() throws Exception {

        HttpRequest request
                = HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:" + puerto
                                + "/solicitudes/consultar?id=1"))
                        .header("Authorization",
                                "Basic ####")
                        .GET()
                        .build();

        HttpResponse<String> respuesta
                = cliente.send(
                        request,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(401, respuesta.statusCode());
    }

    @Test
    @DisplayName("Rechazar credenciales sin separador")
    public void testCredencialesSinDosPuntos()
            throws Exception {

        String token
                = Base64.getEncoder()
                        .encodeToString(
                                "medicodemo".getBytes());

        HttpRequest request
                = HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:" + puerto
                                + "/solicitudes/consultar?id=1"))
                        .header(
                                "Authorization",
                                "Basic " + token)
                        .GET()
                        .build();

        HttpResponse<String> respuesta
                = cliente.send(
                        request,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(
                401,
                respuesta.statusCode());
    }

    @Test
    @DisplayName("Crear con cuerpo vacio")
    public void testCrearCuerpoVacio()
            throws Exception {

        servicio.excepcion
                = new IllegalArgumentException(
                        "Error");

        HttpRequest request
                = HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:" + puerto
                                + "/solicitudes/crear"))
                        .header(
                                "Authorization",
                                auth())
                        .POST(
                                HttpRequest.BodyPublishers
                                        .ofString(""))
                        .build();

        HttpResponse<String> respuesta
                = cliente.send(
                        request,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(400,
                respuesta.statusCode());
    }

    @Test
    @DisplayName("Consultar parametro incompleto")
    public void testParametroSinValor()
            throws Exception {

        HttpResponse<String> respuesta
                = get("/solicitudes/consultar?id");

        assertEquals(
                400,
                respuesta.statusCode());
    }

    @Test
    @DisplayName("Consultar sin parametro id")
    public void testConsultarSinParametroId()
            throws Exception {

        HttpResponse<String> respuesta
                = get("/solicitudes/consultar");

        assertEquals(
                400,
                respuesta.statusCode());

        assertTrue(
                respuesta.body()
                        .contains("número entero"));
    }

    @Test
    @DisplayName("Crear servidor correctamente")
    public void testCrearServidor()
            throws Exception {

        var server
                = SolicitudHttpHandler
                        .crearServidor(0);

        assertNotNull(server);

        server.stop(0);
    }

    @Test
    @DisplayName("Listar mis solicitudes usa el médico de la sesión")
    public void testListarMias() throws Exception {
        servicio.solicitud = new Solicitud(5, 12, "medico.demo", "RM", "Dolor",
                "Control", Prioridad.URGENTE, LocalDateTime.now());

        HttpResponse<String> respuesta = get("/solicitudes/mias");

        assertEquals(200, respuesta.statusCode());
        assertTrue(respuesta.body().contains("Solicitud 5"));
        assertEquals("medico.demo", servicio.medicoConsultado);
    }

    @Test
    @DisplayName("Un médico sin solicitudes recibe una respuesta vacía")
    public void testListarMiasVacio() throws Exception {
        HttpResponse<String> respuesta = get("/solicitudes/mias");

        assertEquals(200, respuesta.statusCode());
        assertEquals("", respuesta.body());
    }

    @Test
    @DisplayName("Listar mis solicitudes sin permiso devuelve 403")
    public void testListarMiasSinPermiso() throws Exception {
        roles.tienePermiso = false;

        assertEquals(403, get("/solicitudes/mias").statusCode());
        assertEquals(null, servicio.medicoConsultado);
    }

    @Test
    @DisplayName("Listar mis solicitudes sin credenciales devuelve 401")
    public void testListarMiasSinCredenciales() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + puerto + "/solicitudes/mias"))
                .GET().build();

        assertEquals(401, cliente.send(request,
                HttpResponse.BodyHandlers.ofString()).statusCode());
    }

}
