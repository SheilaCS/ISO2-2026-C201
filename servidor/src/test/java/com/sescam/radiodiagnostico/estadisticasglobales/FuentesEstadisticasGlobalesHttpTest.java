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
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CDU21 · Servidor · Fuentes HTTP de estadísticas globales")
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
    @DisplayName("Constructor Por Defecto")
    void constructorPorDefecto() {

        assertNotNull(
                new FuentesEstadisticasGlobalesHttp());
    }

    @Test
    @DisplayName("Administrador Valido")
    void administradorValido() {

        respuesta = "usuario=admin.demo&rol=ADMINISTRADOR";

        assertTrue(fuentes.esAdministrador(AUTORIZACION));

        assertEquals("/roles/usuarios", ultimaRuta);

        assertEquals("usuario=admin.demo", ultimaConsulta);

        assertEquals(AUTORIZACION, ultimaAutorizacion);
    }

    @Test
    @DisplayName("Usuario No Administrador")
    void usuarioNoAdministrador() {

        respuesta = "usuario=medico.demo&rol=MEDICO";

        assertFalse(fuentes.esAdministrador(AUTORIZACION));
    }

    @Test
    @DisplayName("Autorizacion Nula")
    void autorizacionNula() {

        assertFalse(fuentes.esAdministrador(null));
    }

    @Test
    @DisplayName("Autorizacion Vacia")
    void autorizacionVacia() {

        assertFalse(fuentes.esAdministrador(""));
    }

    @Test
    @DisplayName("Autorizacion Incorrecta")
    void autorizacionIncorrecta() {

        assertFalse(
                fuentes.esAdministrador("Bearer prueba"));
    }

    @Test
    @DisplayName("Base64 Incorrecto")
    void base64Incorrecto() {

        assertFalse(
                fuentes.esAdministrador("Basic !!!"));
    }

    @Test
    @DisplayName("Credenciales Sin Separador")
    void credencialesSinSeparador() {

        String credenciales = "Basic "
                + Base64.getEncoder().encodeToString(
                        "administrador".getBytes(
                                StandardCharsets.UTF_8));

        assertFalse(
                fuentes.esAdministrador(credenciales));
    }

    @Test
    @DisplayName("Credenciales Sin Usuario")
    void credencialesSinUsuario() {

        String credenciales = "Basic "
                + Base64.getEncoder().encodeToString(
                        ":demo".getBytes(
                                StandardCharsets.UTF_8));

        assertFalse(
                fuentes.esAdministrador(credenciales));
    }

    @Test
    @DisplayName("Administrador Sin Permiso")
    void administradorSinPermiso() {

        codigo = 403;

        assertFalse(
                fuentes.esAdministrador(AUTORIZACION));
    }

    @Test
    @DisplayName("Administrador No Autenticado")
    void administradorNoAutenticado() {

        codigo = 401;

        assertFalse(
                fuentes.esAdministrador(AUTORIZACION));
    }

    @Test
    @DisplayName("Respuesta Sin Rol")
    void respuestaSinRol() {

        respuesta = "usuario=admin.demo";

        assertFalse(
                fuentes.esAdministrador(AUTORIZACION));
    }

    @Test
    @DisplayName("Consultar Estadisticas Medicas")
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
    @DisplayName("Consultar Ocupacion")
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
    @DisplayName("Ocupacion Sin Medicos: no se calcula y no falla")
    void ocupacionSinMedicos() {

        var fuente = crearFuentes("");

        var resultado = fuente.obtenerOcupacion(
                AUTORIZACION, DESDE, HASTA);

        assertAll(
            () -> assertEquals(0, resultado.totalHorarios()),
            () -> assertEquals(0, resultado.totalOcupados()),
            () -> assertEquals(0.0, resultado.porcentaje(), 0.001),
            () -> assertEquals("SIN_MEDICOS_CONFIGURADOS",
                    resultado.alcance())
        );
    }

    @Test
    @DisplayName("Ocupacion Medicos Nulos: no se calcula y no falla")
    void ocupacionMedicosNulos() {

        var fuente = crearFuentes(null);

        var resultado = fuente.obtenerOcupacion(
                AUTORIZACION, DESDE, HASTA);

        assertAll(
            () -> assertEquals(0, resultado.totalHorarios()),
            () -> assertEquals(0, resultado.totalOcupados()),
            () -> assertEquals(0.0, resultado.porcentaje(), 0.001),
            () -> assertEquals("SIN_MEDICOS_CONFIGURADOS",
                    resultado.alcance())
        );
    }

    @Test
    @DisplayName("Consultar Cancelaciones")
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
    @DisplayName("Consultar Esperas")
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
    @DisplayName("Consultar Auditoria")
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
    @DisplayName("Auditoria Vacia")
    void auditoriaVacia() {

        respuesta = "";

        assertTrue(fuentes.obtenerAuditoria(
                AUTORIZACION).isEmpty());
    }

    @Test
    @DisplayName("Auditoria Sin Registros")
    void auditoriaSinRegistros() {

        respuesta = "No hay registros de auditoría.";

        assertTrue(fuentes.obtenerAuditoria(
                AUTORIZACION).isEmpty());
    }

    @Test
    @DisplayName("Consulta Sin Autorizacion")
    void consultaSinAutorizacion() {

        respuesta = "";

        assertTrue(
                fuentes.obtenerAuditoria(null).isEmpty());

        assertNull(ultimaAutorizacion);
    }

    @Test
    @DisplayName("Consulta Autorizacion Vacia")
    void consultaAutorizacionVacia() {

        respuesta = "";

        assertTrue(
                fuentes.obtenerAuditoria("").isEmpty());

        assertNull(ultimaAutorizacion);
    }

    @Test
    @DisplayName("Respuesta No Autorizada")
    void respuestaNoAutorizada() {

        codigo = 401;

        assertThrows(SecurityException.class,
                () -> fuentes.obtenerAuditoria(
                        AUTORIZACION));
    }

    @Test
    @DisplayName("Respuesta Prohibida")
    void respuestaProhibida() {

        codigo = 403;

        assertThrows(SecurityException.class,
                () -> fuentes.obtenerAuditoria(
                        AUTORIZACION));
    }

    @Test
    @DisplayName("Error Del Servidor")
    void errorDelServidor() {

        codigo = 500;

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerAuditoria(
                        AUTORIZACION));
    }

    @Test
    @DisplayName("Campo Ausente")
    void campoAusente() {

        respuesta = "totalSolicitudes=10&realizadas=8";

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerEstadisticasMedicas(
                        AUTORIZACION, DESDE, HASTA));
    }

    @Test
    @DisplayName("Campo Vacio")
    void campoVacio() {

        respuesta = "totalSolicitudes="
                + "&realizadas=8&conIncidencia=2";

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerEstadisticasMedicas(
                        AUTORIZACION, DESDE, HASTA));
    }

    @Test
    @DisplayName("Entero Incorrecto")
    void enteroIncorrecto() {

        respuesta = "totalSolicitudes=abc"
                + "&realizadas=8&conIncidencia=2";

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerEstadisticasMedicas(
                        AUTORIZACION, DESDE, HASTA));
    }

    @Test
    @DisplayName("Decimal Incorrecto")
    void decimalIncorrecto() {

        respuesta = "fecha=2026-12-06"
                + "&total=5&mediaDias=abc&maximoDias=10";

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerEsperas(AUTORIZACION));
    }

    @Test
    @DisplayName("Decimal No Finito")
    void decimalNoFinito() {

        respuesta = "fecha=2026-12-06"
                + "&total=5&mediaDias=NaN&maximoDias=10";

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerEsperas(AUTORIZACION));
    }

    @Test
    @DisplayName("Ignorar Parametro Incorrecto")
    void ignorarParametroIncorrecto() {

        respuesta = "incorrecto&total=10"
                + "&canceladas=2&cambiosSolicitados=1";

        assertEquals(10,
                fuentes.obtenerCancelaciones(
                        AUTORIZACION, DESDE, HASTA).total());
    }

    @Test
    @DisplayName("Servidor No Disponible")
    void servidorNoDisponible() {

        servidor.stop(0);

        assertThrows(IllegalStateException.class,
                () -> fuentes.obtenerAuditoria(
                        AUTORIZACION));
    }

    @Test
    @DisplayName("Consulta Interrumpida")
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