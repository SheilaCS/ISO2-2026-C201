package com.sescam.radiodiagnostico.informesoperativos;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

class FuentesOperativasHttpTest {

    private HttpServer agendas;
    private HttpServer citas;
    private HttpServer espera;

    private FuentesOperativasHttp fuentes;

    @BeforeEach
    void preparar()
            throws IOException {

        agendas =
                HttpServer.create(
                        new InetSocketAddress(
                                "127.0.0.1",
                                0),
                        0);

        agendas.createContext(
                "/agendas/consultar",
                e -> {

                    String texto =
                            """
                            Horario 1 | Fecha: 2026-01-10 | Inicio: 09:00 | Fin: 10:00
                            """;

                    byte[] bytes =
                            texto.getBytes();

                    e.sendResponseHeaders(
                            200,
                            bytes.length);

                    e.getResponseBody()
                            .write(bytes);

                    e.close();
                });

        agendas.start();

        citas =
                HttpServer.create(
                        new InetSocketAddress(
                                "127.0.0.1",
                                0),
                        0);

        citas.createContext(
                "/citas/consultar",
                e -> {

                    String query =
                            e.getRequestURI()
                                    .getQuery();

                    if (query.contains("id=1")) {

                        String texto =
                                """
                                ID solicitud: 10
                                Fecha: 2026-01-10
                                Hora: 09:30
                                Estado: CONFIRMADA
                                """;

                        byte[] bytes =
                                texto.getBytes();

                        e.sendResponseHeaders(
                                200,
                                bytes.length);

                        e.getResponseBody()
                                .write(bytes);

                    } else {

                        byte[] bytes =
                                "No existe una cita"
                                        .getBytes();

                        e.sendResponseHeaders(
                                200,
                                bytes.length);

                        e.getResponseBody()
                                .write(bytes);
                    }

                    e.close();
                });

        citas.start();

        espera =
                HttpServer.create(
                        new InetSocketAddress(
                                "127.0.0.1",
                                0),
                        0);

        espera.createContext(
                "/listaespera",
                e -> {

                    String texto =
                            """
                            1;10;RX;URGENTE;2026-01-01
                            """;

                    byte[] bytes =
                            texto.getBytes();

                    e.sendResponseHeaders(
                            200,
                            bytes.length);

                    e.getResponseBody()
                            .write(bytes);

                    e.close();
                });

        espera.start();

        fuentes =
                new FuentesOperativasHttp(
                        "http://127.0.0.1:"
                                + agendas.getAddress().getPort()
                                + "/agendas",
                        "http://127.0.0.1:"
                                + citas.getAddress().getPort()
                                + "/citas",
                        "http://127.0.0.1:"
                                + espera.getAddress().getPort()
                                + "/listaespera",
                        20);
    }

    @AfterEach
    void finalizar() {

        agendas.stop(0);
        citas.stop(0);
        espera.stop(0);
    }

    @Test
    void horariosCorrectos() {

        List<HorarioAgenda> horarios =
                fuentes.horariosDe(1);

        assertEquals(
                1,
                horarios.size());

        assertEquals(
                1,
                horarios.get(0).idHorario());
    }

    @Test
    void citasCorrectas() {

        List<CitaOperativa> citas =
                fuentes.citas();

        assertEquals(
                1,
                citas.size());

        assertEquals(
                10,
                citas.get(0).idSolicitud());
    }

    @Test
    void listaEsperaCorrecta() {

        List<SolicitudPendiente> lista =
                fuentes.listaEspera(
                        "Basic demo");

        assertEquals(
                1,
                lista.size());

        assertEquals(
                "URGENTE",
                lista.get(0).prioridad());
    }

    @Test
    void servidorAgendasNoDisponible() {

        agendas.stop(0);

        assertThrows(
                IllegalStateException.class,
                () -> fuentes.horariosDe(
                        1));
    }

    @Test
    void servidorCitasNoDisponible() {

        citas.stop(0);

        assertThrows(
                IllegalStateException.class,
                () -> fuentes.citas());
    }

    @Test
    void servidorListaEsperaNoDisponible() {

        espera.stop(0);

        assertThrows(
                IllegalStateException.class,
                () -> fuentes.listaEspera(
                        "Basic demo"));
    }

    @Test
void cubrirComprobar_Error401y500() throws Exception {
    Method comprobar = FuentesOperativasHttp.class.getDeclaredMethod("comprobar", HttpResponse.class, String.class);
    comprobar.setAccessible(true);

    // Creamos un HttpResponse falso usando Proxy Dinámico
    HttpResponse<String> fake401 = (HttpResponse<String>) Proxy.newProxyInstance(
            HttpResponse.class.getClassLoader(),
            new Class<?>[]{HttpResponse.class},
            (proxy, method, args) -> {
                if (method.getName().equals("statusCode")) return 401;
                return null; // Para otros métodos
            }
    );

    Exception ex = assertThrows(Exception.class, () -> comprobar.invoke(null, fake401, "citas"));
    assertEquals("El servidor de citas ha rechazado al usuario (401)", ex.getCause().getMessage());

    // Probamos el 500
    HttpResponse<String> fake500 = (HttpResponse<String>) Proxy.newProxyInstance(
            HttpResponse.class.getClassLoader(),
            new Class<?>[]{HttpResponse.class},
            (proxy, method, args) -> {
                if (method.getName().equals("statusCode")) return 500;
                return null;
            }
    );
    ex = assertThrows(Exception.class, () -> comprobar.invoke(null, fake500, "citas"));
    assertEquals("Servidor de citas no disponible", ex.getCause().getMessage());
}

@Test
void cubrirGrupo_NoEncuentraPatron() throws Exception {
    Method grupo = FuentesOperativasHttp.class.getDeclaredMethod("grupo", Pattern.class, String.class, String.class);
    grupo.setAccessible(true);

    Exception ex = assertThrows(Exception.class, () -> {
        grupo.invoke(null, Pattern.compile("HOLA (.*)"), "ADIOS", "citas");
    });
    assertEquals("Respuesta no válida del servidor de citas", ex.getCause().getMessage());
}

@Test
void constructorPorDefecto() {
    // Simplemente instanciamos para que se ejecute el bloque de Integer.getInteger
    FuentesOperativasHttp fuente = new FuentesOperativasHttp();
    assertNotNull(fuente);
}
}