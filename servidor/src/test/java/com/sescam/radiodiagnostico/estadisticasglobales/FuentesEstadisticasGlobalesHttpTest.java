package com.sescam.radiodiagnostico.estadisticasglobales;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FuentesEstadisticasGlobalesHttpTest {

    private HttpServer servidor;
    private FuentesEstadisticasGlobalesHttp fuentes;

    private String url;
    private String respuesta;
    private int codigo;

    private String ultimaRuta;
    private String ultimaConsulta;
    private String ultimaAutorizacion;

    private static final LocalDate DESDE =
            LocalDate.of(2026, 1, 1);

    private static final LocalDate HASTA =
            LocalDate.of(2026, 12, 31);

    private static final String AUTORIZACION =
            "Basic " + Base64.getEncoder().encodeToString(
                    "admin.demo:demo".getBytes(
                            StandardCharsets.UTF_8));

    @BeforeEach
    void preparar() throws IOException {

        codigo = 200;
        respuesta = "";

        servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        servidor.createContext("/", peticion -> {

            ultimaRuta = peticion.getRequestURI().getPath();

            ultimaConsulta =
                    peticion.getRequestURI().getQuery();

            ultimaAutorizacion = peticion
                    .getRequestHeaders()
                    .getFirst("Authorization");

            byte[] contenido = respuesta.getBytes(
                    StandardCharsets.UTF_8);

            peticion.sendResponseHeaders(
                    codigo, contenido.length);

            try (var salida = peticion.getResponseBody()) {

                salida.write(contenido);
            }

            peticion.close();
        });

        servidor.start();

        url = "http://127.0.0.1:"
                + servidor.getAddress().getPort();

        fuentes = crearFuentes("1,2");
    }

    private FuentesEstadisticasGlobalesHttp crearFuentes(
            String medicos) {

        return new FuentesEstadisticasGlobalesHttp(
                url + "/seguridad",
                url + "/roles",
                url + "/estadisticas",
                url + "/informes-operativos",
                medicos);
    }

    @AfterEach
    void finalizar() {

        servidor.stop(0);
    }

    @Test
    void constructorPorDefecto() {

        assertNotNull(
                new FuentesEstadisticasGlobalesHttp());
    }

    @Test
    void administradorValido() {

        respuesta = "usuario=admin.demo&rol=ADMINISTRADOR";

        assertTrue(fuentes.esAdministrador(AUTORIZACION));

        assertEquals("/roles/usuarios", ultimaRuta);

        assertEquals("usuario=admin.demo", ultimaConsulta);

        assertEquals(AUTORIZACION, ultimaAutorizacion);
    }

    @Test
    void usuarioNoAdministrador() {

        respuesta = "usuario=medico.demo&rol=MEDICO";

        assertFalse(fuentes.esAdministrador(AUTORIZACION));
    }

    @Test
    void autorizacionNula() {

        assertFalse(fuentes.esAdministrador(null));
    }

    @Test
    void autorizacionVacia() {

        assertFalse(fuentes.esAdministrador(""));
    }

    @Test
    void autorizacionIncorrecta() {

        assertFalse(
                fuentes.esAdministrador("Bearer prueba"));
    }

    @Test
    void base64Incorrecto() {

        assertFalse(
                fuentes.esAdministrador("Basic !!!"));
    }

    @Test
    void credencialesSinSeparador() {

        String credenciales = "Basic "
                + Base64.getEncoder().encodeToString(
                        "administrador".getBytes(
                                StandardCharsets.UTF_8));

        assertFalse(
                fuentes.esAdministrador(credenciales));
    }

    @Test
    void credencialesSinUsuario() {

        String credenciales = "Basic "
                + Base64.getEncoder().encodeToString(
                        ":demo".getBytes(
                                StandardCharsets.UTF_8));

        assertFalse(
                fuentes.esAdministrador(credenciales));
    }

    @Test
    void administradorSinPermiso() {

        codigo = 403;

        assertFalse(
                fuentes.esAdministrador(AUTORIZACION));
    }

    @Test
    void administradorNoAutenticado() {

        codigo = 401;

        assertFalse(
                fuentes.esAdministrador(AUTORIZACION));
    }

    @Test
    void respuestaSinRol() {

        respuesta = "usuario=admin.demo";

        assertFalse(
                fuentes.esAdministrador(AUTORIZACION));
    }

    @Test
    void consultarEstadisticasMedicas() {

        respuesta = "totalSolicitudes=10"
                + "&realizadas=8&conIncidencia=2";

        var resultado = fuentes.obtenerEstadisticasMedicas(
                AUTORIZACION, DESDE, HASTA);

        assertAll(

            () -> assertEquals(
                    10, resultado.totalSolicitudes()),

            () -> assertEquals(
                    8, resultado.realizadas()),

            () -> assertEquals(
                    2, resultado.conIncidencia()),

            () -> assertEquals(
                    "/estadisticas/globales", ultimaRuta),

            () -> assertEquals(
                    "desde=2026-01-01&hasta=2026-12-31",
                    ultimaConsulta)
        );
    }

    @Test
    void consultarOcupacion() {

        respuesta = "totalHorarios=20"
                + "&totalOcupados=15"
                + "&porcentaje=75.0"
                + "&alcance=MEDICOS_INDICADOS"
                + "&metodo=COINCIDENCIA_HORARIA";

        var resultado = fuentes.obtenerOcupacion(
                AUTORIZACION, DESDE, HASTA);

        assertAll(

            () -> assertEquals(20,
                    resultado.totalHorarios()),

            () -> assertEquals(15,
                    resultado.totalOcupados()),

            () -> assertEquals(75.0,
                    resultado.porcentaje(), 0.001),

            () -> assertEquals("MEDICOS_INDICADOS",
                    resultado.alcance()),

            () -> assertEquals("COINCIDENCIA_HORARIA",
                    resultado.metodo()),

            () -> assertEquals(
                    "/informes-operativos/globales/ocupacion",
                    ultimaRuta),

            () -> assertTrue(
                    ultimaConsulta.contains("medicos=1,2"))
        );
    }

    @Test
    void ocupacionSinMedicos() {

        var fuente = crearFuentes("");

        assertThrows(IllegalStateException.class,
                () -> fuente.obtenerOcupacion(
                        AUTORIZACION, DESDE, HASTA));
    }

    @Test
    void ocupacionMedicosNulos() {

        var fuente = crearFuentes(null);

        assertThrows(IllegalStateException.class,
                () -> fuente.obtenerOcupacion(
                        AUTORIZACION, DESDE, HASTA));
    }

    @Test
    void consultarCancelaciones() {

        respuesta = "total=10&canceladas=2"
                + "&cambiosSolicitados=1";

        var resultado = fuentes.obtenerCancelaciones(
                AUTORIZACION, DESDE, HASTA);

        assertEquals(10, resultado.total());
        assertEquals(2, resultado.canceladas());
        assertEquals(1, resultado.cambiosSolicitados());

        assertEquals(
                "/informes-operativos/globales/cancelaciones",
                ultimaRuta);
    }

    @Test
    void consultarEsperas() {

        respuesta = "fecha=2026-12-06"
                + "&total=5"
                + "&mediaDias=4.5"
                + "&maximoDias=10";

        var resultado =
                fuentes.obtenerEsperas(AUTORIZACION);

        assertEquals(
                LocalDate.of(2026, 12, 6),
                resultado.fecha());

        assertEquals(5, resultado.total());

        assertEquals(4.5,
                resultado.mediaDias(), 0.001);

        assertEquals(10, resultado.maximoDias());

        assertEquals(
                "/informes-operativos/globales/esperas",
                ultimaRuta);
    }

    @Test
    void consultarAuditoria() {

        respuesta = "2026-01-01 | Acceso PERMITIDO\n"
                + "\n"
                + "2026-01-02 | Acceso DENEGADO";

        List<String> registros =
                fuentes.obtenerAuditoria(AUTORIZACION);

        assertEquals(2, registros.size());

        assertEquals("/seguridad/logs", ultimaRuta);
    }

    @Test
    void auditoriaVacia() {

        respuesta = "";

        assertTrue(fuentes.obtenerAuditoria(
                AUTORIZACION).isEmpty());
    }

    @Test
    void auditoriaSinRegistros() {

        respuesta = "No hay registros de auditoría.";

        assertTrue(fuentes.obtenerAuditoria(
                AUTORIZACION).isEmpty());
    }

    @Test
    void consultaSinAutorizacion() {

        respuesta = "";

        assertTrue(
                fuentes.obtenerAuditoria(null).isEmpty());

        assertNull(ultimaAutorizacion);
    }

    @Test
    void consultaAutorizacionVacia() {

        respuesta = "";

        assertTrue(
                fuentes.obtenerAuditoria("").isEmpty());

        assertNull(ultimaAutorizacion);
    }

    @Test
    void respuestaNoAutorizada() {

        codigo = 401;

        assertThrows(SecurityException.class,
                () -> fuentes.obtenerAuditoria(
                        AUTORIZACION));
    }

    @Test
    void respuestaProhibida() {

        codigo = 403;

        assertThrows(SecurityException.class,
                () -> fuentes.obtenerAuditoria(
                        AUTORIZACION));
    }

    @Test
    void errorDelServidor() {

        codigo = 500;

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerAuditoria(
                        AUTORIZACION));
    }

    @Test
    void campoAusente() {

        respuesta = "totalSolicitudes=10&realizadas=8";

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerEstadisticasMedicas(
                        AUTORIZACION, DESDE, HASTA));
    }

    @Test
    void campoVacio() {

        respuesta = "totalSolicitudes="
                + "&realizadas=8&conIncidencia=2";

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerEstadisticasMedicas(
                        AUTORIZACION, DESDE, HASTA));
    }

    @Test
    void enteroIncorrecto() {

        respuesta = "totalSolicitudes=abc"
                + "&realizadas=8&conIncidencia=2";

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerEstadisticasMedicas(
                        AUTORIZACION, DESDE, HASTA));
    }

    @Test
    void decimalIncorrecto() {

        respuesta = "fecha=2026-12-06"
                + "&total=5&mediaDias=abc&maximoDias=10";

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerEsperas(AUTORIZACION));
    }

    @Test
    void decimalNoFinito() {

        respuesta = "fecha=2026-12-06"
                + "&total=5&mediaDias=NaN&maximoDias=10";

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerEsperas(AUTORIZACION));
    }

    @Test
    void ignorarParametroIncorrecto() {

        respuesta = "incorrecto&total=10"
                + "&canceladas=2&cambiosSolicitados=1";

        assertEquals(10,
                fuentes.obtenerCancelaciones(
                        AUTORIZACION, DESDE, HASTA).total());
    }

    @Test
    void servidorNoDisponible() {

        servidor.stop(0);

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerAuditoria(
                        AUTORIZACION));
    }

    @Test
    void consultaInterrumpida() {

        Thread.currentThread().interrupt();

        try {

            assertThrows(IllegalStateException.class,
                    () -> fuentes.obtenerAuditoria(
                            AUTORIZACION));

            assertTrue(
                    Thread.currentThread().isInterrupted());

        } finally {

            Thread.interrupted();
        }
    }
}