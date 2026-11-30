package com.sescam.radiodiagnostico.estadosolicitudes;

import java.io.IOException;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

class FuentesEstadoHttpTest {

    private HttpServer servidor;

    private FuentesEstadoHttp fuentes;

    private String baseUrl;

    @BeforeEach
    void preparar()
            throws IOException {

        servidor = HttpServer.create(
                new InetSocketAddress(
                        "127.0.0.1",
                        0),
                0);

        servidor.createContext(
                "/solicitudes/consultar",
                e -> {

                    String respuesta =
                            "Paciente: 10\n"
                            + "Solicitud válida";

                    byte[] bytes =
                            respuesta.getBytes(
                                    StandardCharsets.UTF_8);

                    e.sendResponseHeaders(
                            200,
                            bytes.length);

                    e.getResponseBody()
                            .write(bytes);

                    e.close();
                });

        servidor.createContext(
                "/citas/paciente",
                e -> {

                    String respuesta =
                            "Cita 1 | prueba";

                    byte[] bytes =
                            respuesta.getBytes(
                                    StandardCharsets.UTF_8);

                    e.sendResponseHeaders(
                            200,
                            bytes.length);

                    e.getResponseBody()
                            .write(bytes);

                    e.close();
                });

        servidor.createContext(
                "/citas/consultar",
                e -> {

                    String respuesta =
                            "ID solicitud: 1\n"
                            + "Fecha: 2026-01-01\n"
                            + "Hora: 10:00\n"
                            + "Estado: PROGRAMADA";

                    byte[] bytes =
                            respuesta.getBytes(
                                    StandardCharsets.UTF_8);

                    e.sendResponseHeaders(
                            200,
                            bytes.length);

                    e.getResponseBody()
                            .write(bytes);

                    e.close();
                });

        servidor.createContext(
                "/realizaciones",
                e -> {

                    String respuesta =
                            "fechaRealizacion=2026-01-01"
                            + "&estado=COMPLETADA";

                    byte[] bytes =
                            respuesta.getBytes(
                                    StandardCharsets.UTF_8);

                    e.sendResponseHeaders(
                            200,
                            bytes.length);

                    e.getResponseBody()
                            .write(bytes);

                    e.close();
                });

        servidor.createContext(
                "/agendas/consultar",
                e -> {

                    String respuesta =
                            "AGENDA MEDICO";

                    byte[] bytes =
                            respuesta.getBytes(
                                    StandardCharsets.UTF_8);

                    e.sendResponseHeaders(
                            200,
                            bytes.length);

                    e.getResponseBody()
                            .write(bytes);

                    e.close();
                });

        servidor.start();

        int puerto =
                servidor.getAddress()
                        .getPort();

        baseUrl =
                "http://127.0.0.1:" + puerto;

        fuentes =
                new FuentesEstadoHttp(
                        baseUrl + "/solicitudes",
                        baseUrl + "/citas",
                        baseUrl + "/realizaciones",
                        baseUrl + "/agendas");
    }

    @AfterEach
    void finalizar() {

        servidor.stop(0);
    }

    @Test
    void constructorPorDefecto() {

        FuentesEstadoHttp f =
                new FuentesEstadoHttp();

        assertNotNull(
                f);
    }

    @Test
    void constructorParametrizado() {

        assertNotNull(
                fuentes);
    }

    @Test
    void consultarSolicitud()
            throws Exception {

        Optional<SolicitudConsultada> resultado =
                fuentes.consultarSolicitud(
                        1,
                        "Basic demo");

        assertTrue(
                resultado.isPresent());

        assertEquals(
                10,
                resultado.get()
                        .idPaciente());
    }

    @Test
    void citasPaciente()
            throws Exception {

        List<CitaSolicitud> citas =
                fuentes.citasDePaciente(
                        10);

        assertEquals(
                1,
                citas.size());

        assertEquals(
                1,
                citas.get(0)
                        .idSolicitud());
    }

    @Test
    void realizacion()
            throws Exception {

        Optional<RealizacionSolicitud> r =
                fuentes.realizacionDeCita(
                        1,
                        "Basic demo");

        assertTrue(
                r.isPresent());

        assertEquals(
                "COMPLETADA",
                r.get()
                        .estado());
    }

    @Test
    void agenda()
            throws Exception {

        String agenda =
                fuentes.agendaDeMedico(
                        1);

        assertEquals(
                "AGENDA MEDICO",
                agenda);
    }

    @Test
void consultarSolicitudInexistente()
        throws Exception {

    servidor.stop(0);

    servidor = HttpServer.create(
            new InetSocketAddress(
                    "127.0.0.1",
                    0),
            0);

    servidor.createContext(
            "/solicitudes/consultar",
            e -> {
                e.sendResponseHeaders(
                        404,
                        -1);
                e.close();
            });

    servidor.start();

    int puerto =
            servidor.getAddress()
                    .getPort();

    FuentesEstadoHttp fuentes404 =
            new FuentesEstadoHttp(
                    "http://127.0.0.1:" + puerto + "/solicitudes",
                    "http://127.0.0.1:" + puerto + "/citas",
                    "http://127.0.0.1:" + puerto + "/realizaciones",
                    "http://127.0.0.1:" + puerto + "/agendas");

    Optional<SolicitudConsultada> resultado =
            fuentes404.consultarSolicitud(
                    999,
                    null);

    assertTrue(
            resultado.isEmpty());
}

@Test
void realizacionNoExiste()
        throws Exception {

    servidor.stop(0);

    servidor = HttpServer.create(
            new InetSocketAddress(
                    "127.0.0.1",
                    0),
            0);

    servidor.createContext(
            "/realizaciones",
            e -> {
                e.sendResponseHeaders(
                        404,
                        -1);
                e.close();
            });

    servidor.start();

    int puerto =
            servidor.getAddress()
                    .getPort();

    FuentesEstadoHttp fuentes404 =
            new FuentesEstadoHttp(
                    "http://127.0.0.1:" + puerto + "/solicitudes",
                    "http://127.0.0.1:" + puerto + "/citas",
                    "http://127.0.0.1:" + puerto + "/realizaciones",
                    "http://127.0.0.1:" + puerto + "/agendas");

    Optional<RealizacionSolicitud> resultado =
            fuentes404.realizacionDeCita(
                    1,
                    null);

    assertTrue(
            resultado.isEmpty());
}

@Test
void consultarSolicitudRespuestaInvalida()
        throws Exception {

    servidor.stop(0);

    servidor = HttpServer.create(
            new InetSocketAddress(
                    "127.0.0.1",
                    0),
            0);

    servidor.createContext(
            "/solicitudes/consultar",
            e -> {

                byte[] bytes =
                        "Texto incorrecto"
                                .getBytes(
                                        StandardCharsets.UTF_8);

                e.sendResponseHeaders(
                        200,
                        bytes.length);

                e.getResponseBody()
                        .write(bytes);

                e.close();
            });

    servidor.start();

    int puerto =
            servidor.getAddress()
                    .getPort();

    FuentesEstadoHttp fuentesError =
            new FuentesEstadoHttp(
                    "http://127.0.0.1:" + puerto + "/solicitudes",
                    "http://127.0.0.1:" + puerto + "/citas",
                    "http://127.0.0.1:" + puerto + "/realizaciones",
                    "http://127.0.0.1:" + puerto + "/agendas");

    assertThrows(
            IllegalStateException.class,
            () -> fuentesError.consultarSolicitud(
                    1,
                    null));
}

@Test
void agenda401()
        throws Exception {

    servidor.stop(0);

    servidor = HttpServer.create(
            new InetSocketAddress(
                    "127.0.0.1",
                    0),
            0);

    servidor.createContext(
            "/agendas/consultar",
            e -> {
                e.sendResponseHeaders(
                        401,
                        -1);
                e.close();
            });

    servidor.start();

    int puerto =
            servidor.getAddress()
                    .getPort();

    FuentesEstadoHttp fuentes401 =
            new FuentesEstadoHttp(
                    "http://127.0.0.1:" + puerto + "/solicitudes",
                    "http://127.0.0.1:" + puerto + "/citas",
                    "http://127.0.0.1:" + puerto + "/realizaciones",
                    "http://127.0.0.1:" + puerto + "/agendas");

    assertThrows(
            IllegalStateException.class,
            () -> fuentes401.agendaDeMedico(
                    1));
}

@Test
void agenda403()
        throws Exception {

    servidor.stop(0);

    servidor = HttpServer.create(
            new InetSocketAddress(
                    "127.0.0.1",
                    0),
            0);

    servidor.createContext(
            "/agendas/consultar",
            e -> {
                e.sendResponseHeaders(
                        403,
                        -1);
                e.close();
            });

    servidor.start();

    int puerto =
            servidor.getAddress()
                    .getPort();

    FuentesEstadoHttp fuentes403 =
            new FuentesEstadoHttp(
                    "http://127.0.0.1:" + puerto + "/solicitudes",
                    "http://127.0.0.1:" + puerto + "/citas",
                    "http://127.0.0.1:" + puerto + "/realizaciones",
                    "http://127.0.0.1:" + puerto + "/agendas");

    assertThrows(
            IllegalStateException.class,
            () -> fuentes403.agendaDeMedico(
                    1));
}

@Test
void agenda500()
        throws Exception {

    servidor.stop(0);

    servidor = HttpServer.create(
            new InetSocketAddress(
                    "127.0.0.1",
                    0),
            0);

    servidor.createContext(
            "/agendas/consultar",
            e -> {
                e.sendResponseHeaders(
                        500,
                        -1);
                e.close();
            });

    servidor.start();

    int puerto =
            servidor.getAddress()
                    .getPort();

    FuentesEstadoHttp fuentes500 =
            new FuentesEstadoHttp(
                    "http://127.0.0.1:" + puerto + "/solicitudes",
                    "http://127.0.0.1:" + puerto + "/citas",
                    "http://127.0.0.1:" + puerto + "/realizaciones",
                    "http://127.0.0.1:" + puerto + "/agendas");

    assertThrows(
            IllegalStateException.class,
            () -> fuentes500.agendaDeMedico(
                    1));
}

@Test
void servidorNoDisponible() {

    FuentesEstadoHttp fuentesError =
            new FuentesEstadoHttp(
                    "http://127.0.0.1:65000/solicitudes",
                    "http://127.0.0.1:65000/citas",
                    "http://127.0.0.1:65000/realizaciones",
                    "http://127.0.0.1:65000/agendas");

    assertThrows(
            IllegalStateException.class,
            () -> fuentesError.agendaDeMedico(
                    1));
}

@Test
void grupoNoEncontrado()
        throws Exception {

    Method metodo =
            FuentesEstadoHttp.class
                    .getDeclaredMethod(
                            "grupo",
                            Pattern.class,
                            String.class);

    metodo.setAccessible(true);

    String resultado =
            (String) metodo.invoke(
                    null,
                    Pattern.compile("XYZ"),
                    "texto");

    assertEquals(
            "?",
            resultado);
}

@Test
void leerFormularioEntradaInvalida()
        throws Exception {

    Method metodo =
            FuentesEstadoHttp.class
                    .getDeclaredMethod(
                            "leerFormulario",
                            String.class);

    metodo.setAccessible(true);

    @SuppressWarnings("unchecked")
    Map<String,String> resultado =
            (Map<String,String>)
                    metodo.invoke(
                            null,
                            "textoSinIgual");

    assertTrue(
            resultado.isEmpty());
}

@Test
void citaSinSolicitudNoSeIncluye()
        throws Exception {

    servidor.stop(0);

    servidor = HttpServer.create(
            new InetSocketAddress(
                    "127.0.0.1",
                    0),
            0);

    servidor.createContext(
            "/citas/paciente",
            e -> {

                byte[] bytes =
                        "Cita 1 | prueba"
                                .getBytes(
                                        StandardCharsets.UTF_8);

                e.sendResponseHeaders(
                        200,
                        bytes.length);

                e.getResponseBody()
                        .write(bytes);

                e.close();
            });

    servidor.createContext(
            "/citas/consultar",
            e -> {

                byte[] bytes =
                        "SIN ID DE SOLICITUD"
                                .getBytes(
                                        StandardCharsets.UTF_8);

                e.sendResponseHeaders(
                        200,
                        bytes.length);

                e.getResponseBody()
                        .write(bytes);

                e.close();
            });

    servidor.start();

    int puerto =
            servidor.getAddress()
                    .getPort();

    FuentesEstadoHttp fuentes =
            new FuentesEstadoHttp(
                    "http://127.0.0.1:" + puerto + "/solicitudes",
                    "http://127.0.0.1:" + puerto + "/citas",
                    "http://127.0.0.1:" + puerto + "/realizaciones",
                    "http://127.0.0.1:" + puerto + "/agendas");

    List<CitaSolicitud> citas =
            fuentes.citasDePaciente(
                    1);

    assertTrue(
            citas.isEmpty());
}

@Test
void consultarSolicitudAutorizacionVacia()
        throws Exception {

    Optional<SolicitudConsultada> resultado =
            fuentes.consultarSolicitud(
                    1,
                    "");

    assertTrue(
            resultado.isPresent());
}

}