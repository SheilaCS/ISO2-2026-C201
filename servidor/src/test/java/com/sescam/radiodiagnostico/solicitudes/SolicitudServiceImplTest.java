package com.sescam.radiodiagnostico.solicitudes;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class SolicitudServiceImplTest {

    private final SolicitudServiceImpl servicio =
            new SolicitudServiceImpl();

    @Test
    @DisplayName("Crear una solicitud correctamente")
    void testCrearCorrecto() {

        Solicitud solicitud =
                servicio.solicitarPrueba(
                        "medico.demo",
                        "12",
                        "RM",
                        "Dolor lumbar",
                        "Control",
                        "URGENTE");

        assertEquals(1, solicitud.id());
        assertEquals(12, solicitud.idPaciente());
        assertEquals("medico.demo", solicitud.medico());
        assertEquals("RM", solicitud.tipoPrueba());
        assertEquals(Prioridad.URGENTE, solicitud.prioridad());
    }

    @Test
    @DisplayName("Generar IDs consecutivos")
    void testIdsConsecutivos() {

        Solicitud s1 =
                servicio.solicitarPrueba(
                        "medico",
                        "1",
                        "RM",
                        "I",
                        "J",
                        "URGENTE");

        Solicitud s2 =
                servicio.solicitarPrueba(
                        "medico",
                        "2",
                        "TAC",
                        "I",
                        "J",
                        "PREFERENTE");

        assertEquals(s1.id() + 1, s2.id());
    }

    @Test
    @DisplayName("Consultar solicitud existente")
    void testConsultarExistente() {

        Solicitud solicitud =
                servicio.solicitarPrueba(
                        "medico",
                        "1",
                        "RM",
                        "I",
                        "J",
                        "URGENTE");

        Optional<Solicitud> resultado =
                servicio.consultarSolicitud(
                        solicitud.id());

        assertTrue(resultado.isPresent());
    }

    @Test
    @DisplayName("Consultar solicitud inexistente")
    void testConsultarInexistente() {

        assertTrue(
                servicio.consultarSolicitud(999)
                        .isEmpty());
    }

    @Test
    @DisplayName("Rechazar medico vacio")
    void testMedicoVacio() {

        IllegalArgumentException ex =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> servicio.solicitarPrueba(
                                "",
                                "1",
                                "RM",
                                "I",
                                "J",
                                "URGENTE"));

        assertEquals(
                "Falta el médico que realiza la solicitud.",
                ex.getMessage());
    }

    @Test
    @DisplayName("Rechazar paciente incorrecto")
    void testPacienteIncorrecto() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.solicitarPrueba(
                        "medico",
                        "abc",
                        "RM",
                        "I",
                        "J",
                        "URGENTE"));
    }

    @Test
    @DisplayName("Rechazar tipo vacio")
    void testTipoVacio() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.solicitarPrueba(
                        "medico",
                        "1",
                        "",
                        "I",
                        "J",
                        "URGENTE"));
    }

    @Test
    @DisplayName("Rechazar indicacion vacia")
    void testIndicacionVacia() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.solicitarPrueba(
                        "medico",
                        "1",
                        "RM",
                        "",
                        "J",
                        "URGENTE"));
    }

    @Test
    @DisplayName("Rechazar justificacion vacia")
    void testJustificacionVacia() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.solicitarPrueba(
                        "medico",
                        "1",
                        "RM",
                        "I",
                        "",
                        "URGENTE"));
    }

    @Test
    @DisplayName("Rechazar prioridad vacia")
    void testPrioridadVacia() {

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.solicitarPrueba(
                        "medico",
                        "1",
                        "RM",
                        "I",
                        "J",
                        ""));
    }

    @Test
    @DisplayName("Rechazar prioridad incorrecta")
    void testPrioridadIncorrecta() {

        IllegalArgumentException ex =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> servicio.solicitarPrueba(
                                "medico",
                                "1",
                                "RM",
                                "I",
                                "J",
                                "ALTA"));

        assertTrue(
                ex.getMessage()
                        .contains("Prioridad"));
    }

    @Test
    @DisplayName("Aceptar prioridad en minusculas")
    void testPrioridadMinusculas() {

        Solicitud solicitud =
                servicio.solicitarPrueba(
                        "medico",
                        "1",
                        "RM",
                        "I",
                        "J",
                        "urgente");

        assertEquals(
                Prioridad.URGENTE,
                solicitud.prioridad());
    }
    @Test
    @DisplayName("Listar solo las solicitudes del médico, ordenadas por ID")
    void testListarPorMedico() {
        servicio.solicitarPrueba("medico.a", "1", "RM", "I", "J", "URGENTE");
        servicio.solicitarPrueba("medico.b", "2", "TAC", "I", "J", "ORDINARIO");
        servicio.solicitarPrueba("medico.a", "3", "ECO", "I", "J", "PREFERENTE");

        List<Solicitud> lista = servicio.listarPorMedico("  medico.a  ");

        assertEquals(2, lista.size());
        assertEquals(1, lista.get(0).id());
        assertEquals(3, lista.get(1).id());
    }

    @Test
    @DisplayName("Un médico sin solicitudes, vacío o nulo obtiene una lista vacía")
    void testListarPorMedicoVacio() {
        servicio.solicitarPrueba("medico.a", "1", "RM", "I", "J", "URGENTE");

        assertTrue(servicio.listarPorMedico("medico.z").isEmpty());
        assertTrue(servicio.listarPorMedico("   ").isEmpty());
        assertTrue(servicio.listarPorMedico(null).isEmpty());
    }
}