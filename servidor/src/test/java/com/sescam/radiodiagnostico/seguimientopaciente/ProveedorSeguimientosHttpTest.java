package com.sescam.radiodiagnostico.seguimientopaciente;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

class ProveedorSeguimientosHttpTest {

    private HttpServer servidor;

    private String baseUrl;

    private ProveedorSeguimientosHttp proveedor;

    @BeforeEach
    void preparar()
            throws IOException {

        servidor = HttpServer.create(
                new InetSocketAddress(
                        "127.0.0.1",
                        0),
                0);

        servidor.createContext(
                "/seguimientos",
                exchange -> {

                    String respuesta =
                            """
                            Seguimiento 1
                            Paciente: 10
                            Médico: medico.demo
                            Tipo de prueba: RX
                            Indicación clínica: Control
                            Prioridad: NORMAL
                            Periodicidad: cada 6 meses
                            Prescrito el: 2026-01-01
                            - Revisión 1: 2026-06-01 | solicitud 10
                            """;

                    byte[] bytes =
                            respuesta.getBytes();

                    exchange.sendResponseHeaders(
                            200,
                            bytes.length);

                    exchange.getResponseBody()
                            .write(bytes);

                    exchange.close();
                });

        servidor.start();

        int puerto =
                servidor.getAddress()
                        .getPort();

        baseUrl =
                "http://127.0.0.1:"
                        + puerto
                        + "/seguimientos";

        proveedor =
                new ProveedorSeguimientosHttp(
                        baseUrl,
                        "medico.demo",
                        "demo");
    }

    @AfterEach
    void finalizar() {

        servidor.stop(0);
    }

    @Test
    void constructorPorDefecto() {

        ProveedorSeguimientosHttp p =
                new ProveedorSeguimientosHttp();

        assertTrue(
                p != null);
    }

    @Test
    void constructorParametrizado() {

        assertTrue(
                proveedor != null);
    }

    @Test
    void seguimientosCorrectos() {

        List<SeguimientoPaciente> lista =
                proveedor.seguimientosDe(
                        10);

        assertEquals(
                1,
                lista.size());

        assertEquals(
                1,
                lista.get(0).id());

        assertEquals(
                10,
                lista.get(0).idPaciente());
    }

    @Test
    void leerVacio() {

        List<SeguimientoPaciente> lista =
                ProveedorSeguimientosHttp.leer(
                        "");

        assertTrue(
                lista.isEmpty());
    }

    @Test
    void leerUnSeguimiento() {

        List<SeguimientoPaciente> lista =
                ProveedorSeguimientosHttp.leer(
                        """
                        Seguimiento 1
                        Paciente: 5
                        Médico: demo
                        Tipo de prueba: TAC
                        Indicación clínica: control
                        Prioridad: ALTA
                        Periodicidad: cada 3 meses
                        Prescrito el: 2026-01-01
                        """);

        assertEquals(
                1,
                lista.size());

        assertEquals(
                1,
                lista.get(0).id());
    }

    @Test
    void leerDosSeguimientos() {

        List<SeguimientoPaciente> lista =
                ProveedorSeguimientosHttp.leer(
                        """
                        Seguimiento 1
                        Paciente: 5
                        Prescrito el: 2026-01-01

                        Seguimiento 2
                        Paciente: 7
                        Prescrito el: 2026-01-01
                        """);

        assertEquals(
                2,
                lista.size());
    }

    @Test
    void revisionConSolicitud() {

        List<SeguimientoPaciente> lista =
                ProveedorSeguimientosHttp.leer(
                        """
                        Seguimiento 1
                        Paciente: 5
                        Prescrito el: 2026-01-01
                        - Revisión 1: 2026-06-01 | solicitud 10
                        """);

        assertTrue(
                lista.get(0)
                        .revisiones()
                        .get(0)
                        .solicitudRegistrada());
    }

    @Test
    void revisionSinSolicitud() {

        List<SeguimientoPaciente> lista =
                ProveedorSeguimientosHttp.leer(
                        """
                        Seguimiento 1
                        Paciente: 5
                        Prescrito el: 2026-01-01
                        - Revisión 1: 2026-06-01 | pendiente
                        """);

        assertFalse(
                lista.get(0)
                        .revisiones()
                        .get(0)
                        .solicitudRegistrada());
    }

    @Test
    void fechaInvalida() {

        assertThrows(
                IllegalStateException.class,
                () -> ProveedorSeguimientosHttp.leer(
                        """
                        Seguimiento 1
                        Paciente: 5
                        Prescrito el: fecha_mal
                        """));
    }

    @Test
    void periodicidadNoReconocida() {

        List<SeguimientoPaciente> lista =
                ProveedorSeguimientosHttp.leer(
                        """
                        Seguimiento 1
                        Paciente: 5
                        Prescrito el: 2026-01-01
                        Periodicidad: desconocida
                        """);

        assertEquals(
                0,
                lista.get(0)
                        .mesesEntreRevisiones());
    }

    @Test
    void respuesta404()
            throws Exception {

        servidor.stop(0);

        servidor =
                HttpServer.create(
                        new InetSocketAddress(
                                "127.0.0.1",
                                0),
                        0);

        servidor.createContext(
                "/seguimientos",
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

        ProveedorSeguimientosHttp p =
                new ProveedorSeguimientosHttp(
                        "http://127.0.0.1:"
                                + puerto
                                + "/seguimientos",
                        "medico.demo",
                        "demo");

        assertThrows(
                IllegalStateException.class,
                () -> p.seguimientosDe(
                        1));
    }

    @Test
    void respuesta500()
            throws Exception {

        servidor.stop(0);

        servidor =
                HttpServer.create(
                        new InetSocketAddress(
                                "127.0.0.1",
                                0),
                        0);

        servidor.createContext(
                "/seguimientos",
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

        ProveedorSeguimientosHttp p =
                new ProveedorSeguimientosHttp(
                        "http://127.0.0.1:"
                                + puerto
                                + "/seguimientos",
                        "medico.demo",
                        "demo");

        assertThrows(
                IllegalStateException.class,
                () -> p.seguimientosDe(
                        1));
    }

    @Test
    void servidorNoDisponible() {

        ProveedorSeguimientosHttp p =
                new ProveedorSeguimientosHttp(
                        "http://127.0.0.1:65000/seguimientos",
                        "medico.demo",
                        "demo");

        assertThrows(
                IllegalStateException.class,
                () -> p.seguimientosDe(
                        1));
    }

    @Test
    void revisionRegistrada() {

        RevisionPaciente revision =
                new RevisionPaciente(
                        1,
                        LocalDate.now(),
                        10);

        assertTrue(
                revision.solicitudRegistrada());
    }

    @Test
    void revisionNoRegistrada() {

        RevisionPaciente revision =
                new RevisionPaciente(
                        1,
                        LocalDate.now(),
                        null);

        assertFalse(
                revision.solicitudRegistrada());
    }
}