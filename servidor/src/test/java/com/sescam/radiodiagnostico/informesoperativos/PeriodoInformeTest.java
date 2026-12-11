package com.sescam.radiodiagnostico.informesoperativos;

import java.lang.reflect.Method;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class PeriodoInformeTest {

    @Test
    void periodoCorrecto() {

        assertDoesNotThrow(
                () -> new PeriodoInforme(
                        LocalDate.of(2026,1,1),
                        LocalDate.of(2026,12,31)));
    }

    @Test
    void fechaInicialNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new PeriodoInforme(
                        null,
                        LocalDate.now()));
    }

    @Test
    void fechaFinalNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new PeriodoInforme(
                        LocalDate.now(),
                        null));
    }

    @Test
    void fechaFinalAnterior() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new PeriodoInforme(
                        LocalDate.of(2026,12,31),
                        LocalDate.of(2026,1,1)));
    }

    @Test
    void periodoMayorLimite() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new PeriodoInforme(
                        LocalDate.of(2026,1,1),
                        LocalDate.of(2028,1,1)));
    }

    @Test
    void contiene() {

        PeriodoInforme p =
                PeriodoInforme.de(
                        "2026-01-01",
                        "2026-12-31");

        assertTrue(
                p.contiene(
                        LocalDate.of(2026,6,1)));
    }

    @Test
    void noContiene() {

        PeriodoInforme p =
                PeriodoInforme.de(
                        "2026-01-01",
                        "2026-12-31");

        assertFalse(
                p.contiene(
                        LocalDate.of(2027,1,1)));
    }

    @Test
    void fechaTextoInvalida() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PeriodoInforme.de(
                        "01/01/2026",
                        "2026-12-31"));
    }

    @Test
void leer_FechasObligatorias() throws Exception {
    // 1. Cambia "TuClaseDelPeriodo" por el nombre real de la clase que tiene el método leer().
    // Por ejemplo, si se llama PeriodoInforme, usa PeriodoInforme.class
    Class<?> clasePeriodo = PeriodoInforme.class; 

    Method leer = clasePeriodo.getDeclaredMethod("leer", String.class);
    leer.setAccessible(true);

    // Caso 1: Texto null
    Exception exNull = assertThrows(Exception.class, () -> leer.invoke(null, (Object) null));
    assertEquals("Las fechas del periodo son obligatorias", exNull.getCause().getMessage());

    // Caso 2: Texto vacío o con espacios
    Exception exBlanco = assertThrows(Exception.class, () -> leer.invoke(null, "   "));
    assertEquals("Las fechas del periodo son obligatorias", exBlanco.getCause().getMessage());
}

@Test
void contiene_RamasCompletas() {
    LocalDate desde = LocalDate.of(2026, 1, 1);
    LocalDate hasta = LocalDate.of(2026, 12, 31);
    
    // Instanciamos la clase (asegúrate de cómo se llama tu constructor)
    PeriodoInforme periodo = new PeriodoInforme(desde, hasta); 

    // 1. Cubre 'fecha != null' como FALSE
    assertFalse(periodo.contiene(null));

    // 2. Cubre '!fecha.isBefore(desde)' como FALSE (la fecha es menor que 'desde')
    assertFalse(periodo.contiene(LocalDate.of(2025, 12, 31)));

    // 3. Cubre '!fecha.isAfter(hasta)' como FALSE (la fecha es mayor que 'hasta')
    assertFalse(periodo.contiene(LocalDate.of(2027, 1, 1)));

    // 4. Cubre todas las condiciones como TRUE (fecha dentro del rango)
    assertTrue(periodo.contiene(LocalDate.of(2026, 6, 15)));
}
}