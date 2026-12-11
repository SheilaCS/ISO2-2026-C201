package com.sescam.radiodiagnostico.cliente.integraciones;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

@DisplayName("CDU22 · Pantalla de integraciones")
class IntegracionesGUITest {

    private ClienteFalso cliente;
    private PantallaPrueba pantalla;

    @BeforeEach
    void preparar() throws Exception {
        assumeFalse(
                GraphicsEnvironment.isHeadless(),
                "La prueba Swing necesita un entorno gráfico.");

        cliente = new ClienteFalso();

        SwingUtilities.invokeAndWait(() ->
                pantalla = new PantallaPrueba(cliente));
    }

    @AfterEach
    void cerrar() throws Exception {
        if (pantalla != null) {
            SwingUtilities.invokeAndWait(() -> pantalla.dispose());
        }
    }

    @Test
    @DisplayName("Crea la pantalla con los cuatro sistemas y tabla no editable")
    void creaPantalla() throws Exception {
        enEdt(() -> {
            JComboBox<?> sistemas = campo("cmbSistema");
            JTable tabla = campo("tabla");

            assertAll(
                    () -> assertEquals(
                            "SESCAM - Configuración de integraciones",
                            pantalla.getTitle()),
                    () -> assertEquals(4, sistemas.getItemCount()),
                    () -> assertEquals("SSO", sistemas.getItemAt(0)),
                    () -> assertEquals("HCE", sistemas.getItemAt(1)),
                    () -> assertEquals("ADMISION", sistemas.getItemAt(2)),
                    () -> assertEquals("RIS_PACS", sistemas.getItemAt(3)),
                    () -> assertEquals(3, tabla.getColumnCount()),
                    () -> assertEquals(0, tabla.getRowCount())
            );

            tabla.getModel();
            assertFalse(tabla.getModel().isCellEditable(0, 0));
        });
    }

    @Test
    @DisplayName("Rechaza campos de acceso vacíos sin llamar al cliente")
    void rechazaCredencialesVacias() throws Exception {
        pulsar("btnListar");

        Aviso aviso = esperarAviso();

        assertAll(
                () -> assertTrue(aviso.error()),
                () -> assertTrue(
                        aviso.mensaje().contains("usuario")),
                () -> assertEquals(0, cliente.operaciones)
        );

        enEdt(() -> {
            JButton boton = campo("btnListar");
            assertTrue(boton.isEnabled());
        });
    }

    @Test
    @DisplayName("Rechaza guardar sin dirección y limpia la contraseña")
    void rechazaDireccionVacia() throws Exception {
        credenciales();
        pulsar("btnGuardar");

        Aviso aviso = esperarAviso();

        assertAll(
                () -> assertTrue(aviso.error()),
                () -> assertTrue(
                        aviso.mensaje().contains("dirección")),
                () -> assertEquals(0, cliente.operaciones)
        );

        comprobarClaveVacia();
    }

    @Test
    @DisplayName("Guarda la configuración, carga la tabla y limpia credenciales")
    void guardaConfiguracion() throws Exception {
        credenciales();

        enEdt(() -> {
            JComboBox<String> sistemas = campo("cmbSistema");
            JTextField url = campo("txtUrl");
            JCheckBox activa = campo("chkActiva");

            sistemas.setSelectedItem("HCE");
            url.setText("https://localhost/hce");
            activa.setSelected(true);
        });

        pulsar("btnGuardar");
        Aviso aviso = esperarAviso();

        assertAll(
                () -> assertFalse(aviso.error()),
                () -> assertEquals("guardar", cliente.ultimaOperacion),
                () -> assertEquals("HCE", cliente.sistema),
                () -> assertEquals(
                        "https://localhost/hce", cliente.url),
                () -> assertTrue(cliente.activa),
                () -> assertEquals(
                        "admin.demo", cliente.usuario),
                () -> assertTrue(cliente.credencialesLimpias)
        );

        enEdt(() -> {
            JTable tabla = campo("tabla");
            JButton guardar = campo("btnGuardar");

            assertAll(
                    () -> assertEquals(1, tabla.getRowCount()),
                    () -> assertEquals("HCE", tabla.getValueAt(0, 0)),
                    () -> assertEquals(
                            "https://localhost/hce",
                            tabla.getValueAt(0, 1)),
                    () -> assertEquals(true, tabla.getValueAt(0, 2)),
                    () -> assertTrue(guardar.isEnabled())
            );
        });

        comprobarClaveVacia();
    }

    @Test
    @DisplayName("Consultar utiliza el sistema seleccionado")
    void consultaSistema() throws Exception {
        credenciales();

        enEdt(() -> {
            JComboBox<String> sistemas = campo("cmbSistema");
            sistemas.setSelectedItem("RIS_PACS");
        });

        // Una respuesta vacía provoca el aviso de listado vacío.
        cliente.respuesta = "";

        pulsar("btnConsultar");
        Aviso aviso = esperarAviso();

        assertAll(
                () -> assertFalse(aviso.error()),
                () -> assertEquals("consultar", cliente.ultimaOperacion),
                () -> assertEquals("RIS_PACS", cliente.sistema)
        );
    }

    @Test
    @DisplayName("Aplica el estado seleccionado")
    void cambiaEstado() throws Exception {
        credenciales();

        enEdt(() -> {
            JComboBox<String> sistemas = campo("cmbSistema");
            JCheckBox activa = campo("chkActiva");

            sistemas.setSelectedItem("ADMISION");
            activa.setSelected(false);
        });

        pulsar("btnEstado");
        Aviso aviso = esperarAviso();

        assertAll(
                () -> assertFalse(aviso.error()),
                () -> assertEquals("estado", cliente.ultimaOperacion),
                () -> assertEquals("ADMISION", cliente.sistema),
                () -> assertFalse(cliente.activa)
        );
    }

    @Test
    @DisplayName("Muestra una comprobación HTTP correcta")
    void muestraComprobacionCorrecta() throws Exception {
        credenciales();

        cliente.respuesta =
                "disponible=true&codigoHttp=200&mensaje=Correcto";

        pulsar("btnComprobar");
        Aviso aviso = esperarAviso();

        assertAll(
                () -> assertFalse(aviso.error()),
                () -> assertEquals(
                        "comprobar", cliente.ultimaOperacion),
                () -> assertTrue(
                        aviso.mensaje().contains("200")),
                () -> assertTrue(
                        aviso.mensaje().contains("no verifica el protocolo"))
        );
    }

    @Test
    @DisplayName("Una comprobación negativa muestra el resultado sin bloquear botones")
    void muestraComprobacionNegativa() throws Exception {
        credenciales();

        cliente.respuesta =
                "disponible=false&codigoHttp=503&mensaje=No+disponible";

        pulsar("btnComprobar");
        Aviso aviso = esperarAviso();

        assertAll(
                () -> assertTrue(aviso.error()),
                () -> assertTrue(
                        aviso.mensaje().contains("503")),
                () -> assertTrue(cliente.credencialesLimpias)
        );

        enEdt(() -> {
            JButton boton = campo("btnComprobar");
            assertTrue(boton.isEnabled());
        });
    }

    @Test
    @DisplayName("Rechaza un resultado de comprobación incoherente")
    void rechazaComprobacionIncoherente() throws Exception {
        credenciales();

        cliente.respuesta =
                "disponible=true&codigoHttp=503&mensaje=Incorrecto";

        pulsar("btnComprobar");
        Aviso aviso = esperarAviso();

        assertAll(
                () -> assertTrue(aviso.error()),
                () -> assertTrue(
                        aviso.mensaje().contains("incoherente"))
        );
    }

    @Test
    @DisplayName("Gestiona un fallo de comunicación y limpia la contraseña")
    void gestionaFalloComunicacion() throws Exception {
        credenciales();
        cliente.fallo = new IOException("Servidor no disponible.");

        pulsar("btnListar");
        Aviso aviso = esperarAviso();

        assertAll(
                () -> assertTrue(aviso.error()),
                () -> assertEquals(
                        "Servidor no disponible.", aviso.mensaje()),
                () -> assertTrue(cliente.credencialesLimpias)
        );

        comprobarClaveVacia();

        enEdt(() -> {
            JButton boton = campo("btnListar");
            assertTrue(boton.isEnabled());
        });
    }

    @Test
    @DisplayName("Rechaza datos de tabla incorrectos sin mostrar filas parciales")
    void rechazaRespuestaIncorrecta() throws Exception {
        credenciales();

        cliente.respuesta =
                "sistema=SSO&url=https%3A%2F%2Flocalhost&activa=true\n"
                + "sistema=OTRO&url=https%3A%2F%2Flocalhost&activa=true";

        pulsar("btnListar");
        Aviso aviso = esperarAviso();

        assertTrue(aviso.error());

        enEdt(() -> {
            JTable tabla = campo("tabla");
            assertEquals(0, tabla.getRowCount());
        });
    }

    @Test
    @DisplayName("Seleccionar una fila rellena el formulario y Limpiar lo reinicia")
    void seleccionaYLimpia() throws Exception {
        enEdt(() -> {
            JTable tabla = campo("tabla");

            var modelo = (javax.swing.table.DefaultTableModel)
                    tabla.getModel();

            modelo.addRow(new Object[]{
                    "HCE", "https://localhost/hce", true});

            tabla.setRowSelectionInterval(0, 0);

            JComboBox<?> sistemas = campo("cmbSistema");
            JTextField url = campo("txtUrl");
            JCheckBox activa = campo("chkActiva");

            assertAll(
                    () -> assertEquals(
                            "HCE", sistemas.getSelectedItem()),
                    () -> assertEquals(
                            "https://localhost/hce", url.getText()),
                    () -> assertTrue(activa.isSelected())
            );
        });

        credenciales();
        pulsar("btnLimpiar");

        enEdt(() -> {
            JTextField usuario = campo("txtUsuario");
            JTextField url = campo("txtUrl");
            JPasswordField clave = campo("txtClave");
            JComboBox<?> sistemas = campo("cmbSistema");
            JCheckBox activa = campo("chkActiva");
            JTable tabla = campo("tabla");

            assertAll(
                    () -> assertEquals("", usuario.getText()),
                    () -> assertEquals("", url.getText()),
                    () -> assertEquals(0, clave.getPassword().length),
                    () -> assertEquals(
                            "SSO", sistemas.getSelectedItem()),
                    () -> assertFalse(activa.isSelected()),
                    () -> assertEquals(0, tabla.getRowCount())
            );
        });

        assertTrue(cliente.credencialesLimpias);
    }

    private void credenciales() throws Exception {
        enEdt(() -> {
            JTextField usuario = campo("txtUsuario");
            JPasswordField clave = campo("txtClave");

            usuario.setText("  admin.demo  ");
            clave.setText("demo");
        });
    }

    private void comprobarClaveVacia() throws Exception {
        enEdt(() -> {
            JPasswordField clave = campo("txtClave");
            assertEquals(0, clave.getPassword().length);
        });
    }

    private void pulsar(String nombre) throws Exception {
        enEdt(() -> {
            JButton boton = campo(nombre);
            boton.doClick();
        });
    }

    private Aviso esperarAviso() throws Exception {
        Aviso aviso = pantalla.avisos.poll(10, TimeUnit.SECONDS);

        assertNotNull(aviso, "La pantalla no mostró el resultado esperado.");

        // Espera a que done() termine también su bloque finally.
        enEdt(() -> {
        });

        return aviso;
    }

    @SuppressWarnings("unchecked")
    private <T> T campo(String nombre) {
        try {
            Field campo = IntegracionesGUI.class.getDeclaredField(nombre);
            campo.setAccessible(true);
            return (T) campo.get(pantalla);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(
                    "No se encuentra el campo " + nombre, e);
        }
    }

    private static void enEdt(Runnable accion) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            try {
                accion.run();
            } catch (Throwable e) {
                error.set(e);
            }
        });

        if (error.get() instanceof Error fallo) {
            throw fallo;
        }

        if (error.get() != null) {
            throw new RuntimeException(error.get());
        }
    }

    private record Aviso(boolean error, String mensaje) {
    }

    private static class PantallaPrueba extends IntegracionesGUI {

        private final LinkedBlockingQueue<Aviso> avisos =
                new LinkedBlockingQueue<>();

        PantallaPrueba(IntegracionesHttpClient cliente) {
            super(cliente);
        }

        @Override
        protected void mostrarError(String mensaje) {
            avisos.add(new Aviso(true, mensaje));
        }

        @Override
        protected void mostrarInfo(String mensaje) {
            avisos.add(new Aviso(false, mensaje));
        }
    }

    private static class ClienteFalso extends IntegracionesHttpClient {

        private int operaciones;
        private String ultimaOperacion;
        private String usuario;
        private String sistema;
        private String url;
        private boolean activa;
        private boolean credencialesLimpias;

        private IOException fallo;
        private String respuesta = "";

        @Override
        public void setCredenciales(String usuario, char[] clave) {
            this.usuario = usuario;
            credencialesLimpias = false;
        }

        @Override
        public void limpiarCredenciales() {
            credencialesLimpias = true;
        }

        @Override
        public String listar() throws IOException {
            return responder("listar");
        }

        @Override
        public String consultar(String sistema) throws IOException {
            this.sistema = sistema;
            return responder("consultar");
        }

        @Override
        public String guardar(
                String sistema, String url, boolean activa)
                throws IOException {

            this.sistema = sistema;
            this.url = url;
            this.activa = activa;

            responder("guardar");

            return "sistema=" + sistema
                    + "&url=" + java.net.URLEncoder.encode(
                            url, java.nio.charset.StandardCharsets.UTF_8)
                    + "&activa=" + activa;
        }

        @Override
        public String cambiarEstado(String sistema, boolean activa)
                throws IOException {

            this.sistema = sistema;
            this.activa = activa;

            responder("estado");

            return "sistema=" + sistema
                    + "&url=https%3A%2F%2Flocalhost%2Fservicio"
                    + "&activa=" + activa;
        }

        @Override
        public String comprobar(String sistema) throws IOException {
            this.sistema = sistema;
            return responder("comprobar");
        }

        private String responder(String operacion) throws IOException {
            operaciones++;
            ultimaOperacion = operacion;

            if (fallo != null) {
                throw fallo;
            }

            return respuesta;
        }
    }
}