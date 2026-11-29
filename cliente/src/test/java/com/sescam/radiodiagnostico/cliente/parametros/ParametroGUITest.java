package com.sescam.radiodiagnostico.cliente.parametros;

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
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class ParametroGUITest {

    private VentanaPrueba ventana;
    private ClienteSimulado cliente;

    // ------------------------------------
    // CLIENTE HTTP SIMULADO
    // ------------------------------------

    private static class ClienteSimulado extends ParametrosHttpClient {

        String operacion;

        String categoriaRecibida;
        String claveRecibida;
        String valorRecibido;

        boolean errorConexion;
        boolean respuestaError;

        @Override
        public Respuesta guardarParametro(
                String categoria,
                String claveParametro,
                String valor) {

            operacion = "guardar";

            categoriaRecibida = categoria;
            claveRecibida = claveParametro;
            valorRecibido = valor;

            if (errorConexion) {
                throw new RuntimeException(
                        "Servidor no disponible");
            }

            if (respuestaError) {
                return new Respuesta(
                        400,
                        "Error al guardar");
            }

            return new Respuesta(
                    200,
                    "Parámetro guardado");
        }

        @Override
        public Respuesta consultarParametro(
                String categoria,
                String claveParametro) {

            operacion = "consultar";

            categoriaRecibida = categoria;
            claveRecibida = claveParametro;

            if (errorConexion) {
                throw new RuntimeException(
                        "Servidor no disponible");
            }

            if (respuestaError) {
                return new Respuesta(
                        404,
                        "No existe");
            }

            return new Respuesta(
                    200,
                    "Valor del parámetro");
        }

        @Override
        public Respuesta listarParametros(
                String categoria) {

            operacion = "listar";

            categoriaRecibida = categoria;

            if (errorConexion) {
                throw new RuntimeException(
                        "Servidor no disponible");
            }

            if (respuestaError) {
                return new Respuesta(
                        500,
                        "Error interno");
            }

            return new Respuesta(
                    200,
                    "RM = Resonancia");
        }
    }

    // ------------------------------------
    // VENTANA DE PRUEBA
    // ------------------------------------

    private static class VentanaPrueba extends ParametroGUI {

        String ultimoError;

        public VentanaPrueba(
                ParametrosHttpClient cliente) {

            super(cliente);
        }

        @Override
        protected void mostrarError(
                String mensaje) {

            ultimoError = mensaje;
        }

        public void mostrarErrorOriginal(
                String mensaje) {

            super.mostrarError(mensaje);
        }
    }

    // ------------------------------------
    // PREPARACIÓN
    // ------------------------------------

    @BeforeEach
    public void preparar() throws Exception {

        assumeFalse(
                GraphicsEnvironment.isHeadless(),
                "Se necesita entorno gráfico");

        SwingUtilities.invokeAndWait(() -> {

            cliente = new ClienteSimulado();
            ventana = new VentanaPrueba(cliente);

            escribir("txtUsuario",
                    "admin");

            escribirPassword(
                    "txtClave",
                    "demo");

            escribir(
                    "txtClaveParametro",
                    "RM");

            escribir(
                    "txtValor",
                    "Resonancia");

            JComboBox<?> combo =
                    (JComboBox<?>) obtenerCampo(
                            "cmbCategoria");

            combo.setSelectedItem(
                    "TIPO_PRUEBA");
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

    private Object obtenerCampo(
            String nombre) {

        try {

            Field campo =
                    ParametroGUI.class
                            .getDeclaredField(
                                    nombre);

            campo.setAccessible(true);

            return campo.get(
                    ventana);

        } catch (Exception e) {

            throw new RuntimeException(e);
        }
    }

    private void escribir(
            String nombre,
            String valor) {

        JTextField campo =
                (JTextField) obtenerCampo(
                        nombre);

        campo.setText(valor);
    }

    private void escribirPassword(
            String nombre,
            String valor) {

        JPasswordField campo =
                (JPasswordField) obtenerCampo(
                        nombre);

        campo.setText(valor);
    }

    private void cambiarCampo(
            String nombre,
            String valor)
            throws Exception {

        SwingUtilities.invokeAndWait(
                () -> escribir(
                        nombre,
                        valor));
    }

    private String obtenerResultado() {

        JTextArea area =
                (JTextArea) obtenerCampo(
                        "areaResultado");

        return area.getText();
    }

    private JButton buscarBoton(
            Container contenedor,
            String texto) {

        for (Component c :
                contenedor.getComponents()) {

            if (c instanceof JButton boton
                    && texto.equals(
                            boton.getText())) {

                return boton;
            }

            if (c instanceof Container hijo) {

                JButton encontrado =
                        buscarBoton(
                                hijo,
                                texto);

                if (encontrado != null) {
                    return encontrado;
                }
            }
        }

        return null;
    }

    private void pulsar(
            String texto)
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
    @DisplayName("Crear ventana con cliente")
    public void testConstructorConCliente() {

        assertNotNull(ventana);

        assertEquals(
                "SESCAM - Configuración de Parámetros (CDU5)",
                ventana.getTitle());
    }

    @Test
    @DisplayName("Crear ventana con constructor normal")
    public void testConstructorNormal()
            throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            ParametroGUI otra =
                    new ParametroGUI();

            try {

                assertNotNull(otra);

            } finally {

                otra.dispose();
            }
        });
    }

    @Test
    @DisplayName("Área resultado no editable")
    public void testAreaResultado() {

        JTextArea area =
                (JTextArea) obtenerCampo(
                        "areaResultado");

        assertFalse(area.isEditable());
    }

    // ------------------------------------
    // GUARDAR
    // ------------------------------------

    @Test
    @DisplayName("Guardar correctamente")
    public void testGuardarCorrecto()
            throws Exception {

        pulsar("Guardar");

        assertEquals(
                "guardar",
                cliente.operacion);

        assertEquals(
                "Parámetro guardado",
                obtenerResultado());
    }

    @Test
    @DisplayName("Clave vacía")
    public void testClaveVacia()
            throws Exception {

        cambiarCampo(
                "txtClaveParametro",
                "");

        pulsar("Guardar");

        assertEquals(
                "La clave del parámetro no puede estar vacía.",
                ventana.ultimoError);
    }

    @Test
    @DisplayName("Valor vacío")
    public void testValorVacio()
            throws Exception {

        cambiarCampo(
                "txtValor",
                "");

        pulsar("Guardar");

        assertEquals(
                "El valor no puede estar vacío.",
                ventana.ultimoError);
    }

    // ------------------------------------
    // CONSULTAR
    // ------------------------------------

    @Test
    @DisplayName("Consultar correctamente")
    public void testConsultarCorrecto()
            throws Exception {

        pulsar("Consultar");

        assertEquals(
                "consultar",
                cliente.operacion);

        assertEquals(
                "Valor del parámetro",
                obtenerResultado());
    }

    @Test
    @DisplayName("Consultar con clave vacía")
    public void testConsultarClaveVacia()
            throws Exception {

        cambiarCampo(
                "txtClaveParametro",
                "");

        pulsar("Consultar");

        assertEquals(
                "La clave del parámetro no puede estar vacía.",
                ventana.ultimoError);
    }

    // ------------------------------------
    // LISTAR
    // ------------------------------------

    @Test
    @DisplayName("Listar correctamente")
    public void testListarCorrecto()
            throws Exception {

        pulsar("Listar categoría");

        assertEquals(
                "listar",
                cliente.operacion);

        assertEquals(
                "RM = Resonancia",
                obtenerResultado());
    }

    // ------------------------------------
    // USUARIO Y CONTRASEÑA
    // ------------------------------------

    @Test
    @DisplayName("Usuario vacío")
    public void testUsuarioVacio()
            throws Exception {

        SwingUtilities.invokeAndWait(
                () -> escribir(
                        "txtUsuario",
                        ""));

        pulsar("Guardar");

        assertEquals(
                "Introduce el usuario y la contraseña.",
                ventana.ultimoError);
    }

    @Test
    @DisplayName("Contraseña vacía")
    public void testClaveAccesoVacia()
            throws Exception {

        SwingUtilities.invokeAndWait(
                () -> escribirPassword(
                        "txtClave",
                        ""));

        pulsar("Guardar");

        assertEquals(
                "Introduce el usuario y la contraseña.",
                ventana.ultimoError);
    }

    // ------------------------------------
    // RESPUESTAS DE ERROR
    // ------------------------------------

    @Test
    @DisplayName("Error HTTP al guardar")
    public void testGuardarErrorHttp()
            throws Exception {

        cliente.respuestaError = true;

        pulsar("Guardar");

        assertEquals(
                "Error 400: Error al guardar",
                ventana.ultimoError);
    }

    @Test
    @DisplayName("Error HTTP al consultar")
    public void testConsultarErrorHttp()
            throws Exception {

        cliente.respuestaError = true;

        pulsar("Consultar");

        assertEquals(
                "Error 404: No existe",
                ventana.ultimoError);
    }

    @Test
    @DisplayName("Error HTTP al listar")
    public void testListarErrorHttp()
            throws Exception {

        cliente.respuestaError = true;

        pulsar("Listar categoría");

        assertEquals(
                "Error 500: Error interno",
                ventana.ultimoError);
    }

    // ------------------------------------
    // ERRORES DE CONEXIÓN
    // ------------------------------------

    @Test
    @DisplayName("Error conexión guardar")
    public void testGuardarErrorConexion()
            throws Exception {

        cliente.errorConexion = true;

        pulsar("Guardar");

        assertTrue(
                ventana.ultimoError.contains(
                        "Error al conectar con el servidor"));
    }

    @Test
    @DisplayName("Error conexión consultar")
    public void testConsultarErrorConexion()
            throws Exception {

        cliente.errorConexion = true;

        pulsar("Consultar");

        assertTrue(
                ventana.ultimoError.contains(
                        "Error al conectar con el servidor"));
    }

    @Test
    @DisplayName("Error conexión listar")
    public void testListarErrorConexion()
            throws Exception {

        cliente.errorConexion = true;

        pulsar("Listar categoría");

        assertTrue(
                ventana.ultimoError.contains(
                        "Error al conectar con el servidor"));
    }

    // ------------------------------------
    // COMBO
    // ------------------------------------

    @Test
    @DisplayName("Categorías disponibles")
    public void testCategoriasDisponibles() {

        JComboBox<?> combo =
                (JComboBox<?>) obtenerCampo(
                        "cmbCategoria");

        assertEquals(
                5,
                combo.getItemCount());
    }

    // ------------------------------------
    // DIÁLOGO ORIGINAL
    // ------------------------------------

    @Test
    @DisplayName("Mostrar diálogo original")
    public void testMostrarErrorOriginal()
            throws Exception {

        AtomicBoolean encontrado =
                new AtomicBoolean(false);

        Timer t =
                new Timer(300, e -> {

                    for (Window w :
                            Window.getWindows()) {

                        if (w instanceof JDialog
                                && w.isShowing()) {

                            encontrado.set(true);
                            w.dispose();
                        }
                    }
                });

        t.setRepeats(false);
        t.start();

        SwingUtilities.invokeAndWait(
                () -> ventana
                        .mostrarErrorOriginal(
                                "Error"));

        assertTrue(
                encontrado.get());
    }

    // ------------------------------------
    // MAIN
    // ------------------------------------

    @Test
    @DisplayName("Ejecutar main")
    public void testMain()
            throws Exception {

        ParametroGUI.main(
                new String[0]);

        SwingUtilities.invokeAndWait(
                () -> {});

        ParametroGUI encontrada =
                null;

        for (Window w :
                Window.getWindows()) {

            if (w instanceof ParametroGUI gui
                    && gui != ventana
                    && gui.isVisible()) {

                encontrada = gui;
            }
        }

        assertNotNull(encontrada);

        ParametroGUI abierta =
                encontrada;

        SwingUtilities.invokeAndWait(
                abierta::dispose);
    }
}