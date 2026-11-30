package com.sescam.radiodiagnostico.parametros;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class ParametroServiceImplTest {

    private final ParametroServiceImpl servicio =
            new ParametroServiceImpl();

    @Test
    @DisplayName("Guardar parametro correctamente")
    void testGuardarParametro() {

        servicio.guardarParametro(
                CategoriaParametro.TIPO_PRUEBA,
                "RM",
                "Resonancia");

        Optional<String> resultado =
                servicio.obtenerParametro(
                        CategoriaParametro.TIPO_PRUEBA,
                        "RM");

        assertTrue(resultado.isPresent());
        assertEquals("Resonancia", resultado.get());
    }

    @Test
    @DisplayName("Actualizar parametro existente")
    void testActualizarParametro() {

        servicio.guardarParametro(
                CategoriaParametro.TIPO_PRUEBA,
                "RM",
                "Valor1");

        servicio.guardarParametro(
                CategoriaParametro.TIPO_PRUEBA,
                "RM",
                "Valor2");

        assertEquals(
                "Valor2",
                servicio.obtenerParametro(
                        CategoriaParametro.TIPO_PRUEBA,
                        "RM").get());
    }

    @Test
    @DisplayName("Rechazar categoria nula")
    void testCategoriaNula() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.guardarParametro(
                        null,
                        "clave",
                        "valor"));
    }

    @Test
    @DisplayName("Rechazar clave nula")
    void testClaveNula() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.guardarParametro(
                        CategoriaParametro.TIPO_PRUEBA,
                        null,
                        "valor"));
    }

    @Test
    @DisplayName("Rechazar clave vacia")
    void testClaveVacia() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.guardarParametro(
                        CategoriaParametro.TIPO_PRUEBA,
                        " ",
                        "valor"));
    }

    @Test
    @DisplayName("Rechazar valor nulo")
    void testValorNulo() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.guardarParametro(
                        CategoriaParametro.TIPO_PRUEBA,
                        "clave",
                        null));
    }

    @Test
    @DisplayName("Rechazar valor vacio")
    void testValorVacio() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.guardarParametro(
                        CategoriaParametro.TIPO_PRUEBA,
                        "clave",
                        " "));
    }

    @Test
    @DisplayName("Obtener parametro inexistente")
    void testParametroInexistente() {

        assertTrue(
                servicio.obtenerParametro(
                        CategoriaParametro.TIPO_PRUEBA,
                        "NO_EXISTE")
                        .isEmpty());
    }

    @Test
    @DisplayName("Obtener parametro con categoria nula")
    void testObtenerCategoriaNula() {

        assertTrue(
                servicio.obtenerParametro(
                        null,
                        "clave")
                        .isEmpty());
    }

    @Test
    @DisplayName("Obtener parametro con clave vacia")
    void testObtenerClaveVacia() {

        assertTrue(
                servicio.obtenerParametro(
                        CategoriaParametro.TIPO_PRUEBA,
                        "")
                        .isEmpty());
    }

    @Test
    @DisplayName("Listar categoria vacia")
    void testListarVacia() {

        Map<String, String> resultado =
                servicio.listarParametros(
                        CategoriaParametro.TIPO_PRUEBA);

        assertTrue(resultado.isEmpty());
    }

    @Test
    @DisplayName("Listar parametros ordenados")
    void testListarOrdenados() {

        servicio.guardarParametro(
                CategoriaParametro.TIPO_PRUEBA,
                "B",
                "2");

        servicio.guardarParametro(
                CategoriaParametro.TIPO_PRUEBA,
                "A",
                "1");

        Map<String, String> lista =
                servicio.listarParametros(
                        CategoriaParametro.TIPO_PRUEBA);

        assertEquals(
                java.util.List.of("A", "B"),
                lista.keySet().stream().toList());
    }

    @Test
    @DisplayName("Listar categoria nula")
    void testListarCategoriaNula() {

        assertTrue(
                servicio.listarParametros(null)
                        .isEmpty());
    }
}