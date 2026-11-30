package com.sescam.radiodiagnostico.informes;

import java.io.IOException;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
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
import org.junit.jupiter.api.Test;

import com.sescam.radiodiagnostico.autenticacion.IAutenticacionService;
import com.sescam.radiodiagnostico.autenticacion.Rol;
import com.sescam.radiodiagnostico.autenticacion.Sesion;
import com.sescam.radiodiagnostico.roles.IRolesService;
import com.sescam.radiodiagnostico.roles.Permiso;
import com.sun.net.httpserver.HttpServer;

class InformeHttpHandlerTest {

    private HttpServer servidor;
    private int puerto;

    private ServicioStub servicio;
    private AuthStub auth;
    private RolesStub roles;

    static class ServicioStub
            implements IInformeService {

        boolean lanzarError;

        @Override
        public Informe crearInforme(
                String medico,
                String idPaciente,
                String idPrueba,
                String tipoPrueba,
                String contenido,
                String imagenes) {

            if (lanzarError) {
                throw new RuntimeException();
            }

            return new Informe(
                    1,
                    1,
                    1,
                    medico,
                    "RX",
                    "OK",
                    List.of(),
                    LocalDateTime.now());
        }

        @Override
        public Optional<Informe> consultarInforme(
                int idInforme) {

            if (idInforme == 999) {
                return Optional.empty();
            }

            return Optional.of(
                    new Informe(
                            1,
                            1,
                            1,
                            "med",
                            "RX",
                            "OK",
                            List.of(),
                            LocalDateTime.now()));
        }

        @Override
        public List<Informe> consultarInformesPaciente(
                int idPaciente) {

            if (idPaciente == 5) {
                return List.of();
            }

            return List.of(
                    new Informe(
                            1,
                            idPaciente,
                            1,
                            "med",
                            "RX",
                            "OK",
                            List.of(),
                            LocalDateTime.now()));
        }
    }

    static class AuthStub
            implements IAutenticacionService {

        boolean autenticado = true;

        @Override
        public Optional<Sesion> iniciarSesion(
                String usuario,
                char[] clave) {

            if (!autenticado) {
                return Optional.empty();
            }

            return Optional.of(
                    new Sesion(
                            usuario,
                            Rol.MEDICO));
        }
    }

    static class RolesStub
            implements IRolesService {

        boolean permitido = true;

        @Override
        public boolean tienePermiso(
                String usuario,
                Permiso permiso) {

            return permitido;
        }

        @Override public com.sescam.radiodiagnostico.autenticacion.Rol consultarRol(String u){ return null; }
        @Override public java.util.Map<String, com.sescam.radiodiagnostico.autenticacion.Rol> listarUsuarios(){ return java.util.Map.of(); }
        @Override public com.sescam.radiodiagnostico.autenticacion.Rol cambiarRol(String a,String b,com.sescam.radiodiagnostico.autenticacion.Rol c){ return c; }
        @Override public java.util.Set<Permiso> consultarPermisos(com.sescam.radiodiagnostico.autenticacion.Rol r){ return java.util.Set.of(); }
        @Override public java.util.Set<Permiso> concederPermiso(com.sescam.radiodiagnostico.autenticacion.Rol r,Permiso p){ return java.util.Set.of(); }
        @Override public java.util.Set<Permiso> retirarPermiso(com.sescam.radiodiagnostico.autenticacion.Rol r,Permiso p){ return java.util.Set.of(); }
    }

    @BeforeEach
    void preparar() throws IOException {

        servicio = new ServicioStub();
        auth = new AuthStub();
        roles = new RolesStub();

        servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0);

        servidor.createContext(
                "/informes",
                new InformeHttpHandler(
                        servicio,
                        auth,
                        roles));

        servidor.start();

        puerto = servidor.getAddress().getPort();
    }

    @AfterEach
    void finalizar() {

        servidor.stop(0);
    }

    private String auth() {

        return "Basic " +
                Base64.getEncoder()
                        .encodeToString(
                                "medico.demo:demo"
                                        .getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void servidorActivo()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/informes")
                                .openConnection();

        assertEquals(
                200,
                c.getResponseCode());
    }

    @Test
    void rutaNoEncontrada()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/informes/x")
                                .openConnection();

        assertEquals(
                404,
                c.getResponseCode());
    }

    @Test
    void sinAutenticacion()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/informes/consultar?id=1")
                                .openConnection();

        assertEquals(
                401,
                c.getResponseCode());
    }

    @Test
    void sinPermiso()
            throws Exception {

        roles.permitido = false;

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/informes/consultar?id=1")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                403,
                c.getResponseCode());
    }

    @Test
    void crearInforme()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/informes/crear")
                                .openConnection();

        c.setRequestMethod("POST");
        c.setDoOutput(true);

        c.setRequestProperty(
                "Authorization",
                auth());

        c.getOutputStream().write(
                "idPaciente=1&idPrueba=1&tipoPrueba=RX&contenido=OK"
                        .getBytes(StandardCharsets.UTF_8));

        assertEquals(
                201,
                c.getResponseCode());
    }

    @Test
    void consultarInexistente()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/informes/consultar?id=999")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                404,
                c.getResponseCode());
    }

    @Test
    void informesPacienteVacios()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/informes/paciente?idPaciente=5")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                200,
                c.getResponseCode());
    }

    @Test
    void crearServidor()
            throws Exception {

        HttpServer server =
                InformeHttpHandler.crearServidor(0);

        assertNotNull(server);

        server.stop(0);
    }

    @Test
void formatearInforme()
        throws Exception {

    Method metodo =
            InformeHttpHandler.class
                    .getDeclaredMethod(
                            "formatear",
                            Informe.class);

    metodo.setAccessible(true);

    Informe informe =
            new Informe(
                    1,
                    2,
                    3,
                    "medico",
                    "RX",
                    "Correcto",
                    List.of("img1"),
                    LocalDateTime.now());

    String texto =
            (String) metodo.invoke(
                    null,
                    informe);

    assertTrue(
            texto.contains(
                    "Informe 1"));
}

@Test
void main()
        throws Exception {

    System.setProperty(
            "informes.puerto",
            "0");

    Thread t =
            new Thread(
                    () -> {

                        try {
                            InformeHttpHandler.main(
                                    new String[0]);
                        } catch (Exception e) {
                        }
                    });

    t.setDaemon(true);

    t.start();

    Thread.sleep(200);
}

@Test
void consultarIdInvalido()
        throws Exception {

    HttpURLConnection c =
            (HttpURLConnection)
                    new URL(
                            "http://127.0.0.1:"
                                    + puerto
                                    + "/informes/consultar?id=abc")
                            .openConnection();

    c.setRequestProperty(
            "Authorization",
            auth());

    assertEquals(
            400,
            c.getResponseCode());
}

@Test
void pacienteIdInvalido()
        throws Exception {

    HttpURLConnection c =
            (HttpURLConnection)
                    new URL(
                            "http://127.0.0.1:"
                                    + puerto
                                    + "/informes/paciente?idPaciente=abc")
                            .openConnection();

    c.setRequestProperty(
            "Authorization",
            auth());

    assertEquals(
            400,
            c.getResponseCode());
}

@Test
void base64Invalido()
        throws Exception {

    HttpURLConnection c =
            (HttpURLConnection)
                    new URL(
                            "http://127.0.0.1:"
                                    + puerto
                                    + "/informes/consultar?id=1")
                            .openConnection();

    c.setRequestProperty(
            "Authorization",
            "Basic ####");

    assertEquals(
            401,
            c.getResponseCode());
}

@Test
void credencialesSinSeparador()
        throws Exception {

    String token =
            Base64.getEncoder()
                    .encodeToString(
                            "textoSinDosPuntos"
                                    .getBytes(
                                            StandardCharsets.UTF_8));

    HttpURLConnection c =
            (HttpURLConnection)
                    new URL(
                            "http://127.0.0.1:"
                                    + puerto
                                    + "/informes/consultar?id=1")
                            .openConnection();

    c.setRequestProperty(
            "Authorization",
            "Basic " + token);

    assertEquals(
            401,
            c.getResponseCode());
}

}