package com.sescam.radiodiagnostico.cliente.informesoperativos;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ValidacionesInformesOperativosTest {

    @Test
    void validarTextoCorrecto() {

        assertTrue(
                ValidacionesInformesOperativos.validarTexto(
                        "admin"));
    }

    @Test
    void validarTextoVacio() {

        assertFalse(
                ValidacionesInformesOperativos.validarTexto(
                        ""));
    }

    @Test
    void validarTextoEspacios() {

        assertFalse(
                ValidacionesInformesOperativos.validarTexto(
                        "   "));
    }

    @Test
    void validarTextoNull() {

        assertFalse(
                ValidacionesInformesOperativos.validarTexto(
                        null));
    }

    @Test
    void validarFechaCorrecta() {

        assertTrue(
                ValidacionesInformesOperativos.validarFecha(
                        "2026-01-01"));
    }

    @Test
    void validarFechaInvalida() {

        assertFalse(
                ValidacionesInformesOperativos.validarFecha(
                        "01/01/2026"));
    }

    @Test
    void validarFechaNull() {

        assertFalse(
                ValidacionesInformesOperativos.validarFecha(
                        null));
    }

    @Test
    void periodoValido() {

        assertTrue(
                ValidacionesInformesOperativos.validarPeriodo(
                        "2026-01-01",
                        "2026-12-31"));
    }

    @Test
    void periodoFechaFinalAnterior() {

        assertFalse(
                ValidacionesInformesOperativos.validarPeriodo(
                        "2026-12-31",
                        "2026-01-01"));
    }

    @Test
    void periodoMayorUnAno() {

        assertFalse(
                ValidacionesInformesOperativos.validarPeriodo(
                        "2026-01-01",
                        "2027-12-31"));
    }

    @Test
    void medicosValidos() {

        assertTrue(
                ValidacionesInformesOperativos.validarMedicos(
                        "1,2,3"));
    }

    @Test
    void medicoCero() {

        assertFalse(
                ValidacionesInformesOperativos.validarMedicos(
                        "0"));
    }

    @Test
    void medicoNegativo() {

        assertFalse(
                ValidacionesInformesOperativos.validarMedicos(
                        "-1"));
    }

    @Test
    void medicoTexto() {

        assertFalse(
                ValidacionesInformesOperativos.validarMedicos(
                        "abc"));
    }

    @Test
    void medicosVacio() {

        assertFalse(
                ValidacionesInformesOperativos.validarMedicos(
                        ""));
    }

    @Test
void textoNull() {

    assertEquals(
            false,
            ValidacionesInformesOperativos.validarTexto(
                    null));
}

@Test
void textoVacio() {

    assertEquals(
            false,
            ValidacionesInformesOperativos.validarTexto(
                    ""));
}

@Test
void fechaNull() {

    assertEquals(
            false,
            ValidacionesInformesOperativos.validarFecha(
                    null));
}

@Test
void fechaInvalida() {

    assertEquals(
            false,
            ValidacionesInformesOperativos.validarFecha(
                    "hola"));
}

@Test
void periodoSuperiorAno() {

    assertEquals(
            false,
            ValidacionesInformesOperativos.validarPeriodo(
                    "2025-01-01",
                    "2026-12-31"));
}

@Test
void medicosMasDeVeinte() {

    assertEquals(
            false,
            ValidacionesInformesOperativos.validarMedicos(
                    "1,2,3,4,5,6,7,8,9,10,"
                    + "11,12,13,14,15,16,17,18,19,20,21"));
}

@Test
void validarMedicosTexto() {

    assertEquals(
            false,
            ValidacionesInformesOperativos
                    .validarMedicos("abc"));
}

@Test
void validarMedicosCero() {

    assertEquals(
            false,
            ValidacionesInformesOperativos
                    .validarMedicos("0"));
}

@Test
void validarMedicosNegativo() {

    assertEquals(
            false,
            ValidacionesInformesOperativos
                    .validarMedicos("-2"));
}

@Test
void validarMedicosNull() {

    assertEquals(
            false,
            ValidacionesInformesOperativos
                    .validarMedicos(null));
}

@Test
void periodoFechaInvalidaInicio() {

    assertEquals(
            false,
            ValidacionesInformesOperativos
                    .validarPeriodo(
                            "hola",
                            "2026-01-01"));
}

@Test
void periodoFechaInvalidaFin() {

    assertEquals(
            false,
            ValidacionesInformesOperativos
                    .validarPeriodo(
                            "2026-01-01",
                            "hola"));
}

@Test
void fechaTexto() {

    assertEquals(
            false,
            ValidacionesInformesOperativos
                    .validarFecha("abc"));
}

@Test
void medicosMaximoPermitido() {

    StringBuilder medicos = new StringBuilder();

    for (int i = 1; i <= ValidacionesInformesOperativos.MAXIMO_MEDICOS; i++) {
        if (i > 1) {
            medicos.append(",");
        }
        medicos.append(i);
    }

    assertTrue(
        ValidacionesInformesOperativos.validarMedicos(
            medicos.toString()));
}

@Test
void periodoMismoDia() {

    assertTrue(
        ValidacionesInformesOperativos.validarPeriodo(
            "2026-01-01",
            "2026-01-01"));
}

@Test
void periodoExactamenteUnAno() {

    assertTrue(
        ValidacionesInformesOperativos.validarPeriodo(
            "2026-01-01",
            "2027-01-01"));
}
}