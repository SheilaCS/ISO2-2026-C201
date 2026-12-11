package com.sescam.radiodiagnostico.seguimientopaciente;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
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

class ConsultaSeguimientoHttpServerTest {

    private HttpServer servidor;
    private int puerto;

    private ServicioStub servicio;
    private AuthStub auth;
    private RolesStub roles;

    static class ServicioStub
            implements ISeguimientoPacienteService {

        boolean lanzarRuntime;
        SeguimientoPacienteException excepcion;

        @Override
        public List<SeguimientoPaciente> misSeguimientos(
                String usuario) {

            if (lanzarRuntime) {
                throw new RuntimeException();
            }

            if (excepcion != null) {
                throw excepcion;
            }

            return List.of(
                    seguimiento(
                            1));
        }

        @Override
        public SeguimientoPaciente miSeguimiento(
                String usuario,
                int idSeguimiento) {

            if (lanzarRuntime) {
                throw new RuntimeException();
            }

            if (excepcion != null) {
                throw excepcion;
            }

            return seguimiento(
                    idSeguimiento);
        }

        private static SeguimientoPaciente seguimiento(
                int id) {

            return new SeguimientoPaciente(
                    id,
                    1,
                    "medico",
                    "RX",
                    "control",
                    "NORMAL",
                    6,
                    LocalDate.now(),
                    List.of());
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
                            Rol.PACIENTE));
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

        @Override public Rol consultarRol(String usuario){ return Rol.PACIENTE; }
        @Override public java.util.Map<String,Rol> listarUsuarios(){ return java.util.Map.of(); }
        @Override public Rol cambiarRol(String a,String b,Rol c){ return c; }
        @Override public java.util.Set<Permiso> consultarPermisos(Rol rol){ return java.util.Set.of(); }
        @Override public java.util.Set<Permiso> concederPermiso(Rol rol, Permiso permiso){ return java.util.Set.of(); }
        @Override public java.util.Set<Permiso> retirarPermiso(Rol rol, Permiso permiso){ return java.util.Set.of(); }
    }

    @BeforeEach
    void preparar()
            throws IOException {

        servicio = new ServicioStub();
        auth = new AuthStub();
        roles = new RolesStub();

        servidor =
                ConsultaSeguimientoHttpServer.crearServidor(
                        0,
                        servicio,
                        auth,
                        roles,
                        Clock.fixed(
                                LocalDate.of(2026, 1, 1)
                                        .atStartOfDay(
                                                ZoneId.systemDefault())
                                        .toInstant(),
                                ZoneId.systemDefault()));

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
                                "paciente.demo:demo"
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
                                        + "/seguimiento-paciente")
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
                                        + "/seguimiento-paciente/x")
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
                                        + "/seguimiento-paciente/mis-seguimientos")
                                .openConnection();

        assertEquals(
                401,
                c.getResponseCode());
    }

    @Test
    void autenticacionIncorrecta()
            throws Exception {

        auth.autenticado = false;

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/seguimiento-paciente/mis-seguimientos")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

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
                                        + "/seguimiento-paciente/mis-seguimientos")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                403,
                c.getResponseCode());
    }

    @Test
    void misSeguimientos()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/seguimiento-paciente/mis-seguimientos")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                200,
                c.getResponseCode());
    }

    @Test
    void seguimiento()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/seguimiento-paciente/seguimiento?id=1")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                200,
                c.getResponseCode());
    }

    @Test
    void seguimientoIdInvalido()
            throws Exception {

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/seguimiento-paciente/seguimiento?id=abc")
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
                                        + "/seguimiento-paciente/mis-seguimientos")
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
                                        + "/seguimiento-paciente/mis-seguimientos")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                "Basic " + token);

        assertEquals(
                401,
                c.getResponseCode());
    }

    @Test
    void excepcionDatosInvalidos()
            throws Exception {

        servicio.excepcion =
                new SeguimientoPacienteException(
                        SeguimientoPacienteException.Codigo.DATOS_INVALIDOS,
                        "error");

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/seguimiento-paciente/mis-seguimientos")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                400,
                c.getResponseCode());
    }

    @Test
    void excepcionSinPaciente()
            throws Exception {

        servicio.excepcion =
                new SeguimientoPacienteException(
                        SeguimientoPacienteException.Codigo.SIN_PACIENTE,
                        "error");

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/seguimiento-paciente/mis-seguimientos")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                403,
                c.getResponseCode());
    }

    @Test
    void excepcionNoEncontrado()
            throws Exception {

        servicio.excepcion =
                new SeguimientoPacienteException(
                        SeguimientoPacienteException.Codigo.NO_ENCONTRADO,
                        "error");

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/seguimiento-paciente/mis-seguimientos")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                404,
                c.getResponseCode());
    }

    @Test
    void excepcionServicioNoDisponible()
            throws Exception {

        servicio.excepcion =
                new SeguimientoPacienteException(
                        SeguimientoPacienteException.Codigo.SERVICIO_NO_DISPONIBLE,
                        "error");

        HttpURLConnection c =
                (HttpURLConnection)
                        new URL(
                                "http://127.0.0.1:"
                                        + puerto
                                        + "/seguimiento-paciente/mis-seguimientos")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                503,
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
                                        + "/seguimiento-paciente/mis-seguimientos")
                                .openConnection();

        c.setRequestProperty(
                "Authorization",
                auth());

        assertEquals(
                500,
                c.getResponseCode());
    }

    @Test
    void crearServidor()
            throws Exception {

        HttpServer server =
                ConsultaSeguimientoHttpServer.crearServidor(
                        0);

        assertNotNull(
                server);

        server.stop(0);
    }

    @Test
void seguimientoSinId()
        throws Exception {

    HttpURLConnection c =
            (HttpURLConnection)
                    new URL(
                            "http://127.0.0.1:"
                                    + puerto
                                    + "/seguimiento-paciente/seguimiento")
                            .openConnection();

    c.setRequestProperty(
            "Authorization",
            auth());

    assertEquals(
            400,
            c.getResponseCode());
}

@Test
void authorizationNoBasic()
        throws Exception {

    HttpURLConnection c =
            (HttpURLConnection)
                    new URL(
                            "http://127.0.0.1:"
                                    + puerto
                                    + "/seguimiento-paciente/mis-seguimientos")
                            .openConnection();

    c.setRequestProperty(
            "Authorization",
            "Bearer token");

    assertEquals(
            401,
            c.getResponseCode());
}

@Test
void metodoIncorrecto()
        throws Exception {

    HttpURLConnection c =
            (HttpURLConnection)
                    new URL(
                            "http://127.0.0.1:"
                                    + puerto
                                    + "/seguimiento-paciente")
                            .openConnection();

    c.setRequestMethod(
            "POST");

    assertEquals(
            404,
            c.getResponseCode());
}

@Test
void main()
        throws Exception {

    System.setProperty(
            "seguimientopaciente.puerto",
            "0");

    Thread t =
            new Thread(
                    () -> {
                        try {
                            ConsultaSeguimientoHttpServer.main(
                                    new String[0]);
                        } catch (Exception e) {
                        }
                    });

    t.setDaemon(true);

    t.start();

    Thread.sleep(200);
}

@Test
void formatearSeguimientoActivo()
{
    SeguimientoPaciente s =
            new SeguimientoPaciente(
                    1,
                    10,
                    "medico",
                    "RX",
                    "control",
                    "NORMAL",
                    1,
                    LocalDate.now(),
                    List.of(
                            new RevisionPaciente(
                                    1,
                                    LocalDate.now().plusDays(5),
                                    null)));

    String texto =
            ConsultaSeguimientoHttpServer.formatear(
                    s,
                    LocalDate.now());

    assertTrue(
            texto.contains("ACTIVO"));

    assertTrue(
            texto.contains("1 mes"));

    assertTrue(
            texto.contains("solicitud pendiente"));
}

@Test
void formatearListaVacia() {

    String texto =
            ConsultaSeguimientoHttpServer.formatearLista(
                    List.of(),
                    LocalDate.now());

    assertEquals(
            "No tiene ningún seguimiento prescrito.",
            texto);
}

@Test
void formatearPeriodicidadSingular() {

    SeguimientoPaciente seguimiento =
            new SeguimientoPaciente(
                    1,
                    10,
                    "medico",
                    "RX",
                    "control",
                    "NORMAL",
                    1,
                    LocalDate.now(),
                    List.of(
                            new RevisionPaciente(
                                    1,
                                    LocalDate.now().plusDays(5),
                                    null)));

    String texto =
            ConsultaSeguimientoHttpServer.formatear(
                    seguimiento,
                    LocalDate.now());

    assertTrue(
            texto.contains("cada 1 mes"));
}

@Test
void formatearPeriodicidadPlural() {

    SeguimientoPaciente seguimiento =
            new SeguimientoPaciente(
                    1,
                    10,
                    "medico",
                    "RX",
                    "control",
                    "NORMAL",
                    6,
                    LocalDate.now(),
                    List.of(
                            new RevisionPaciente(
                                    1,
                                    LocalDate.now().plusDays(5),
                                    null)));

    String texto =
            ConsultaSeguimientoHttpServer.formatear(
                    seguimiento,
                    LocalDate.now());

    assertTrue(
            texto.contains("cada 6 meses"));
}

@Test
void proximaRevisionDisponible() {

    SeguimientoPaciente seguimiento =
            new SeguimientoPaciente(
                    1,
                    10,
                    "medico",
                    "RX",
                    "control",
                    "NORMAL",
                    6,
                    LocalDate.now(),
                    List.of(
                            new RevisionPaciente(
                                    1,
                                    LocalDate.now().plusDays(30),
                                    null)));

    String texto =
            ConsultaSeguimientoHttpServer.formatear(
                    seguimiento,
                    LocalDate.now());

    assertTrue(
            texto.contains(
                    "Próxima revisión:"));
}

@Test
void sinProximaRevision() {

    SeguimientoPaciente seguimiento =
            new SeguimientoPaciente(
                    1,
                    10,
                    "medico",
                    "RX",
                    "control",
                    "NORMAL",
                    6,
                    LocalDate.now(),
                    List.of(
                            new RevisionPaciente(
                                    1,
                                    LocalDate.now().minusDays(10),
                                    null)));

    String texto =
            ConsultaSeguimientoHttpServer.formatear(
                    seguimiento,
                    LocalDate.now());

    assertTrue(
            texto.contains(
                    "ninguna, el seguimiento ha terminado"));
}

@Test
void revisionFechaPasada() {

    SeguimientoPaciente seguimiento =
            new SeguimientoPaciente(
                    1,
                    10,
                    "medico",
                    "RX",
                    "control",
                    "NORMAL",
                    6,
                    LocalDate.now(),
                    List.of(
                            new RevisionPaciente(
                                    1,
                                    LocalDate.now().minusDays(1),
                                    null)));

    String texto =
            ConsultaSeguimientoHttpServer.formatear(
                    seguimiento,
                    LocalDate.now());

    assertTrue(
            texto.contains(
                    "fecha pasada"));
}

@Test
void revisionSolicitudRegistrada() {

    SeguimientoPaciente seguimiento =
            new SeguimientoPaciente(
                    1,
                    10,
                    "medico",
                    "RX",
                    "control",
                    "NORMAL",
                    6,
                    LocalDate.now(),
                    List.of(
                            new RevisionPaciente(
                                    1,
                                    LocalDate.now().plusDays(1),
                                    25)));

    String texto =
            ConsultaSeguimientoHttpServer.formatear(
                    seguimiento,
                    LocalDate.now());

    assertTrue(
            texto.contains(
                    "solicitud registrada"));
}

@Test
void revisionSolicitudPendiente() {

    SeguimientoPaciente seguimiento =
            new SeguimientoPaciente(
                    1,
                    10,
                    "medico",
                    "RX",
                    "control",
                    "NORMAL",
                    6,
                    LocalDate.now(),
                    List.of(
                            new RevisionPaciente(
                                    1,
                                    LocalDate.now().plusDays(1),
                                    null)));

    String texto =
            ConsultaSeguimientoHttpServer.formatear(
                    seguimiento,
                    LocalDate.now());

    assertTrue(
            texto.contains(
                    "solicitud pendiente de registrar"));
}

}