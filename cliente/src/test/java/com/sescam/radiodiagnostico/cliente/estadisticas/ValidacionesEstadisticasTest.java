package com.sescam.radiodiagnostico.cliente.estadisticas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("CDU19 · Validaciones del cliente de estadísticas")
class ValidacionesEstadisticasTest {

    @Test
    @DisplayName("El usuario y la contraseña no pueden estar vacíos")
    void validarTexto() {
        assertTrue(ValidacionesEstadisticas.validarTexto("medico.demo"));
        assertFalse(ValidacionesEstadisticas.validarTexto("   "));
        assertFalse(ValidacionesEstadisticas.validarTexto(null));
    }

    @ParameterizedTest
    @DisplayName("Una fecha vacía o con formato AAAA-MM-DD es válida")
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "2026-12-01", " 2026-02-28 ", "2028-02-29"})
    void fechaValida(String fecha) {
        assertTrue(ValidacionesEstadisticas.validarFecha(fecha));
    }

    @ParameterizedTest
    @DisplayName("Una fecha con otro formato o que no existe no es válida")
    @ValueSource(strings = {"01/12/2026", "2026-13-01", "2026-02-29", "abc", "2026-1-5"})
    void fechaNoValida(String fecha) {
        assertFalse(ValidacionesEstadisticas.validarFecha(fecha));
    }

    @ParameterizedTest(name = "desde=\"{0}\", hasta=\"{1}\" → {2}")
    @DisplayName("Combinaciones de periodo (pairwise de desde y hasta)")
    @CsvSource({
        "'',          '',          true",
        "'',          2026-12-10,  true",
        "2026-12-01,  '',          true",
        "2026-12-01,  2026-12-10,  true",
        "2026-12-10,  2026-12-10,  true",
        "2026-12-10,  2026-12-01,  false",
        "01/12/2026,  2026-12-10,  false",
        "2026-12-01,  abc,         false"
    })
    void periodo(String desde, String hasta, boolean esperado) {
        assertEquals(esperado, ValidacionesEstadisticas.validarPeriodo(desde, hasta));
    }
}
