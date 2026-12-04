package com.sescam.radiodiagnostico.autenticacion;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("CDU1 · Combinaciones válidas de autenticación")
class AutenticacionServiceImplPairwiseTest {

    @ParameterizedTest(name = "{0} + {1} → {2}")
    @CsvSource({
        "paciente.demo,       demo, PACIENTE",
        "medico.demo,         demo, MEDICO",
        "administrativo.demo, demo, ADMINISTRATIVO",
        "admin.demo,          demo, ADMINISTRADOR"
    })
    @DisplayName("Todos los pares de usuario válido y contraseña válida")
    void combinacionesValidas(
            String usuario, String clave, Rol rolEsperado) {

        // Preparar
        var servicio = new AutenticacionServiceImpl();
        char[] caracteres = clave.toCharArray();

        // Ejecutar
        var resultado = servicio.iniciarSesion(usuario, caracteres);

        // Comprobar
        assertTrue(resultado.isPresent());

        var sesion = resultado.orElseThrow();

        assertAll(
                () -> assertEquals(usuario, sesion.identificador()),
                () -> assertEquals(rolEsperado, sesion.rol()),
                () -> assertArrayEquals(
                        clave.toCharArray(), caracteres));
    }
}