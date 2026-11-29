package com.sescam.radiodiagnostico.parametros;

import static org.junit.jupiter.api.Assertions.*;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sescam.radiodiagnostico.autenticacion.IAutenticacionService;
import com.sescam.radiodiagnostico.autenticacion.Rol;
import com.sescam.radiodiagnostico.autenticacion.Sesion;
import com.sescam.radiodiagnostico.roles.IRolesService;
import com.sescam.radiodiagnostico.roles.Permiso;
import com.sun.net.httpserver.HttpServer;

public class ParametroHttpHandlerTest {

    private HttpServer servidor;
    private int puerto;

    private ServicioFalso servicio;
    private RolesFalso roles;
    private AutenticacionFalsa autenticacion;

    private HttpClient cliente;

    private static class ServicioFalso
            implements IParametroService {

        boolean error;
        Map<String, String> datos = Map.of();

        @Override
        public void guardarParametro(
                CategoriaParametro categoria,
                String clave,
                String valor) {

            if (error) {
                throw new IllegalArgumentException(
                        "Error de validacion");
            }
        }

        @Override
        public Optional<String> obtenerParametro(
                CategoriaParametro categoria,
                String clave) {

            if (error) {
                throw new IllegalArgumentException(
                        "Error de validacion");
            }

            return Optional.ofNullable(
                    datos.get(clave));
        }

        @Override
        public Map<String, String> listarParametros(
                CategoriaParametro categoria) {

            if (error) {
                throw new IllegalArgumentException(
                        "Error de validacion");
            }

            return datos;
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
                            Rol.ADMINISTRADOR));
        }
    }

    private static class RolesFalso
            implements IRolesService {

        boolean permitido = true;

        @Override
        public boolean tienePermiso(
                String usuario,
                Permiso permiso) {

            return permitido;
        }

        @Override public Rol consultarRol(String usuario){ return Rol.ADMINISTRADOR; }
        @Override public Map<String,Rol> listarUsuarios(){ return Map.of(); }
        @Override public Rol cambiarRol(String a,String b,Rol c){ return c; }
        @Override public java.util.Set<Permiso> consultarPermisos(Rol rol){ return java.util.Set.of(); }
        @Override public java.util.Set<Permiso> concederPermiso(Rol rol, Permiso permiso){ return java.util.Set.of(); }
        @Override public java.util.Set<Permiso> retirarPermiso(Rol rol, Permiso permiso){ return java.util.Set.of(); }
    }

    @BeforeEach
    void preparar() throws Exception {

        servicio = new ServicioFalso();
        roles = new RolesFalso();
        autenticacion = new AutenticacionFalsa();

        servidor = HttpServer.create(
                new InetSocketAddress(0),
                0);

        servidor.createContext(
                "/parametros",
                new ParametroHttpHandler(
                        servicio,
                        autenticacion,
                        roles));

        servidor.start();

        puerto = servidor.getAddress().getPort();

        cliente = HttpClient.newHttpClient();
    }

    @AfterEach
    void finalizar() {

        servidor.stop(0);
    }

    private String auth() {

        return "Basic "
                + Base64.getEncoder()
                        .encodeToString(
                                "admin.demo:demo"
                                        .getBytes(
                                                StandardCharsets.UTF_8));
    }

    private HttpResponse<String> get(String ruta)
            throws Exception {

        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:"
                                        + puerto
                                        + ruta))
                        .header(
                                "Authorization",
                                auth())
                        .GET()
                        .build();

        return cliente.send(
                request,
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void testServidorActivo() throws Exception {

        HttpResponse<String> respuesta =
                get("/parametros");

        assertEquals(200,
                respuesta.statusCode());
    }

    @Test
    void testRutaDesconocida() throws Exception {

        HttpResponse<String> respuesta =
                get("/parametros/x");

        assertEquals(404,
                respuesta.statusCode());
    }

    @Test
    void testSinCredenciales()
            throws Exception {

        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:"
                                        + puerto
                                        + "/parametros/listar?categoria=TIPO_PRUEBA"))
                        .GET()
                        .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        request,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(401,
                respuesta.statusCode());
    }

    @Test
    void testSinPermiso()
            throws Exception {

        roles.permitido = false;

        String body =
                "categoria=TIPO_PRUEBA&clave=RM&valor=x";

        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:"
                                        + puerto
                                        + "/parametros/guardar"))
                        .header("Authorization",
                                auth())
                        .POST(
                                HttpRequest.BodyPublishers
                                        .ofString(body))
                        .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        request,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(403,
                respuesta.statusCode());
    }

    @Test
    void testGuardarCorrecto()
            throws Exception {

        String body =
                "categoria=TIPO_PRUEBA&clave=RM&valor=x";

        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                "http://localhost:"
                                        + puerto
                                        + "/parametros/guardar"))
                        .header("Authorization",
                                auth())
                        .POST(
                                HttpRequest.BodyPublishers
                                        .ofString(body))
                        .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        request,
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(200,
                respuesta.statusCode());
    }

    @Test
    void testGuardarErrorValidacion()
            throws Exception {

        servicio.error = true;

        String body =
                "categoria=TIPO_PRUEBA&clave=RM&valor=x";

        HttpResponse<String> respuesta =
                cliente.send(
                        HttpRequest.newBuilder()
                                .uri(URI.create(
                                        "http://localhost:"
                                                + puerto
                                                + "/parametros/guardar"))
                                .header("Authorization",
                                        auth())
                                .POST(HttpRequest.BodyPublishers.ofString(body))
                                .build(),
                        HttpResponse.BodyHandlers.ofString());

        assertEquals(400,
                respuesta.statusCode());
    }

    @Test
    void testConsultarExistente()
            throws Exception {

        servicio.datos =
                Map.of("RM", "Resonancia");

        HttpResponse<String> respuesta =
                get("/parametros/consultar?categoria=TIPO_PRUEBA&clave=RM");

        assertEquals(200,
                respuesta.statusCode());
    }

    @Test
    void testConsultarInexistente()
            throws Exception {

        HttpResponse<String> respuesta =
                get("/parametros/consultar?categoria=TIPO_PRUEBA&clave=RM");

        assertEquals(404,
                respuesta.statusCode());
    }

    @Test
    void testListarParametros()
            throws Exception {

        servicio.datos =
                Map.of(
                        "RM", "Resonancia",
                        "TAC", "Tomografia");

        HttpResponse<String> respuesta =
                get("/parametros/listar?categoria=TIPO_PRUEBA");

        assertEquals(200,
                respuesta.statusCode());
    }

    @Test
    void testListarVacio()
            throws Exception {

        HttpResponse<String> respuesta =
                get("/parametros/listar?categoria=TIPO_PRUEBA");

        assertEquals(200,
                respuesta.statusCode());
    }
}