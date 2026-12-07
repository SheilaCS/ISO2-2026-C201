package com.sescam.radiodiagnostico.cliente.estadisticasglobales;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.*;

import java.awt.Dialog;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;

class EstadisticasGlobalesGUITest {

    private EstadisticasGlobalesGUI ventana;

    private HttpServer servidor;

    private volatile int codigo;

    private volatile String respuesta;

    private Timer temporizadorDialogos;

    @BeforeEach
    void preparar() throws Exception {

        // Swing necesita un entorno gráfico.
        assumeFalse(GraphicsEnvironment.isHeadless());

        codigo = 200;

        respuesta = "INFORME GLOBAL DE ESTADÍSTICAS SESCAM";

        SwingUtilities.invokeAndWait(() -> {

            ventana = new EstadisticasGlobalesGUI();
        });
    }

    @AfterEach
    void finalizar() throws Exception {

        if (servidor != null) {

            servidor.stop(0);
        }

        if (ventana != null) {

            SwingUtilities.invokeAndWait(() -> {

                if (temporizadorDialogos != null) {

                    temporizadorDialogos.stop();
                    temporizadorDialogos = null;
                }

                for (Window w : Window.getWindows()) {

                    if (w.getOwner() == ventana) {

                        w.dispose();
                    }
                }

                ventana.dispose();
            });
        }
    }
    private void arrancarServidor() throws Exception {

        servidor = HttpServer.create(
                new InetSocketAddress(
                        "127.0.0.1", 8099), 0);

        servidor.createContext(
                "/estadisticas-globales/reporte",
                peticion -> {

                    byte[] contenido = respuesta.getBytes(
                            StandardCharsets.UTF_8);

                    peticion.sendResponseHeaders(
                            codigo, contenido.length);

                    try (var salida =
                            peticion.getResponseBody()) {

                        salida.write(contenido);
                    }

                    peticion.close();
                });

        servidor.start();
    }

    private <T> T componente(
            String nombre, Class<T> tipo) throws Exception {

        Field campo =
                EstadisticasGlobalesGUI.class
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

    private void pulsarGenerarConDialogo()
        throws Exception {

        JButton boton = componente(
                "botonGenerar", JButton.class);

        SwingUtilities.invokeAndWait(() -> {

            temporizadorDialogos = new Timer(100, e -> {

                for (Window w : Window.getWindows()) {

                    if (w instanceof Dialog
                            && w.getOwner() == ventana
                            && w.isShowing()) {

                        w.dispose();
                    }
                }
            });

            temporizadorDialogos.start();
        });

        java.util.concurrent.CompletableFuture<Void> pulsacion =
                new java.util.concurrent.CompletableFuture<>();

        SwingUtilities.invokeLater(() -> {
            try {
                boton.doClick();
                pulsacion.complete(null);
            } catch (Throwable e) {
                pulsacion.completeExceptionally(e);
            }
        });

        pulsacion.get(20,
                java.util.concurrent.TimeUnit.SECONDS);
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
    void crearVentana() throws Exception {

        assertNotNull(ventana);

        SwingUtilities.invokeAndWait(() -> {

            assertEquals(
                    "SESCAM - Estadísticas globales",
                    ventana.getTitle());
        });
    }

    @Test
    void comprobarFechasIniciales() throws Exception {

        JTextField desde = componente(
                "campoDesde", JTextField.class);

        JTextField hasta = componente(
                "campoHasta", JTextField.class);

        SwingUtilities.invokeAndWait(() -> {

            assertEquals(
                    LocalDate.now()
                            .withDayOfYear(1).toString(),
                    desde.getText());

            assertEquals(
                    LocalDate.now().toString(),
                    hasta.getText());
        });
    }

    @Test
    void comprobarAreaInforme() throws Exception {

        JTextArea area = componente(
                "areaInforme", JTextArea.class);

        SwingUtilities.invokeAndWait(() -> {

            assertFalse(area.isEditable());

            assertEquals("", area.getText());
        });
    }

    @Test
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
    void usuarioVacio() throws Exception {

        rellenarFormulario(
                "", "demo",
                "2026-01-01",
                "2026-12-31");

        pulsarGenerarConDialogo();

        JTextArea informe = componente(
                "areaInforme", JTextArea.class);

        assertEquals("", leerTexto(informe));
    }

    @Test
    void contrasenaVacia() throws Exception {

        rellenarFormulario(
                "admin.demo", "",
                "2026-01-01",
                "2026-12-31");

        pulsarGenerarConDialogo();

        JTextArea informe = componente(
                "areaInforme", JTextArea.class);

        assertEquals("", leerTexto(informe));
    }

    @Test
    void fechasIncorrectas() throws Exception {

        rellenarFormulario(
                "admin.demo", "demo",
                "2026-12-31",
                "2026-01-01");

        pulsarGenerarConDialogo();

        JTextArea informe = componente(
                "areaInforme", JTextArea.class);

        assertEquals("", leerTexto(informe));
    }

    @Test
    void generarInformeCorrectamente() throws Exception {

        arrancarServidor();

        rellenarCorrectamente();

        pulsarGenerar();

        esperarResultado();

        JTextArea informe = componente(
                "areaInforme", JTextArea.class);

        assertEquals(
                respuesta, leerTexto(informe));

        assertEquals(
                "Informe generado correctamente.",
                leerEstado());
    }

    @Test
    void generarInformeSinPermisos() throws Exception {

        arrancarServidor();

        codigo = 403;

        respuesta =
                "Solo los administradores pueden generar informes globales";

        rellenarCorrectamente();

        pulsarGenerarConDialogo();

        esperarResultado();

        assertEquals(
                "No se ha podido generar el informe.",
                leerEstado());
    }

    @Test
    void errorConexion() throws Exception {

        // Arrancar y detener el servidor para simular
        // que el servicio no está disponible.

        arrancarServidor();

        servidor.stop(0);

        servidor = null;

        rellenarCorrectamente();

        pulsarGenerarConDialogo();

        esperarResultado();

        assertEquals(
                "Error de conexión.",
                leerEstado());
    }
}