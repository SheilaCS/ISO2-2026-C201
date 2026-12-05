package com.sescam.radiodiagnostico.integraciones;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CDU22 · Configuración de integraciones")
class IntegracionesServiceTest {

    /*
     * Factores:
     * - Sistema: SSO, HCE, ADMISION, RIS_PACS.
     * - Esquema: HTTP, HTTPS.
     * - Estado: activa, desactivada.
     *
     * Las ocho filas cubren todos los pares entre estos factores.
     * Producto completo: 4 × 2 × 2 = 16 combinaciones.
     */
    @ParameterizedTest(
            name = "{0}, {1}, activa={2}")
    @CsvSource({
            "SSO,       http,  true",
            "SSO,       https, false",
            "HCE,       http,  false",
            "HCE,       https, true",
            "ADMISION,  http,  true",
            "ADMISION,  https, false",
            "RIS_PACS,  http,  false",
            "RIS_PACS,  https, true"
    })
    @DisplayName("Guarda las combinaciones válidas pairwise")
    void guardaCombinacionesPairwise(
            SistemaExterno sistema,
            String esquema,
            boolean activa) {

        IntegracionesService servicio = new IntegracionesService();
        String url = esquema + "://localhost:18000/servicio";

        ConfiguracionIntegracion resultado =
                servicio.guardar(sistema, url, activa);

        assertAll(
                () -> assertEquals(sistema, resultado.sistema()),
                () -> assertEquals(url, resultado.url()),
                () -> assertEquals(activa, resultado.activa()),
                () -> assertEquals(
                        resultado,
                        servicio.consultar(sistema).orElseThrow()),
                () -> assertEquals(1, servicio.listar().size())
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    @DisplayName("Rechaza direcciones nulas, vacías o en blanco")
    void rechazaDireccionAusente(String url) {
        IntegracionesService servicio = new IntegracionesService();

        assertThrows(IllegalArgumentException.class,
                () -> servicio.guardar(
                        SistemaExterno.SSO, url, true));

        assertTrue(servicio.listar().isEmpty());
    }

    @ParameterizedTest(name = "Rechaza {0}")
    @ValueSource(strings = {
            "no-es-una-url",
            "ftp://localhost/servicio",
            "http:///servicio",
            "http://local host/servicio",
            "http://usuario:clave@localhost/servicio",
            "http://localhost/servicio?token=secreto",
            "http://localhost/servicio#fragmento",
            "http://localhost:0/servicio",
            "http://localhost:65536/servicio"
    })
    @DisplayName("Rechaza direcciones fuera del contrato")
    void rechazaDireccionIncorrecta(String url) {
        IntegracionesService servicio = new IntegracionesService();

        assertThrows(IllegalArgumentException.class,
                () -> servicio.guardar(
                        SistemaExterno.SSO, url, true));

        assertTrue(servicio.listar().isEmpty());
    }

    @ParameterizedTest(name = "Acepta el puerto {0}")
    @ValueSource(ints = {1, 65535})
    @DisplayName("Acepta los límites válidos del puerto")
    void aceptaLimitesDelPuerto(int puerto) {
        IntegracionesService servicio = new IntegracionesService();
        String url = "http://localhost:" + puerto + "/servicio";

        ConfiguracionIntegracion resultado =
                servicio.guardar(SistemaExterno.HCE, url, true);

        assertEquals(url, resultado.url());
    }

    @Test
    @DisplayName("Rechaza un sistema nulo")
    void rechazaSistemaNulo() {
        IntegracionesService servicio = new IntegracionesService();

        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> servicio.guardar(
                                null, "http://localhost/servicio", true)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> servicio.consultar(null)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> servicio.cambiarEstado(null, true))
        );

        assertTrue(servicio.listar().isEmpty());
    }

    @Test
    @DisplayName("Elimina los espacios exteriores de la dirección")
    void normalizaDireccion() {
        IntegracionesService servicio = new IntegracionesService();

        ConfiguracionIntegracion resultado = servicio.guardar(
                SistemaExterno.SSO,
                "  https://localhost/servicio  ",
                true);

        assertEquals(
                "https://localhost/servicio", resultado.url());
    }

    @Test
    @DisplayName("Un sistema sin configurar no tiene resultado")
    void consultaSistemaSinConfigurar() {
        IntegracionesService servicio = new IntegracionesService();

        assertAll(
                () -> assertTrue(
                        servicio.consultar(SistemaExterno.SSO).isEmpty()),
                () -> assertTrue(servicio.listar().isEmpty())
        );
    }

    @Test
    @DisplayName("Guardar de nuevo sustituye la configuración del sistema")
    void sustituyeConfiguracion() {
        IntegracionesService servicio = new IntegracionesService();

        servicio.guardar(
                SistemaExterno.SSO, "http://localhost/anterior", false);

        ConfiguracionIntegracion nueva = servicio.guardar(
                SistemaExterno.SSO, "https://localhost/nueva", true);

        assertAll(
                () -> assertEquals(1, servicio.listar().size()),
                () -> assertEquals(
                        nueva,
                        servicio.consultar(SistemaExterno.SSO)
                                .orElseThrow()),
                () -> assertEquals(
                        "https://localhost/nueva", nueva.url()),
                () -> assertTrue(nueva.activa())
        );
    }

    @Test
    @DisplayName("Una actualización incorrecta conserva la configuración previa")
    void errorNoSobrescribeConfiguracion() {
        IntegracionesService servicio = new IntegracionesService();

        ConfiguracionIntegracion anterior = servicio.guardar(
                SistemaExterno.HCE, "https://localhost/hce", true);

        assertThrows(IllegalArgumentException.class,
                () -> servicio.guardar(
                        SistemaExterno.HCE, "direccion incorrecta", false));

        assertEquals(
                anterior,
                servicio.consultar(SistemaExterno.HCE).orElseThrow());
    }

    @Test
    @DisplayName("Permite activar y desactivar conservando sistema y dirección")
    void cambiaEstado() {
        IntegracionesService servicio = new IntegracionesService();

        servicio.guardar(
                SistemaExterno.ADMISION,
                "https://localhost/admision",
                false);

        ConfiguracionIntegracion activa =
                servicio.cambiarEstado(SistemaExterno.ADMISION, true);

        ConfiguracionIntegracion inactiva =
                servicio.cambiarEstado(SistemaExterno.ADMISION, false);

        assertAll(
                () -> assertTrue(activa.activa()),
                () -> assertFalse(inactiva.activa()),
                () -> assertEquals(activa.sistema(), inactiva.sistema()),
                () -> assertEquals(activa.url(), inactiva.url()),
                () -> assertEquals(
                        inactiva,
                        servicio.consultar(SistemaExterno.ADMISION)
                                .orElseThrow())
        );
    }

    @Test
    @DisplayName("Rechaza cambiar el estado de un sistema sin configurar")
    void rechazaEstadoSinConfiguracion() {
        IntegracionesService servicio = new IntegracionesService();

        assertThrows(IllegalStateException.class,
                () -> servicio.cambiarEstado(
                        SistemaExterno.RIS_PACS, true));

        assertTrue(servicio.listar().isEmpty());
    }

    @Test
    @DisplayName("Las configuraciones de sistemas distintos son independientes")
    void mantieneSistemasIndependientes() {
        IntegracionesService servicio = new IntegracionesService();

        ConfiguracionIntegracion sso = servicio.guardar(
                SistemaExterno.SSO, "https://localhost/sso", true);

        ConfiguracionIntegracion hce = servicio.guardar(
                SistemaExterno.HCE, "https://localhost/hce", false);

        servicio.cambiarEstado(SistemaExterno.HCE, true);

        assertAll(
                () -> assertEquals(2, servicio.listar().size()),
                () -> assertEquals(
                        sso,
                        servicio.consultar(SistemaExterno.SSO)
                                .orElseThrow()),
                () -> assertEquals(
                        hce.url(),
                        servicio.consultar(SistemaExterno.HCE)
                                .orElseThrow().url()),
                () -> assertTrue(
                        servicio.consultar(SistemaExterno.HCE)
                                .orElseThrow().activa())
        );
    }

    @Test
    @DisplayName("El listado no permite modificar el estado interno")
    void listadoEsInmutableEIndependiente() {
        IntegracionesService servicio = new IntegracionesService();

        servicio.guardar(
                SistemaExterno.SSO, "https://localhost/sso", true);

        var listado = servicio.listar();

        assertThrows(
                UnsupportedOperationException.class, listado::clear);

        servicio.guardar(
                SistemaExterno.HCE, "https://localhost/hce", true);

        assertAll(
                () -> assertEquals(1, listado.size()),
                () -> assertEquals(2, servicio.listar().size())
        );
    }
}