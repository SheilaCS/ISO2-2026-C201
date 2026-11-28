package com.sescam.radiodiagnostico.cliente.solicitudes;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class SolicitudGUITest {

    private VentanaPrueba ventana;
    private ClienteSimulado cliente;

    // ------------------------------------
    // CLIENTE HTTP SIMULADO
    // ------------------------------------

    private static class ClienteSimulado extends SolicitudHttpClient {

        String operacion;

        int idPacienteRecibido = -1;
        int idSolicitudRecibido = -1;

        String tipoRecibido;
        String indicacionRecibida;
        String justificacionRecibida;
        String prioridadRecibida;

        boolean errorConexion;
        boolean respuestaError;

        @Override
        public Respuesta crearSolicitud(
                int idPaciente,
                String tipoPrueba,
                String indicacionClinica,
                String justificacion,
                String prioridad) {

            operacion = "crear";

            idPacienteRecibido = idPaciente;
            tipoRecibido = tipoPrueba;
            indicacionRecibida = indicacionClinica;
            justificacionRecibida = justificacion;
            prioridadRecibida = prioridad;

            if (errorConexion) {
                throw new RuntimeException("Servidor no disponible");
            }

            if (respuestaError) {
                return new Respuesta(
                        400,
                        "Peticion incorrecta");
            }

            return new Respuesta(
                    201,
                    "Solicitud creada correctamente");
        }

        @Override
        public Respuesta consultarSolicitud(
                int idSolicitud) {

            operacion = "consultar";

            idSolicitudRecibido = idSolicitud;

            if (errorConexion) {
                throw new RuntimeException("Servidor no disponible");
            }

            if (respuestaError) {
                return new Respuesta(
                        404,
                        "Solicitud no encontrada");
            }

            return new Respuesta(
                    200,
                    "Solicitud consultada correctamente");
        }
    }

    // ------------------------------------
    // VENTANA DE PRUEBA
    // ------------------------------------

    private static class VentanaPrueba extends SolicitudGUI {

        String ultimoError;

        public VentanaPrueba(SolicitudHttpClient cliente) {
            super(cliente);
        }

        @Override
        protected void mostrarError(String mensaje) {
            ultimoError = mensaje;
        }

        public void mostrarErrorOriginal(String mensaje) {
            super.mostrarError(mensaje);
        }
    }

    // ------------------------------------
    // PREPARACION
    // ------------------------------------

    @BeforeEach
    public void preparar() throws Exception {

        assumeFalse(
                GraphicsEnvironment.isHeadless(),
                "Se necesita un entorno grafico");

        SwingUtilities.invokeAndWait(() -> {

            cliente = new ClienteSimulado();
            ventana = new VentanaPrueba(cliente);

            escribir("txtUsuario", "medico");
            escribirPassword("txtClave", "demo");
            escribir("txtIdPaciente", "5");
            escribir("txtTipoPrueba", "TAC");
            escribir("txtIndicacion", "Dolor lumbar");
            escribir("txtJustificacion", "Control");

            JComboBox<?> combo =
                    (JComboBox<?>) obtenerCampo("cmbPrioridad");

            combo.setSelectedItem("URGENTE");

            escribir("txtIdSolicitud", "3");
        });
    }

    @AfterEach
    public void finalizar() throws Exception {

        if (ventana != null) {
            SwingUtilities.invokeAndWait(
                    () -> ventana.dispose());
        }
    }

    // ------------------------------------
    // AUXILIARES
    // ------------------------------------

    private Object obtenerCampo(String nombre) {

        try {

            Field campo =
                    SolicitudGUI.class
                            .getDeclaredField(nombre);

            campo.setAccessible(true);

            return campo.get(ventana);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void escribir(String nombre, String valor) {

        JTextField campo =
                (JTextField) obtenerCampo(nombre);

        campo.setText(valor);
    }

    private void escribirPassword(String nombre,
            String valor) {

        JPasswordField campo =
                (JPasswordField) obtenerCampo(nombre);

        campo.setText(valor);
    }

    private void cambiarCampo(String nombre,
            String valor) throws Exception {

        SwingUtilities.invokeAndWait(
                () -> escribir(nombre, valor));
    }

    private String obtenerResultado() {

        JTextArea area =
                (JTextArea) obtenerCampo("areaResultado");

        return area.getText();
    }

    private JButton buscarBoton(
            Container contenedor,
            String texto) {

        for (Component c : contenedor.getComponents()) {

            if (c instanceof JButton boton
                    && texto.equals(boton.getText())) {
                return boton;
            }

            if (c instanceof Container hijo) {

                JButton encontrado =
                        buscarBoton(hijo, texto);

                if (encontrado != null) {
                    return encontrado;
                }
            }
        }

        return null;
    }

    private void pulsar(String texto)
            throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            JButton boton =
                    buscarBoton(
                            ventana.getContentPane(),
                            texto);

            assertNotNull(boton);

            boton.doClick();
        });
    }

    // ------------------------------------
    // CONSTRUCTORES
    // ------------------------------------

    @Test
    @DisplayName("Crear ventana con cliente simulado")
    public void testConstructorConCliente() {

        assertNotNull(ventana);

        assertEquals(
                "SESCAM - Solicitud de pruebas diagnósticas (CDU2)",
                ventana.getTitle());

        assertEquals(700,
                ventana.getWidth());

        assertEquals(560,
                ventana.getHeight());
    }

    @Test
    @DisplayName("Crear ventana con constructor normal")
    public void testConstructorNormal()
            throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            SolicitudGUI otra =
                    new SolicitudGUI();

            try {

                assertNotNull(otra);

                assertEquals(
                        "SESCAM - Solicitud de pruebas diagnósticas (CDU2)",
                        otra.getTitle());

            } finally {
                otra.dispose();
            }
        });
    }

    @Test
    @DisplayName("Area resultado no editable")
    public void testAreaResultado() {

        JTextArea area =
                (JTextArea) obtenerCampo("areaResultado");

        assertNotNull(area);
        assertFalse(area.isEditable());
    }

    // ------------------------------------
    // CREAR SOLICITUD
    // ------------------------------------

    @Test
    @DisplayName("Crear solicitud correctamente")
    public void testCrearCorrecto()
            throws Exception {

        pulsar("Crear Solicitud");

        assertEquals(
                "crear",
                cliente.operacion);

        assertEquals(
                "Solicitud creada correctamente",
                obtenerResultado());
    }

    @Test
    @DisplayName("Enviar correctamente todos los datos")
    public void testCrearArgumentos()
            throws Exception {

        pulsar("Crear Solicitud");

        assertEquals(5,
                cliente.idPacienteRecibido);

        assertEquals("TAC",
                cliente.tipoRecibido);

        assertEquals("Dolor lumbar",
                cliente.indicacionRecibida);

        assertEquals("Control",
                cliente.justificacionRecibida);

        assertEquals("URGENTE",
                cliente.prioridadRecibida);
    }

    @Test
    @DisplayName("Rechazar ID paciente incorrecto")
    public void testCrearIdPacienteIncorrecto()
            throws Exception {

        cambiarCampo(
                "txtIdPaciente",
                "abc");

        pulsar("Crear Solicitud");

        assertTrue(
                ventana.ultimoError.contains(
                        "ID de paciente"));

        assertNull(cliente.operacion);
    }

    @Test
    @DisplayName("Rechazar tipo de prueba vacio")
    public void testTipoVacio()
            throws Exception {

        cambiarCampo(
                "txtTipoPrueba",
                " ");

        pulsar("Crear Solicitud");

        assertEquals(
                "El tipo de prueba no puede estar vacío.",
                ventana.ultimoError);
    }

    @Test
    @DisplayName("Rechazar indicacion vacia")
    public void testIndicacionVacia()
            throws Exception {

        cambiarCampo(
                "txtIndicacion",
                " ");

        pulsar("Crear Solicitud");

        assertEquals(
                "La indicación clínica no puede estar vacía.",
                ventana.ultimoError);
    }

    @Test
    @DisplayName("Rechazar justificacion vacia")
    public void testJustificacionVacia()
            throws Exception {

        cambiarCampo(
                "txtJustificacion",
                " ");

        pulsar("Crear Solicitud");

        assertEquals(
                "La justificación no puede estar vacía.",
                ventana.ultimoError);
    }

    @Test
    @DisplayName("Rechazar usuario vacio")
    public void testUsuarioVacio()
            throws Exception {

        SwingUtilities.invokeAndWait(() ->
                escribir("txtUsuario", ""));

        pulsar("Crear Solicitud");

        assertEquals(
                "Introduce el usuario y la contraseña.",
                ventana.ultimoError);
    }

    @Test
    @DisplayName("Rechazar contraseña vacia")
    public void testPasswordVacia()
            throws Exception {

        SwingUtilities.invokeAndWait(() ->
                escribirPassword("txtClave", ""));

        pulsar("Crear Solicitud");

        assertEquals(
                "Introduce el usuario y la contraseña.",
                ventana.ultimoError);
    }

    // ------------------------------------
    // CONSULTAR
    // ------------------------------------

    @Test
    @DisplayName("Consultar solicitud correctamente")
    public void testConsultarCorrecto()
            throws Exception {

        pulsar("Consultar Solicitud");

        assertEquals(
                "consultar",
                cliente.operacion);

        assertEquals(
                3,
                cliente.idSolicitudRecibido);

        assertEquals(
                "Solicitud consultada correctamente",
                obtenerResultado());
    }

    @Test
    @DisplayName("Rechazar ID solicitud incorrecto")
    public void testConsultarIdIncorrecto()
            throws Exception {

        cambiarCampo(
                "txtIdSolicitud",
                "abc");

        pulsar("Consultar Solicitud");

        assertEquals(
                "El ID de solicitud debe ser un entero positivo.",
                ventana.ultimoError);

        assertNull(cliente.operacion);
    }

    // ------------------------------------
    // RESPUESTAS DE ERROR DEL SERVIDOR
    // ------------------------------------

    @Test
    @DisplayName("Mostrar error HTTP al crear")
    public void testCrearRespuestaError()
            throws Exception {

        cliente.respuestaError = true;

        pulsar("Crear Solicitud");

        assertEquals(
                "Error 400: Peticion incorrecta",
                ventana.ultimoError);
    }

    @Test
    @DisplayName("Mostrar error HTTP al consultar")
    public void testConsultarRespuestaError()
            throws Exception {

        cliente.respuestaError = true;

        pulsar("Consultar Solicitud");

        assertEquals(
                "Error 404: Solicitud no encontrada",
                ventana.ultimoError);
    }

    // ------------------------------------
    // ERRORES DE CONEXION
    // ------------------------------------

    @Test
    @DisplayName("Error conexion al crear")
    public void testCrearErrorConexion()
            throws Exception {

        cliente.errorConexion = true;

        pulsar("Crear Solicitud");

        assertTrue(
                ventana.ultimoError.contains(
                        "Error al conectar con el servidor"));
    }

    @Test
    @DisplayName("Error conexion al consultar")
    public void testConsultarErrorConexion()
            throws Exception {

        cliente.errorConexion = true;

        pulsar("Consultar Solicitud");

        assertTrue(
                ventana.ultimoError.contains(
                        "Error al conectar con el servidor"));
    }

    // ------------------------------------
    // METODO ORIGINAL DE ERROR
    // ------------------------------------

    @Test
    @DisplayName("Mostrar dialogo de error original")
    public void testMostrarErrorOriginal()
            throws Exception {

        AtomicBoolean dialogo =
                new AtomicBoolean(false);

        Timer timer = new Timer(300, e -> {

            for (Window w : Window.getWindows()) {

                if (w instanceof JDialog
                        && w.isShowing()) {

                    dialogo.set(true);
                    w.dispose();
                }
            }
        });

        timer.setRepeats(false);
        timer.start();

        SwingUtilities.invokeAndWait(
                () -> ventana.mostrarErrorOriginal(
                        "Error de prueba"));

        assertTrue(dialogo.get());
    }

    // ------------------------------------
    // MAIN
    // ------------------------------------

    @Test
    @DisplayName("Ejecutar metodo main")
    public void testMain()
            throws Exception {

        SolicitudGUI.main(new String[0]);

        SwingUtilities.invokeAndWait(() -> {});

        SolicitudGUI encontrada = null;

        for (Window w : Window.getWindows()) {

            if (w instanceof SolicitudGUI gui
                    && gui != ventana
                    && gui.isVisible()) {

                encontrada = gui;
            }
        }

        assertNotNull(encontrada);

        SolicitudGUI abierta = encontrada;

        SwingUtilities.invokeAndWait(
                abierta::dispose);
    }
}