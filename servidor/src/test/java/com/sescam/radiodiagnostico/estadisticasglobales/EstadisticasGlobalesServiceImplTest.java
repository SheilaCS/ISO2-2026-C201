package com.sescam.radiodiagnostico.estadisticasglobales;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CDU21 · Servidor · Servicio de estadísticas globales")
class EstadisticasGlobalesServiceImplTest {

    private EstadisticasGlobalesServiceImpl servicio;
    private FuentesFalsas fuentes;

    private static final String AUTORIZACION = "Basic prueba";

    private static final LocalDate DESDE =
            LocalDate.of(2026, 1, 1);

    private static final LocalDate HASTA =
            LocalDate.of(2026, 12, 31);

    @BeforeEach
    void preparar() {

        fuentes = new FuentesFalsas();

        servicio = new EstadisticasGlobalesServiceImpl(
                fuentes);
    }

    // Fuente simulada utilizada exclusivamente en las pruebas.

    private static class FuentesFalsas
            implements IFuentesEstadisticasGlobales {

        boolean administrador = true;
        boolean falloFuente = false;

        List<String> registros = List.of(
                "2026-03-10 | Usuario: medico | Detalles: Acceso PERMITIDO",
                "2026-05-15 | Usuario: medico | Detalles: Acceso DENEGADO",
                "2026-08-20 | Usuario: admin | Detalles: Acceso PERMITIDO",
                "2025-12-31 | Usuario: admin | Detalles: Acceso DENEGADO",
                "2027-01-01 | Usuario: admin | Detalles: Acceso DENEGADO"
        );

        @Override
        public boolean esAdministrador(String autorizacion) {

            return administrador;
        }

        @Override
        public EstadisticasMedicas obtenerEstadisticasMedicas(
                String autorizacion,
                LocalDate desde,
                LocalDate hasta) {

            if (falloFuente) {

                throw new IllegalStateException(
                        "Fuente no disponible");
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
                    5,
                    4.5,
                    10);
        }

        @Override
        public List<String> obtenerAuditoria(
                String autorizacion) {

            return registros;
        }
    }

    @Test
    @DisplayName("Generar correctamente el informe global")
    void generarReporteCorrectamente() {

        ReporteGlobal reporte = servicio.generarReporte(
                AUTORIZACION, DESDE, HASTA);

        assertNotNull(reporte);

        assertAll(

            () -> assertEquals(DESDE, reporte.desde()),

            () -> assertEquals(HASTA, reporte.hasta()),

            () -> assertEquals(10,
                    reporte.totalSolicitudes()),

            () -> assertEquals(8,
                    reporte.pruebasRealizadas()),

            () -> assertEquals(2,
                    reporte.pruebasConIncidencias()),

            () -> assertEquals(10,
                    reporte.totalCitas()),

            () -> assertEquals(2,
                    reporte.citasCanceladas()),

            () -> assertEquals(20.0,
                    reporte.porcentajeCancelaciones(), 0.001),

            () -> assertEquals(75.0,
                    reporte.porcentajeOcupacion(), 0.001),

            () -> assertEquals(4.5,
                    reporte.tiempoMedioEspera(), 0.001),

            () -> assertEquals(3,
                    reporte.actividadesRegistradas()),

            () -> assertEquals(1,
                    reporte.accesosDenegados()),

            () -> assertEquals(1,
                    reporte.cambiosSolicitados()),

            () -> assertEquals(20,
                    reporte.totalHorarios()),

            () -> assertEquals(15,
                    reporte.totalOcupados()),

            () -> assertEquals("MEDICOS_INDICADOS",
                    reporte.alcanceOcupacion()),

            () -> assertEquals("COINCIDENCIA_HORARIA",
                    reporte.metodoOcupacion()),

            () -> assertEquals(
                    LocalDate.of(2026, 12, 6),
                    reporte.fechaConsultaEsperas()),

            () -> assertEquals(5,
                    reporte.solicitudesPendientes()),

            () -> assertEquals(10,
                    reporte.tiempoMaximoEspera())
        );
    }

    @Test
    @DisplayName("Rechazar autorización nula")
    void autorizacionNula() {

        assertThrows(SecurityException.class,
                () -> servicio.generarReporte(
                        null, DESDE, HASTA));
    }

    @Test
    @DisplayName("Rechazar autorización vacía")
    void autorizacionVacia() {

        assertThrows(SecurityException.class,
                () -> servicio.generarReporte(
                        "", DESDE, HASTA));
    }

    @Test
    @DisplayName("Rechazar autorización con espacios")
    void autorizacionConEspacios() {

        assertThrows(SecurityException.class,
                () -> servicio.generarReporte(
                        "   ", DESDE, HASTA));
    }

    @Test
    @DisplayName("Rechazar usuarios que no sean administradores")
    void usuarioSinPermiso() {

        fuentes.administrador = false;

        assertThrows(SecurityException.class,
                () -> servicio.generarReporte(
                        AUTORIZACION, DESDE, HASTA));
    }

    @Test
    @DisplayName("Rechazar fecha inicial nula")
    void fechaInicialNula() {

        assertThrows(IllegalArgumentException.class,
                () -> servicio.generarReporte(
                        AUTORIZACION, null, HASTA));
    }

    @Test
    @DisplayName("Rechazar fecha final nula")
    void fechaFinalNula() {

        assertThrows(IllegalArgumentException.class,
                () -> servicio.generarReporte(
                        AUTORIZACION, DESDE, null));
    }

    @Test
    @DisplayName("Rechazar un periodo de fechas incorrecto")
    void periodoIncorrecto() {

        assertThrows(IllegalArgumentException.class,
                () -> servicio.generarReporte(
                        AUTORIZACION, HASTA, DESDE));
    }

    @Test
    @DisplayName("Aceptar fechas inicial y final iguales")
    void fechasIguales() {

        ReporteGlobal reporte = servicio.generarReporte(
                AUTORIZACION, DESDE, DESDE);

        assertEquals(DESDE, reporte.desde());

        assertEquals(DESDE, reporte.hasta());
    }

    @Test
    @DisplayName("Generar informe sin registros de auditoría")
    void auditoriaVacia() {

        fuentes.registros = List.of();

        ReporteGlobal reporte = servicio.generarReporte(
                AUTORIZACION, DESDE, HASTA);

        assertEquals(0, reporte.actividadesRegistradas());

        assertEquals(0, reporte.accesosDenegados());
    }

    @Test
    @DisplayName("Excluir registros fuera del periodo")
    void registrosFueraDelPeriodo() {

        fuentes.registros = List.of(
                "2025-12-31 | Detalles: Acceso DENEGADO",
                "2027-01-01 | Detalles: Acceso DENEGADO"
        );

        ReporteGlobal reporte = servicio.generarReporte(
                AUTORIZACION, DESDE, HASTA);

        assertEquals(0, reporte.actividadesRegistradas());

        assertEquals(0, reporte.accesosDenegados());
    }

    @Test
    @DisplayName("Incluir registros de las fechas límite")
    void registrosEnFechasLimite() {

        fuentes.registros = List.of(
                "2026-01-01 | Detalles: Acceso PERMITIDO",
                "2026-12-31 | Detalles: Acceso DENEGADO"
        );

        ReporteGlobal reporte = servicio.generarReporte(
                AUTORIZACION, DESDE, HASTA);

        assertEquals(2, reporte.actividadesRegistradas());

        assertEquals(1, reporte.accesosDenegados());
    }

    @Test
    @DisplayName("Detectar registros de auditoría incompletos")
    void registroIncompleto() {

        fuentes.registros = List.of("Error");

        assertThrows(IllegalStateException.class,
                () -> servicio.generarReporte(
                        AUTORIZACION, DESDE, HASTA));
    }

    @Test
    @DisplayName("Detectar fechas de auditoría incorrectas")
    void fechaAuditoriaIncorrecta() {

        fuentes.registros = List.of(
                "2026-99-99 | Detalles: Acceso PERMITIDO"
        );

        assertThrows(IllegalStateException.class,
                () -> servicio.generarReporte(
                        AUTORIZACION, DESDE, HASTA));
    }

    // NUEVAS PRUEBAS SOLICITADAS EN LA REVISIÓN DEL CDU21.

    @Test
    @DisplayName("Rechazar informe cuando falla una fuente de datos")
    void falloDeFuente() {

        fuentes.falloFuente = true;

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> servicio.generarReporte(
                        AUTORIZACION, DESDE, HASTA));

        assertEquals(
                "Fuente no disponible",
                error.getMessage());
    }

    @Test
    @DisplayName("Contar únicamente los accesos denegados")
    void contarSoloAccesosDenegados() {

        fuentes.registros = List.of(
                "2026-01-02 | Detalles: Acceso DENEGADO",
                "2026-01-02 | Detalles: Acceso PERMITIDO",
                "2026-01-02 | Detalles: Acceso DENEGADO por otro motivo"
        );

        ReporteGlobal reporte = servicio.generarReporte(
                AUTORIZACION, DESDE, HASTA);

        assertEquals(3, reporte.actividadesRegistradas());

        assertEquals(1, reporte.accesosDenegados());
    }

    @Test
    @DisplayName("Excluir registro del día anterior al inicio")
    void registroDiaAnterior() {

        fuentes.registros = List.of(
                DESDE.minusDays(1)
                + " | Detalles: Acceso DENEGADO");

        ReporteGlobal reporte = servicio.generarReporte(
                AUTORIZACION, DESDE, HASTA);

        assertEquals(0, reporte.actividadesRegistradas());

        assertEquals(0, reporte.accesosDenegados());
    }

    @Test
    @DisplayName("Excluir registro del día posterior al final")
    void registroDiaPosterior() {

        fuentes.registros = List.of(
                HASTA.plusDays(1)
                + " | Detalles: Acceso DENEGADO");

        ReporteGlobal reporte = servicio.generarReporte(
                AUTORIZACION, DESDE, HASTA);

        assertEquals(0, reporte.actividadesRegistradas());

        assertEquals(0, reporte.accesosDenegados());
    }

    // Comprobar cada rol utilizando un servidor HTTP simulado.

    private void comprobarRolSinPermiso(String rol)
            throws Exception {

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        servidor.createContext(
                "/roles/usuarios", intercambio -> {

            byte[] cuerpo = ("rol=" + rol).getBytes(
                    StandardCharsets.UTF_8);

            intercambio.sendResponseHeaders(
                    200, cuerpo.length);

            try (var salida = intercambio.getResponseBody()) {

                salida.write(cuerpo);
            }
        });

        servidor.start();

        try {

            String base = "http://127.0.0.1:"
                    + servidor.getAddress().getPort();

            FuentesEstadisticasGlobalesHttp fuentesHttp =
                    new FuentesEstadisticasGlobalesHttp(
                            base,
                            base + "/roles",
                            base,
                            base,
                            "1");

            EstadisticasGlobalesServiceImpl servicioHttp =
                    new EstadisticasGlobalesServiceImpl(
                            fuentesHttp);

            String auth = "Basic "
                    + Base64.getEncoder().encodeToString(
                            "usuario.demo:demo".getBytes(
                                    StandardCharsets.UTF_8));

            assertThrows(SecurityException.class,
                    () -> servicioHttp.generarReporte(
                            auth, DESDE, HASTA));

        } finally {

            servidor.stop(0);
        }
    }

    @Test
    @DisplayName("Paciente sin permisos para generar informes")
    void pacienteSinPermiso() throws Exception {

        comprobarRolSinPermiso("PACIENTE");
    }

    @Test
    @DisplayName("Médico sin permisos para generar informes")
    void medicoSinPermiso() throws Exception {

        comprobarRolSinPermiso("MEDICO");
    }

    @Test
    @DisplayName("Administrativo sin permisos para generar informes")
    void administrativoSinPermiso() throws Exception {

        comprobarRolSinPermiso("ADMINISTRATIVO");
    }
}