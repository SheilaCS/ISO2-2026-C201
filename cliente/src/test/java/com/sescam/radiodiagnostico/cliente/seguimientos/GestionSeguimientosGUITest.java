package com.sescam.radiodiagnostico.cliente.seguimientos;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Frame;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Optional;

import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sescam.radiodiagnostico.solicitudes.Prioridad;

/**
 * Pruebas de la pantalla contra el servidor real de seguimientos en un puerto libre.
 */
@DisplayName("CDU16 · Cliente · GestionSeguimientosGUI (pantalla)")
class GestionSeguimientosGUITest {

    private ServidorSeguimientosDePrueba servidor;
    private GestionSeguimientosGUI ventana;

    @BeforeEach
    void setUp() throws Exception {
        servidor = new ServidorSeguimientosDePrueba();
        SeguimientosHttpClient cliente = new SeguimientosHttpClient(servidor.url());
        SwingUtilities.invokeAndWait(() -> ventana = new GestionSeguimientosGUI(cliente));
    }

    @AfterEach
    void tearDown() throws Exception {
        SwingUtilities.invokeAndWait(() -> ventana.dispose());
        servidor.parar();
    }

    // ----- utilidades -----

    private static Optional<Component> buscar(Container raiz, java.util.function.Predicate<Component> condicion) {
        for (Component c : raiz.getComponents()) {
            if (condicion.test(c)) {
                return Optional.of(c);
            }
            if (c instanceof Container hijo) {
                Optional<Component> encontrado = buscar(hijo, condicion);
                if (encontrado.isPresent()) {
                    return encontrado;
                }
            }
        }
        return Optional.empty();
    }

    private <T extends Component> T campo(String nombre, Class<T> tipo) {
        return tipo.cast(buscar(ventana.getContentPane(),
                c -> nombre.equals(c.getName())).orElseThrow());
    }

    private void escribir(String nombre, String texto) throws Exception {
        SwingUtilities.invokeAndWait(() -> campo(nombre, JTextField.class).setText(texto));
    }

    private void credenciales(String usuario) throws Exception {
        escribir("usuario", usuario);
        escribir("clave", "demo");
    }

    private void pulsar(String texto) throws Exception {
        SwingUtilities.invokeAndWait(() -> ((AbstractButton) buscar(ventana.getContentPane(),
                c -> c instanceof AbstractButton b && texto.equals(b.getText()))
                .orElseThrow()).doClick());
    }

    private String resultado() throws Exception {
        String[] texto = new String[1];
        SwingUtilities.invokeAndWait(() -> texto[0] = campo("resultado", JTextArea.class).getText());
        return texto[0];
    }

    /** Rellena una prescripción válida de TAC de tórax para el paciente 5. */
    private void rellenarPrescripcion() throws Exception {
        escribir("idPaciente", "5");
        escribir("tipoPrueba", "TAC de tórax");
        escribir("indicacionClinica", "Control de nódulo pulmonar");
        escribir("fechaPrimeraRevision", "2027-01-15");
    }

    // ----- pruebas -----

    @Test
    @DisplayName("P1. La ventana muestra su título, el mensaje inicial y los valores por defecto")
    void ventanaInicial() throws Exception {
        assertAll(
                () -> assertEquals("SESCAM - Seguimientos periódicos", ventana.getTitle()),
                () -> assertEquals("Introduce tus credenciales de médico.", resultado()),
                () -> assertEquals(LocalDate.now().plusMonths(1).toString(),
                        campo("fechaPrimeraRevision", JTextField.class).getText()),
                () -> assertEquals(6, campo("meses", JSpinner.class).getValue()),
                () -> assertEquals(4, campo("revisiones", JSpinner.class).getValue()),
                () -> assertEquals(Prioridad.values().length,
                        campo("prioridad", JComboBox.class).getItemCount()));
    }

    @Test
    @DisplayName("P2. Sin credenciales pide usuario y contraseña")
    void sinCredenciales() throws Exception {
        rellenarPrescripcion();

        pulsar("Prescribir seguimiento");

        assertEquals("Debes introducir usuario y contraseña.", resultado());
    }

    @Test
    @DisplayName("P3. Valida los datos de la prescripción antes de enviarlos")
    void validacionesPrescripcion() throws Exception {
        credenciales("medico.demo");
        rellenarPrescripcion();

        escribir("idPaciente", "0");
        pulsar("Prescribir seguimiento");
        String paciente = resultado();

        escribir("idPaciente", "5");
        escribir("tipoPrueba", " ");
        pulsar("Prescribir seguimiento");
        String tipo = resultado();

        escribir("tipoPrueba", "TAC");
        escribir("indicacionClinica", "x".repeat(501));
        pulsar("Prescribir seguimiento");
        String indicacion = resultado();

        escribir("indicacionClinica", "Control");
        escribir("fechaPrimeraRevision", "15/01/2027");
        pulsar("Prescribir seguimiento");
        String fecha = resultado();

        assertAll(
                () -> assertEquals("El ID de paciente debe ser un número entero mayor que 0.",
                        paciente),
                () -> assertEquals("Debes indicar el tipo de prueba (máximo 100 caracteres).", tipo),
                () -> assertEquals("Debes indicar la indicación clínica (máximo 500 caracteres).",
                        indicacion),
                () -> assertEquals(
                        "La fecha de la primera revisión debe tener el formato AAAA-MM-DD.", fecha));
    }

    @Test
    @DisplayName("P4. Valida el ID de seguimiento al consultar y al generar")
    void validacionesSeguimiento() throws Exception {
        credenciales("medico.demo");
        String mensaje = "El ID de seguimiento debe ser un número entero mayor que 0.";

        escribir("idSeguimiento", "abc");
        pulsar("Consultar seguimiento");
        String consultar = resultado();
        escribir("idSeguimiento", "");
        pulsar("Generar solicitudes pendientes");
        String generar = resultado();

        assertAll(
                () -> assertEquals(mensaje, consultar),
                () -> assertEquals(mensaje, generar));
    }

    @Test
    @DisplayName("P5. El médico prescribe un seguimiento y ve sus revisiones")
    void prescribir() throws Exception {
        credenciales("medico.demo");
        rellenarPrescripcion();
        SwingUtilities.invokeAndWait(() -> {
            campo("prioridad", JComboBox.class).setSelectedItem(Prioridad.URGENTE);
            campo("meses", JSpinner.class).setValue(3);
            campo("revisiones", JSpinner.class).setValue(2);
        });

        pulsar("Prescribir seguimiento");
        String texto = resultado();

        assertAll(
                () -> assertTrue(texto.startsWith("Seguimiento 1 prescrito."), texto),
                () -> assertTrue(texto.contains("Solicitudes generadas: 2 de 2.")),
                () -> assertTrue(texto.contains("Prioridad: URGENTE")),
                () -> assertTrue(texto.contains("- Revisión 2: 2027-04-15 | solicitud 2")),
                () -> assertTrue(Arrays.equals(new char[] {'d', 'e', 'm', 'o'},
                        campo("clave", JPasswordField.class).getPassword()),
                        "la contraseña se mantiene en el campo para la siguiente operación"));
    }

    @Test
    @DisplayName("P6. Consulta, lista por paciente y genera pendientes")
    void consultarListarYGenerar() throws Exception {
        credenciales("medico.demo");
        rellenarPrescripcion();
        servidor.solicitudesCaidas = true;
        pulsar("Prescribir seguimiento");
        String prescrito = resultado();
        servidor.solicitudesCaidas = false;

        escribir("idSeguimiento", "1");
        pulsar("Consultar seguimiento");
        String consulta = resultado();
        pulsar("Seguimientos del paciente");
        String lista = resultado();
        pulsar("Generar solicitudes pendientes");
        String generado = resultado();
        pulsar("Generar solicitudes pendientes");
        String repetido = resultado();

        assertAll(
                () -> assertTrue(prescrito.contains("Solicitudes generadas: 0 de 4.")),
                () -> assertTrue(consulta.startsWith("Seguimiento 1\nPaciente: 5")),
                () -> assertTrue(lista.startsWith("Seguimientos del paciente 5: 1")),
                () -> assertTrue(generado.startsWith("Solicitudes generadas: 4 de 4.")),
                () -> assertTrue(repetido.startsWith("Error 409: "), repetido));
    }

    @Test
    @DisplayName("P7. Un usuario sin el permiso SOLICITAR_PRUEBAS recibe el error 403")
    void accesoNoAutorizado() throws Exception {
        credenciales("paciente.demo");
        rellenarPrescripcion();

        pulsar("Seguimientos del paciente");

        assertTrue(resultado().startsWith("Error 403: "));
    }

    @Test
    @DisplayName("P8. Si el servidor no está disponible muestra un mensaje de conexión")
    void servidorNoDisponible() throws Exception {
        servidor.parar();
        credenciales("medico.demo");
        escribir("idSeguimiento", "1");

        pulsar("Consultar seguimiento");

        assertEquals("No se puede conectar con el servidor de seguimientos (puerto 8095).",
                resultado());
    }

    @Test
    @DisplayName("P9. El método main abre la pantalla")
    void metodoMain() throws Exception {
        GestionSeguimientosGUI.main(new String[0]);
        SwingUtilities.invokeAndWait(() -> { });

        Frame abierta = Arrays.stream(Frame.getFrames())
                .filter(f -> f != ventana && f.isVisible()
                        && "SESCAM - Seguimientos periódicos".equals(f.getTitle()))
                .findFirst().orElseThrow();
        SwingUtilities.invokeAndWait(abierta::dispose);
    }
}
