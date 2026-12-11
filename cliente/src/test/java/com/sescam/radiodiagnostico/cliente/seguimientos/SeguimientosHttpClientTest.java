package com.sescam.radiodiagnostico.cliente.seguimientos;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sescam.radiodiagnostico.cliente.seguimientos.SeguimientosHttpClient.DatosPrescripcion;
import com.sescam.radiodiagnostico.cliente.seguimientos.SeguimientosHttpClient.Respuesta;

/**
 * Pruebas del cliente HTTP contra el servidor real de seguimientos.
 */
@DisplayName("CDU16 · Cliente · SeguimientosHttpClient")
class SeguimientosHttpClientTest {

    private ServidorSeguimientosDePrueba servidor;
    private SeguimientosHttpClient cliente;

    @BeforeEach
    void setUp() throws IOException {
        servidor = new ServidorSeguimientosDePrueba();
        cliente = new SeguimientosHttpClient(servidor.url());
        cliente.setCredenciales("medico.demo", "demo");
    }

    @AfterEach
    void tearDown() {
        servidor.parar();
    }

    private static DatosPrescripcion datos(String tipo) {
        return new DatosPrescripcion("5", tipo, "Control de nódulo", "PREFERENTE",
                "2027-01-15", 6, 4);
    }

    @Test
    @DisplayName("C1. Prescribe un seguimiento")
    void prescribir() throws Exception {
        Respuesta r = cliente.prescribir(datos("TAC de tórax"));

        assertAll(
                () -> assertEquals(201, r.codigo()),
                () -> assertTrue(r.correcta()),
                () -> assertTrue(r.texto().startsWith("Seguimiento 1 prescrito.")),
                () -> assertTrue(r.texto().contains("Prioridad: PREFERENTE")),
                () -> assertTrue(r.texto().contains("- Revisión 4: 2028-07-15 | solicitud 4")));
    }

    @Test
    @DisplayName("C2. Consulta un seguimiento y los de un paciente")
    void consultarYListar() throws Exception {
        cliente.prescribir(datos("TAC de tórax"));

        Respuesta uno = cliente.consultar(" 1 ");
        Respuesta paciente = cliente.listarPorPaciente("5");

        assertAll(
                () -> assertEquals(200, uno.codigo()),
                () -> assertTrue(uno.texto().startsWith("Seguimiento 1")),
                () -> assertEquals(200, paciente.codigo()),
                () -> assertTrue(paciente.texto().startsWith("Seguimientos del paciente 5: 1")));
    }

    @Test
    @DisplayName("C3. Genera las solicitudes pendientes cuando el CDU2 vuelve")
    void generarPendientes() throws Exception {
        servidor.solicitudesCaidas = true;
        cliente.prescribir(datos("TAC de tórax"));
        servidor.solicitudesCaidas = false;

        Respuesta r = cliente.generarPendientes("1");

        assertAll(
                () -> assertEquals(200, r.codigo()),
                () -> assertTrue(r.texto().startsWith("Solicitudes generadas: 4 de 4.")));
    }

    @Test
    @DisplayName("C4. Devuelve el código y el mensaje de los errores 400, 401, 403, 404 y 409")
    void errores() throws Exception {
        cliente.prescribir(datos("TAC de tórax"));

        Respuesta datosMal = cliente.prescribir(new DatosPrescripcion("0", "TAC", "Control",
                "ORDINARIO", "2027-01-15", 6, 4));
        Respuesta noExiste = cliente.consultar("99");
        Respuesta duplicado = cliente.prescribir(datos("TAC de tórax"));
        cliente.setCredenciales("paciente.demo", "demo");
        Respuesta sinPermiso = cliente.consultar("1");
        cliente.setCredenciales("", "");
        Respuesta sinCredenciales = cliente.consultar("1");

        assertAll(
                () -> assertEquals(400, datosMal.codigo()),
                () -> assertFalse(datosMal.correcta()),
                () -> assertTrue(datosMal.texto().contains("ID de paciente")),
                () -> assertEquals(404, noExiste.codigo()),
                () -> assertEquals("No existe el seguimiento 99.", noExiste.texto()),
                () -> assertEquals(409, duplicado.codigo()),
                () -> assertEquals(403, sinPermiso.codigo()),
                () -> assertTrue(sinPermiso.texto().contains("SOLICITAR_PRUEBAS")),
                () -> assertEquals(401, sinCredenciales.codigo()));
    }

    @Test
    @DisplayName("C5. Codifica tildes, espacios y caracteres especiales del formulario")
    void codificacion() throws Exception {
        Respuesta r = cliente.prescribir(new DatosPrescripcion(" 5 ", "Ecografía 1+1 & más",
                "Revisión 50% = control", "urgente", " 2027-01-15 ", 3, 2));

        assertAll(
                () -> assertEquals(201, r.codigo()),
                () -> assertTrue(r.texto().contains("Tipo de prueba: Ecografía 1+1 & más")),
                () -> assertTrue(r.texto().contains("Indicación clínica: Revisión 50% = control")),
                () -> assertTrue(r.texto().contains("Prioridad: URGENTE")),
                () -> assertTrue(r.texto().contains("Periodicidad: cada 3 meses")));
    }

    @Test
    @DisplayName("C6. Si el servidor no está disponible lanza IOException")
    void servidorNoDisponible() {
        servidor.parar();

        assertThrows(IOException.class, () -> cliente.consultar("1"));
    }

    @Test
    @DisplayName("C7. El constructor por defecto se crea sin conectarse")
    void constructorPorDefecto() {
        SeguimientosHttpClient porDefecto = new SeguimientosHttpClient();
        porDefecto.setCredenciales(null, null);

        assertTrue(porDefecto instanceof SeguimientosHttpClient);
    }
}
