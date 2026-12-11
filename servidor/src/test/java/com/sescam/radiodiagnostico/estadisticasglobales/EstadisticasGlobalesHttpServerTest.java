package com.sescam.radiodiagnostico.estadisticasglobales;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CDU21 · Servidor · Servidor HTTP de estadísticas globales")
class EstadisticasGlobalesHttpServerTest {

    private HttpServer servidor;

    private HttpClient cliente;

    private String url;

    private FuentesFalsas fuentes;

    private static final String AUTORIZACION =
            "Basic prueba";

    private static final String PERIODO =
            "?desde=2026-01-01&hasta=2026-12-31";

    private static class FuentesFalsas
            implements IFuentesEstadisticasGlobales {

        boolean administrador = true;

        boolean falloServicio = false;

        boolean falloInterno = false;

        @Override
        public boolean esAdministrador(String autorizacion) {

            return administrador;
        }

        @Override
        public EstadisticasMedicas obtenerEstadisticasMedicas(
                String autorizacion,
                LocalDate desde,
                LocalDate hasta) {

            if (falloServicio) {

                throw new IllegalStateException(
                        "Servicio no disponible");
            }

            if (falloInterno) {

                throw new NullPointerException(
                        "Error simulado");
            }

            return new EstadisticasMedicas(10, 8, 2);
        }

        @Override
        public Ocupacion obtenerOcupacion(
                String autorizacion,
                LocalDate desde,
                LocalDate hasta) {

            return new Ocupacion(
                    20,
                    15,
                    75.0,
                    "MEDICOS_INDICADOS",
                    "COINCIDENCIA_HORARIA");
        }

        @Override
        public Cancelaciones obtenerCancelaciones(
                String autorizacion,
                LocalDate desde,
                LocalDate hasta) {

            return new Cancelaciones(10, 2, 1);
        }

        @Override
        public Esperas obtenerEsperas(String autorizacion) {

            return new Esperas(
                    LocalDate.of(2026, 12, 6),
                    5, 4.5, 10);
        }

        @Override
        public List<String> obtenerAuditoria(
                String autorizacion) {

            return List.of(
                    "2026-01-01 | Detalles: Acceso PERMITIDO",
                    "2026-02-01 | Detalles: Acceso DENEGADO");
        }
    }

    @BeforeEach
    void preparar() throws IOException {

        fuentes = new FuentesFalsas();

        servidor =
                EstadisticasGlobalesHttpServer.crearServidor(
                        0, fuentes);

        servidor.start();

        cliente = HttpClient.newHttpClient();

        url = "http://127.0.0.1:"
                + servidor.getAddress().getPort()
                + "/estadisticas-globales";
    }

    @AfterEach
    void finalizar() {

        servidor.stop(0);
    }

    private HttpResponse<String> enviar(
            String metodo,
            String ruta,
            String autorizacion)
            throws IOException, InterruptedException {

        HttpRequest.Builder peticion =
                HttpRequest.newBuilder(
                        URI.create(url + ruta))
                        .method(metodo,
                                HttpRequest.BodyPublishers
                                        .noBody());

        if (autorizacion != null) {

            peticion.header(
                    "Authorization", autorizacion);
        }

        return cliente.send(
                peticion.build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    @DisplayName("Servidor Disponible")
    void servidorDisponible() throws Exception {

        var respuesta = enviar("GET", "", null);

        assertEquals(200, respuesta.statusCode());

        assertTrue(respuesta.body().contains(
                "Servidor de estadísticas globales funcionando"));
    }

    @Test
    @DisplayName("Generar Informe Correctamente")
    void generarInformeCorrectamente() throws Exception {

        var respuesta = enviar(
                "GET",
                "/reporte" + PERIODO,
                AUTORIZACION);

        assertEquals(200, respuesta.statusCode());

        String texto = respuesta.body();

        assertAll(

            () -> assertTrue(texto.contains(
                    "INFORME GLOBAL DE ESTADÍSTICAS SESCAM")),

            () -> assertTrue(texto.contains(
                    "Total de solicitudes: 10")),

            () -> assertTrue(texto.contains(
                    "Pruebas realizadas: 8")),

            () -> assertTrue(texto.contains(
                    "Pruebas con incidencias: 2")),

            () -> assertTrue(texto.contains(
                    "Total de citas: 10")),

            () -> assertTrue(texto.contains(
                    "Citas canceladas: 2")),

            () -> assertTrue(texto.contains(
                    "Cambios solicitados: 1")),

            () -> assertTrue(texto.contains(
                    "Porcentaje de cancelaciones: 20.00 %")),

            () -> assertTrue(texto.contains(
                    "Total de horarios: 20")),

            () -> assertTrue(texto.contains(
                    "Horarios ocupados: 15")),

            () -> assertTrue(texto.contains(
                    "Porcentaje de ocupación estimado: 75.00 %")),

            () -> assertTrue(texto.contains(
                    "Alcance: MEDICOS_INDICADOS")),

            () -> assertTrue(texto.contains(
                    "Método de cálculo: COINCIDENCIA_HORARIA")),

            () -> assertTrue(texto.contains(
                    "Fecha de consulta: 2026-12-06")),

            () -> assertTrue(texto.contains(
                    "Solicitudes pendientes: 5")),

            () -> assertTrue(texto.contains(
                    "Tiempo medio de espera: 4.50 días")),

            () -> assertTrue(texto.contains(
                    "Tiempo máximo de espera: 10 días")),

            () -> assertTrue(texto.contains(
                    "Actividades registradas: 2")),

            () -> assertTrue(texto.contains(
                    "Accesos denegados: 1")),

            () -> assertTrue(texto.contains(
                    "FIN DEL INFORME"))
        );

        assertEquals("no-store",
                respuesta.headers()
                        .firstValue("Cache-Control")
                        .orElse(""));
    }

    @Test
    @DisplayName("Ruta Incorrecta")
    void rutaIncorrecta() throws Exception {

        var respuesta = enviar(
                "GET", "/incorrecta", AUTORIZACION);

        assertEquals(404, respuesta.statusCode());
    }

    @Test
    @DisplayName("Metodo Incorrecto")
    void metodoIncorrecto() throws Exception {

        var respuesta = enviar(
                "POST", "/reporte" + PERIODO,
                AUTORIZACION);

        assertEquals(405, respuesta.statusCode());

        assertEquals("GET",
                respuesta.headers()
                        .firstValue("Allow").orElse(""));
    }

    @Test
    @DisplayName("Metodo Incorrecto En Ruta Base")
    void metodoIncorrectoEnRutaBase() throws Exception {

        var respuesta = enviar(
                "POST", "", AUTORIZACION);

        assertEquals(404, respuesta.statusCode());
    }

    @Test
    @DisplayName("Sin Autorizacion")
    void sinAutorizacion() throws Exception {

        var respuesta = enviar(
                "GET", "/reporte" + PERIODO, null);

        assertEquals(401, respuesta.statusCode());

        assertTrue(respuesta.headers()
                .firstValue("WWW-Authenticate")
                .isPresent());
    }

    @Test
    @DisplayName("Autorizacion Vacia")
    void autorizacionVacia() throws Exception {

        var respuesta = enviar(
                "GET", "/reporte" + PERIODO, "");

        assertEquals(401, respuesta.statusCode());
    }

    @Test
    @DisplayName("Usuario Sin Permiso")
    void usuarioSinPermiso() throws Exception {

        fuentes.administrador = false;

        var respuesta = enviar(
                "GET",
                "/reporte" + PERIODO,
                AUTORIZACION);

        assertEquals(403, respuesta.statusCode());

        assertTrue(respuesta.body().contains(
                "Solo los administradores"));
    }

    @Test
    @DisplayName("Fechas Ausentes")
    void fechasAusentes() throws Exception {

        var respuesta = enviar(
                "GET", "/reporte", AUTORIZACION);

        assertEquals(400, respuesta.statusCode());
    }

    @Test
    @DisplayName("Consulta Vacia")
    void consultaVacia() throws Exception {

        var respuesta = enviar(
                "GET", "/reporte?", AUTORIZACION);

        assertEquals(400, respuesta.statusCode());
    }

    @Test
    @DisplayName("Fecha Inicial Vacia")
    void fechaInicialVacia() throws Exception {

        var respuesta = enviar(
                "GET",
                "/reporte?desde=&hasta=2026-12-31",
                AUTORIZACION);

        assertEquals(400, respuesta.statusCode());
    }

    @Test
    @DisplayName("Fecha Final Ausente")
    void fechaFinalAusente() throws Exception {

        var respuesta = enviar(
                "GET",
                "/reporte?desde=2026-01-01",
                AUTORIZACION);

        assertEquals(400, respuesta.statusCode());
    }

    @Test
    @DisplayName("Formato Fecha Incorrecto")
    void formatoFechaIncorrecto() throws Exception {

        var respuesta = enviar(
                "GET",
                "/reporte?desde=incorrecta&hasta=2026-12-31",
                AUTORIZACION);

        assertEquals(400, respuesta.statusCode());

        assertTrue(respuesta.body().contains(
                "AAAA-MM-DD"));
    }

    @Test
    @DisplayName("Periodo Incorrecto")
    void periodoIncorrecto() throws Exception {

        var respuesta = enviar(
                "GET",
                "/reporte?desde=2026-12-31&hasta=2026-01-01",
                AUTORIZACION);

        assertEquals(400, respuesta.statusCode());
    }

    @Test
    @DisplayName("Parametro Sin Valor")
    void parametroSinValor() throws Exception {

        var respuesta = enviar(
                "GET",
                "/reporte" + PERIODO + "&incorrecto",
                AUTORIZACION);

        assertEquals(200, respuesta.statusCode());
    }

    @Test
    @DisplayName("Servicio No Disponible")
    void servicioNoDisponible() throws Exception {

        fuentes.falloServicio = true;

        var respuesta = enviar(
                "GET",
                "/reporte" + PERIODO,
                AUTORIZACION);

        assertEquals(503, respuesta.statusCode());

        assertEquals("Servicio no disponible",
                respuesta.body());
    }

    @Test
    @DisplayName("Error Interno")
    void errorInterno() throws Exception {

        fuentes.falloInterno = true;

        var respuesta = enviar(
                "GET",
                "/reporte" + PERIODO,
                AUTORIZACION);

        assertEquals(500, respuesta.statusCode());
    }

    @Test
    @DisplayName("Crear Servidor Por Defecto")
    void crearServidorPorDefecto() throws Exception {

        HttpServer otroServidor =
                EstadisticasGlobalesHttpServer
                        .crearServidor(0);

        try {

            assertNotNull(otroServidor);

            otroServidor.start();

        } finally {

            otroServidor.stop(0);
        }
    }

    // NUEVO TEST: cobertura del método main.
    @Test
    @DisplayName("Ejecutar Main")
    void ejecutarMain() throws Exception {

        String propiedad =
                "estadisticasglobales.puerto";

        String valorAnterior =
                System.getProperty(propiedad);

        // Puerto dinámico para evitar conflictos.
        System.setProperty(propiedad, "0");

        try {

            assertDoesNotThrow(() ->
                    EstadisticasGlobalesHttpServer.main(
                            new String[0]));

        } finally {

            EstadisticasGlobalesHttpServer
                    .detenerServidorPrincipal();

            if (valorAnterior == null) {

                System.clearProperty(propiedad);

            } else {

                System.setProperty(
                        propiedad, valorAnterior);
            }
        }
    }

    // NUEVO TEST: detener un servidor no iniciado.
    @Test
    @DisplayName("Detener Servidor No Iniciado")
    void detenerServidorNoIniciado() {

        EstadisticasGlobalesHttpServer
                .detenerServidorPrincipal();

        assertDoesNotThrow(() ->
                EstadisticasGlobalesHttpServer
                        .detenerServidorPrincipal());
    }
}