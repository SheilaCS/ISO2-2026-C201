package com.sescam.radiodiagnostico.cliente.estadisticasglobales;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import javax.swing.*;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;

@DisplayName("CDU21 · Cliente · Estadísticas globales GUI")
class EstadisticasGlobalesGUITest {

    private EstadisticasGlobalesGUI ventana;
    private HttpServer servidor;

    private volatile int codigo;
    private volatile String respuesta;

    private String ultimoError;
    private CountDownLatch liberarRespuesta;

    @BeforeEach
    void preparar() throws Exception {

        assumeFalse(GraphicsEnvironment.isHeadless());

        codigo = 200;
        respuesta = "INFORME GLOBAL DE ESTADÍSTICAS SESCAM";

        SwingUtilities.invokeAndWait(() -> {
            ventana = new EstadisticasGlobalesGUI(
                    new EstadisticasGlobalesHttpClient(),
                    mensaje -> ultimoError = mensaje);
        });
    }

    @AfterEach
    void finalizar() throws Exception {

        if (liberarRespuesta != null) {
            liberarRespuesta.countDown();
        }

        if (servidor != null) {
            servidor.stop(0);
        }

        if (ventana != null) {
            SwingUtilities.invokeAndWait(ventana::dispose);
        }
    }

    private void arrancarServidor() throws Exception {

        // Puerto dinámico para evitar conflictos.
        servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        servidor.createContext(
                "/estadisticas-globales/reporte",
                peticion -> {

                    if (liberarRespuesta != null) {
                        try {
                            if (!liberarRespuesta.await(
                                    5, TimeUnit.SECONDS)) {

                                peticion.close();
                                return;
                            }

                        } catch (InterruptedException e) {

                            Thread.currentThread().interrupt();
                            peticion.close();
                            return;
                        }
                    }

                    byte[] contenido = respuesta.getBytes(
                            StandardCharsets.UTF_8);

                    peticion.sendResponseHeaders(
                            codigo, contenido.length);

                    try (var salida = peticion.getResponseBody()) {
                        salida.write(contenido);
                    }

                    peticion.close();
                });

        servidor.start();

        String url = "http://127.0.0.1:"
                + servidor.getAddress().getPort()
                + "/estadisticas-globales";

        SwingUtilities.invokeAndWait(() -> {

            ventana.dispose();

            ventana = new EstadisticasGlobalesGUI(
                    new EstadisticasGlobalesHttpClient(url),
                    mensaje -> ultimoError = mensaje);
        });
    }

    private <T> T componente(
            String nombre, Class<T> tipo) throws Exception {

        Field campo = EstadisticasGlobalesGUI.class
                .getDeclaredField(nombre);

        campo.setAccessible(true);

        return tipo.cast(campo.get(ventana));
    }

    private void rellenarFormulario(
            String usuario,
            String clave,
            String desde,
            String hasta) throws Exception {

        JTextField campoUsuario = componente(
                "campoUsuario", JTextField.class);

        JPasswordField campoContrasena = componente(
                "campoContrasena", JPasswordField.class);

        JTextField campoDesde = componente(
                "campoDesde", JTextField.class);

        JTextField campoHasta = componente(
                "campoHasta", JTextField.class);

        SwingUtilities.invokeAndWait(() -> {

            campoUsuario.setText(usuario);
            campoContrasena.setText(clave);
            campoDesde.setText(desde);
            campoHasta.setText(hasta);
        });
    }

    private void rellenarCorrectamente() throws Exception {

        rellenarFormulario(
                "admin.demo",
                "demo",
                "2026-01-01",
                "2026-12-31");
    }

    private void pulsarGenerar() throws Exception {

        JButton boton = componente(
                "botonGenerar", JButton.class);

        SwingUtilities.invokeAndWait(boton::doClick);
    }

    private void esperarResultado() throws Exception {

        JButton boton = componente(
                "botonGenerar", JButton.class);

        for (int i = 0; i < 100; i++) {

            boolean[] habilitado = new boolean[1];

            SwingUtilities.invokeAndWait(() -> {
                habilitado[0] = boton.isEnabled();
            });

            if (habilitado[0]) {
                return;
            }

            Thread.sleep(100);
        }

        fail("No ha finalizado la consulta");
    }

    private String leerTexto(JTextArea area)
            throws Exception {

        String[] texto = new String[1];

        SwingUtilities.invokeAndWait(() -> {
            texto[0] = area.getText();
        });

        return texto[0];
    }

    private String leerEstado() throws Exception {

        JLabel etiqueta = componente(
                "etiquetaEstado", JLabel.class);

        String[] texto = new String[1];

        SwingUtilities.invokeAndWait(() -> {
            texto[0] = etiqueta.getText();
        });

        return texto[0];
    }

    @Test
    @DisplayName("Crear ventana")
    void crearVentana() throws Exception {

        assertNotNull(ventana);

        SwingUtilities.invokeAndWait(() -> {

            assertEquals(
                    "SESCAM - Estadísticas globales",
                    ventana.getTitle());
        });
    }

    @Test
    @DisplayName("Comprobar fechas iniciales")
    void comprobarFechasIniciales() throws Exception {

        JTextField desde = componente(
                "campoDesde", JTextField.class);

        JTextField hasta = componente(
                "campoHasta", JTextField.class);

        SwingUtilities.invokeAndWait(() -> {

            assertEquals(
                    LocalDate.now().withDayOfYear(1).toString(),
                    desde.getText());

            assertEquals(
                    LocalDate.now().toString(),
                    hasta.getText());
        });
    }

    @Test
    @DisplayName("Comprobar área del informe")
    void comprobarAreaInforme() throws Exception {

        JTextArea area = componente(
                "areaInforme", JTextArea.class);

        SwingUtilities.invokeAndWait(() -> {

            assertFalse(area.isEditable());
            assertEquals("", area.getText());
        });
    }

    @Test
    @DisplayName("Limpiar formulario")
    void limpiarFormulario() throws Exception {

        rellenarCorrectamente();

        JButton limpiar = componente(
                "botonLimpiar", JButton.class);

        JTextField usuario = componente(
                "campoUsuario", JTextField.class);

        JPasswordField clave = componente(
                "campoContrasena", JPasswordField.class);

        JTextField desde = componente(
                "campoDesde", JTextField.class);

        JTextField hasta = componente(
                "campoHasta", JTextField.class);

        JTextArea informe = componente(
                "areaInforme", JTextArea.class);

        SwingUtilities.invokeAndWait(() -> {

            informe.setText("Informe de prueba");

            limpiar.doClick();

            assertEquals("", usuario.getText());
            assertEquals(0, clave.getPassword().length);
            assertEquals("", desde.getText());
            assertEquals("", hasta.getText());
            assertEquals("", informe.getText());
        });

        assertEquals(
                "Introduzca los datos para generar un informe.",
                leerEstado());
    }

    @Test
    @DisplayName("Usuario vacío")
    void usuarioVacio() throws Exception {

        rellenarFormulario(
                "", "demo",
                "2026-01-01",
                "2026-12-31");

        pulsarGenerar();

        JTextArea informe = componente(
                "areaInforme", JTextArea.class);

        assertEquals("", leerTexto(informe));

        assertNotNull(ultimoError);
    }

    @Test
    @DisplayName("Contraseña vacía")
    void contrasenaVacia() throws Exception {

        rellenarFormulario(
                "admin.demo", "",
                "2026-01-01",
                "2026-12-31");

        pulsarGenerar();

        JTextArea informe = componente(
                "areaInforme", JTextArea.class);

        assertEquals("", leerTexto(informe));

        assertNotNull(ultimoError);
    }

    @Test
    @DisplayName("Fechas incorrectas")
    void fechasIncorrectas() throws Exception {

        rellenarFormulario(
                "admin.demo", "demo",
                "2026-12-31",
                "2026-01-01");

        pulsarGenerar();

        JTextArea informe = componente(
                "areaInforme", JTextArea.class);

        assertEquals("", leerTexto(informe));

        assertNotNull(ultimoError);
    }

    @Test
    @DisplayName("Generar informe correctamente")
    void generarInformeCorrectamente() throws Exception {

        arrancarServidor();

        rellenarCorrectamente();

        pulsarGenerar();

        esperarResultado();

        JTextArea informe = componente(
                "areaInforme", JTextArea.class);

        assertEquals(respuesta, leerTexto(informe));

        assertEquals(
                "Informe generado correctamente.",
                leerEstado());
    }

    @Test
    @DisplayName("Generar informe sin permisos")
    void generarInformeSinPermisos() throws Exception {

        arrancarServidor();

        codigo = 403;

        respuesta =
                "Solo los administradores pueden generar informes globales";

        rellenarCorrectamente();

        pulsarGenerar();

        esperarResultado();

        assertEquals(
                "No se ha podido generar el informe.",
                leerEstado());

        assertEquals(respuesta, ultimoError);
    }

    @Test
    @DisplayName("Error de conexión")
    void errorConexion() throws Exception {

        arrancarServidor();

        servidor.stop(0);
        servidor = null;

        rellenarCorrectamente();

        pulsarGenerar();

        esperarResultado();

        assertEquals(
                "Error de conexión.",
                leerEstado());

        assertEquals(
                "No se ha podido conectar con el servidor.",
                ultimoError);
    }

    @Test
    @DisplayName("Botones desactivados durante la consulta")
    void botonesDuranteConsulta() throws Exception {

        liberarRespuesta = new CountDownLatch(1);

        arrancarServidor();

        rellenarCorrectamente();

        JButton generar = componente(
                "botonGenerar", JButton.class);

        JButton limpiar = componente(
                "botonLimpiar", JButton.class);

        try {

            SwingUtilities.invokeAndWait(() -> {

                generar.doClick();

                assertFalse(generar.isEnabled());
                assertFalse(limpiar.isEnabled());
            });

        } finally {

            liberarRespuesta.countDown();
        }

        esperarResultado();

        SwingUtilities.invokeAndWait(() -> {

            assertTrue(generar.isEnabled());
            assertTrue(limpiar.isEnabled());
        });

        assertEquals(
                "Informe generado correctamente.",
                leerEstado());
    }

    @Test
    @DisplayName("Contraseña vaciada tras la consulta")
    void contrasenaVaciadaTrasConsulta() throws Exception {

        arrancarServidor();

        rellenarCorrectamente();

        pulsarGenerar();

        esperarResultado();

        JPasswordField clave = componente(
                "campoContrasena", JPasswordField.class);

        SwingUtilities.invokeAndWait(() -> {

            assertEquals(0, clave.getPassword().length);
        });

        assertEquals(
                "Informe generado correctamente.",
                leerEstado());
    }

    @Test
    @DisplayName("Comprobar constructor público")
    void constructorPublico() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            EstadisticasGlobalesGUI original =
                    new EstadisticasGlobalesGUI();

            try {

                assertEquals(
                        "SESCAM - Estadísticas globales",
                        original.getTitle());

            } finally {

                original.dispose();
            }
        });
    }
}