package com.sescam.radiodiagnostico.estadosolicitudes;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sescam.radiodiagnostico.autenticacion.IAutenticacionService;
import com.sescam.radiodiagnostico.autenticacion.Rol;
import com.sescam.radiodiagnostico.autenticacion.Sesion;
import com.sescam.radiodiagnostico.roles.IRolesService;
import com.sescam.radiodiagnostico.roles.Permiso;
import com.sun.net.httpserver.HttpServer;

class EstadoSolicitudesHttpServerTest {

    private HttpServer servidor;
    private int puerto;

    private ServicioStub servicio;
    private AuthStub auth;
    private RolesStub roles;

    static class ServicioStub
            implements IEstadoSolicitudesService {

        boolean lanzarRuntime;
        boolean lanzarIllegalState;

        @Override
        public Optional<ResultadoEstado> consultarEstado(
                int idSolicitud,
                String autorizacion) {

            if (lanzarIllegalState) {
                throw new IllegalStateException(
                        "Servidor caído");
            }

            if (lanzarRuntime) {
                throw new RuntimeException();
            }

            if (idSolicitud == 999) {
                return Optional.empty();
            }

            return Optional.of(
                    new ResultadoEstado(
                            EstadoSolicitud.CITADA,
                            new SolicitudConsultada(
                                    idSolicitud,
                                    1,
                                    "DETALLE"),
                            null,
                            null));
        }

        @Override
        public String consultarAgenda(
                int idMedico) {

            if (lanzarIllegalState) {
                throw new IllegalStateException(
                        "Servidor caído");
            }

            if (lanzarRuntime) {
                throw new RuntimeException();
            }

            return "AGENDA";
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

        @Override public Rol consultarRol(String usuario){ return null; }
        @Override public java.util.Map<String,Rol> listarUsuarios(){ return java.util.Map.of(); }
        @Override public Rol cambiarRol(String a,String b,Rol c){ return c; }
        @Override public java.util.Set<Permiso> consultarPermisos(Rol r){ return java.util.Set.of(); }
        @Override public java.util.Set<Permiso> concederPermiso(Rol r,Permiso p){ return java.util.Set.of(); }
        @Override public java.util.Set<Permiso> retirarPermiso(Rol r,Permiso p){ return java.util.Set.of(); }
    }

    @BeforeEach
    void preparar()
            throws IOException {

        servicio = new ServicioStub();
        auth = new AuthStub();
        roles = new RolesStub();

        servidor = HttpServer.create(
                new InetSocketAddress(
                        "127.0.0.1",
                        0),
                0);

        servidor.createContext(
                "/estado-solicitudes",
                new EstadoSolicitudesHttpServer(
                        servicio,
                        auth,
                        roles));

        servidor.start();

        puerto =
                servidor.getAddress()
                        .getPort();
    }

    @AfterEach
    void finalizar() {

        servidor.stop(0);
    }

    private String auth() {

        return "Basic "
                + Base64.getEncoder()
                        .encodeToString(
                                "medico.demo:demo"
                                        .getBytes(
                                                StandardCharsets.UTF_8));
    }

    @Test
    void servidorActivo()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/estado-solicitudes")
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
                                        + "/estado-solicitudes/x")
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
                                        + "/estado-solicitudes/solicitud?id=1")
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
                                        + "/estado-solicitudes/solicitud?id=1")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                403,
                c.getResponseCode());
    }

    @Test
    void consultarEstado()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/estado-solicitudes/solicitud?id=1")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                200,
                c.getResponseCode());
    }

    @Test
    void consultarEstadoInexistente()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/estado-solicitudes/solicitud?id=999")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                404,
                c.getResponseCode());
    }

    @Test
    void consultarEstadoIdInvalido()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/estado-solicitudes/solicitud?id=abc")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                400,
                c.getResponseCode());
    }

    @Test
    void consultarAgenda()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/estado-solicitudes/agenda?idMedico=1")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                200,
                c.getResponseCode());
    }

    @Test
    void agendaIdInvalido()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/estado-solicitudes/agenda?idMedico=abc")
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
                                        + "/estado-solicitudes/solicitud?id=1")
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
                                        + "/estado-solicitudes/solicitud?id=1")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                "Basic " + token);

        assertEquals(
                401,
                c.getResponseCode());
    }

    @Test
    void errorInterno()
            throws Exception {

        servicio.lanzarRuntime = true;

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/estado-solicitudes/agenda?idMedico=1")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                500,
                c.getResponseCode());
    }

    @Test
    void servicioNoDisponible()
            throws Exception {

        servicio.lanzarIllegalState = true;

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/estado-solicitudes/agenda?idMedico=1")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                503,
                c.getResponseCode());
    }

    @Test
    void crearServidor()
            throws Exception {

        HttpServer server =
                EstadoSolicitudesHttpServer
                        .crearServidor(0);

        assertNotNull(
                server);

        server.stop(0);
    }

    @Test
void main()
        throws Exception {

    System.setProperty(
            "estadosolicitudes.puerto",
            "0");

    Thread t =
            new Thread(
                    () -> {

                        try {
                            EstadoSolicitudesHttpServer.main(
                                    new String[0]);
                        } catch (Exception e) {
                        }
                    });

    t.setDaemon(true);

    t.start();

    Thread.sleep(200);
}

@Test
void autenticacionNoBasic()
        throws Exception {

    HttpURLConnection c =
            (HttpURLConnection)
                    new URL(
                            "http://127.0.0.1:"
                                    + puerto
                                    + "/estado-solicitudes/solicitud?id=1")
                            .openConnection();

    c.setRequestProperty(
            "Authorization",
            "Bearer token");

    assertEquals(
            401,
            c.getResponseCode());
}

@Test
void agendaIdCero()
        throws Exception {

    HttpURLConnection c =
            (HttpURLConnection)
                    new URL(
                            "http://127.0.0.1:"
                                    + puerto
                                    + "/estado-solicitudes/agenda?idMedico=0")
                            .openConnection();

    c.setRequestProperty(
            "Authorization",
            auth());

    assertEquals(
            400,
            c.getResponseCode());
}

@Test
void agendaIdNegativo()
        throws Exception {

    HttpURLConnection c =
            (HttpURLConnection)
                    new URL(
                            "http://127.0.0.1:"
                                    + puerto
                                    + "/estado-solicitudes/agenda?idMedico=-1")
                            .openConnection();

    c.setRequestProperty(
            "Authorization",
            auth());

    assertEquals(
            400,
            c.getResponseCode());
}
}