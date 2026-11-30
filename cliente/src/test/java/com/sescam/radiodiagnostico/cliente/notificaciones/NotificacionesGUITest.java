package com.sescam.radiodiagnostico.cliente.notificaciones;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CDU13 · Pantalla de notificaciones")
class NotificacionesGUITest {

    private NotificacionesGUI pantalla;
    private ClienteSimulado cliente;

    private static class ClienteSimulado extends NotificacionesHttpClient {

        volatile List<Map<String, String>> avisos = List.of();
        volatile IOException error;
        volatile int consultas;
        volatile UUID marcado;
        volatile boolean llamadaEnEdt;
        volatile char[] claveRecibida;

        @Override
        public List<Map<String, String>> consultar(
                String usuario, char[] clave) throws IOException {

            llamadaEnEdt |= SwingUtilities.isEventDispatchThread();
            claveRecibida = clave;
            consultas++;

            if (error != null) {
                throw error;
            }

            return avisos;
        }

        @Override
        public void marcarLeida(
                UUID id, String usuario, char[] clave) throws IOException {

            llamadaEnEdt |= SwingUtilities.isEventDispatchThread();

            if (error != null) {
                throw error;
            }

            marcado = id;

            List<Map<String, String>> actualizados = new ArrayList<>();

            for (Map<String, String> aviso : avisos) {
                var copia = new java.util.HashMap<>(aviso);

                if (id.toString().equals(copia.get("id"))) {
                    copia.put("leida", "true");
                }

                actualizados.add(copia);
            }

            avisos = actualizados;
        }
    }

    @BeforeEach
    void preparar() throws Exception {
        assumeFalse(
                GraphicsEnvironment.isHeadless(),
                "La prueba necesita un entorno gráfico.");

        cliente = new ClienteSimulado();
        pantalla = enEdt(() -> new NotificacionesGUI(cliente));
    }

    @AfterEach
    void cerrar() throws Exception {
        if (pantalla != null) {
            enEdt(() -> {
                pantalla.dispose();
                return null;
            });
        }
    }

    @Test
    @DisplayName("La pantalla inicia sin filas y la tabla no permite editar")
    void estadoInicial() throws Exception {
        enEdt(() -> {
            JTable tabla = campo("tabla");

            assertAll(
                    () -> assertEquals(
                            "SESCAM - Notificaciones y recordatorios",
                            pantalla.getTitle()),
                    () -> assertEquals(0, tabla.getRowCount()),
                    () -> assertFalse(
                            tabla.getModel().isCellEditable(0, 0)),
                    () -> assertTrue(
                            ((JButton) campo("actualizar")).isEnabled()));
            return null;
        });
    }

    @Test
    @DisplayName("No envía peticiones sin credenciales ni marca sin selección")
    void rechazaFormularioIncompleto() throws Exception {
        enEdt(() -> {
            ((JButton) campo("actualizar")).doClick();

            assertEquals(
                    "Introduce usuario y contraseña.", textoMensaje());

            ((JTextField) campo("campoUsuario"))
                    .setText("paciente.demo");

            ((JButton) campo("actualizar")).doClick();

            assertEquals(
                    "Introduce usuario y contraseña.", textoMensaje());

            ((JButton) campo("marcarLeida")).doClick();

            assertAll(
                    () -> assertEquals(
                            "Selecciona una notificación.", textoMensaje()),
                    () -> assertEquals(0, cliente.consultas),
                    () -> assertNull(cliente.marcado));
            return null;
        });
    }

    @Test
    @DisplayName("Carga avisos, conserva caracteres especiales y permite marcarlos")
    void consultaYMarcaLeida() throws Exception {
        UUID id = UUID.randomUUID();
        cliente.avisos = List.of(aviso(id.toString(), "false"));

        identificarYActualizar();
        esperarFin();

        enEdt(() -> {
            JTable tabla = campo("tabla");

            assertAll(
                    () -> assertEquals(1, tabla.getRowCount()),
                    () -> assertEquals("Ana & Luis", tabla.getValueAt(0, 3)),
                    () -> assertEquals("No", tabla.getValueAt(0, 5)));

            tabla.setRowSelectionInterval(0, 0);
            ((JButton) campo("marcarLeida")).doClick();
            return null;
        });

        esperarFin();

        enEdt(() -> {
            JTable tabla = campo("tabla");

            assertAll(
                    () -> assertEquals(id, cliente.marcado),
                    () -> assertEquals("Sí", tabla.getValueAt(0, 5)),
                    () -> assertFalse(cliente.llamadaEnEdt),
                    () -> assertArrayEquals(
                            new char[4], cliente.claveRecibida));
            return null;
        });
    }

    @Test
    @DisplayName("Una bandeja vacía se muestra sin inventar notificaciones")
    void bandejaVacia() throws Exception {
        identificarYActualizar();
        esperarFin();

        enEdt(() -> {
            assertAll(
                    () -> assertEquals(
                            0, ((JTable) campo("tabla")).getRowCount()),
                    () -> assertEquals(
                            "No tienes notificaciones disponibles.",
                            textoMensaje()),
                    () -> assertTrue(
                            ((JButton) campo("marcarLeida")).isEnabled()));
            return null;
        });
    }

    @Test
    @DisplayName("Cambiar de usuario retira de la tabla los avisos anteriores")
    void limpiaAlCambiarUsuario() throws Exception {
        cliente.avisos = List.of(
                aviso(UUID.randomUUID().toString(), "false"));

        identificarYActualizar();
        esperarFin();

        enEdt(() -> {
            JTextField usuario = campo("campoUsuario");

            usuario.setText("");
            usuario.setText("medico.demo");

            assertAll(
                    () -> assertEquals(
                            0, ((JTable) campo("tabla")).getRowCount()),
                    () -> assertEquals(
                            "Pulsa Actualizar para consultar tus avisos.",
                            textoMensaje()));
            return null;
        });
    }

    @Test
    @DisplayName("Un UUID incorrecto no produce una petición de marcado")
    void rechazaIdentificadorIncorrecto() throws Exception {
        cliente.avisos = List.of(aviso("identificador-incorrecto", "false"));

        identificarYActualizar();
        esperarFin();

        enEdt(() -> {
            JTable tabla = campo("tabla");
            tabla.setRowSelectionInterval(0, 0);
            ((JButton) campo("marcarLeida")).doClick();

            assertAll(
                    () -> assertEquals(
                            "El identificador de la notificación no es válido.",
                            textoMensaje()),
                    () -> assertNull(cliente.marcado));
            return null;
        });
    }

    @Test
    @DisplayName("Muestra los errores y vuelve a habilitar los controles")
    void informaErrorDeServidor() throws Exception {
        cliente.error = new IOException("Error 403: acceso denegado.");

        identificarYActualizar();
        esperarFin();

        enEdt(() -> {
            assertAll(
                    () -> assertEquals(
                            "Error 403: acceso denegado.", textoMensaje()),
                    () -> assertEquals(
                            0, ((JTable) campo("tabla")).getRowCount()),
                    () -> assertTrue(
                            ((JTextField) campo("campoUsuario")).isEnabled()),
                    () -> assertTrue(
                            ((JPasswordField) campo("campoClave")).isEnabled()));
            return null;
        });
    }

    private void identificarYActualizar() throws Exception {
        enEdt(() -> {
            ((JTextField) campo("campoUsuario"))
                    .setText("paciente.demo");
            ((JPasswordField) campo("campoClave")).setText("demo");
            ((JButton) campo("actualizar")).doClick();
            return null;
        });
    }

    private void esperarFin() throws Exception {
        long limite = System.nanoTime()
                + java.util.concurrent.TimeUnit.SECONDS.toNanos(10);

        while (System.nanoTime() < limite) {
            boolean terminado = enEdt(() ->
                    ((JButton) campo("actualizar")).isEnabled());

            if (terminado) {
                return;
            }

            Thread.sleep(25);
        }

        fail("La operación de la pantalla no terminó a tiempo.");
    }

    private String textoMensaje() throws Exception {
        return ((JLabel) campo("mensaje")).getText();
    }

    @SuppressWarnings("unchecked")
    private <T> T campo(String nombre) throws Exception {
        Field atributo = NotificacionesGUI.class.getDeclaredField(nombre);
        atributo.setAccessible(true);
        return (T) atributo.get(pantalla);
    }

    private static Map<String, String> aviso(String id, String leida) {
        return Map.of(
                "id", id,
                "tipo", "CITA",
                "asunto", "Cita disponible",
                "mensaje", "Ana & Luis",
                "fecha", "2026-11-30T12:00",
                "leida", leida);
    }

    private static <T> T enEdt(Callable<T> tarea) throws Exception {
        AtomicReference<T> resultado = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            try {
                resultado.set(tarea.call());
            } catch (Throwable e) {
                error.set(e);
            }
        });

        if (error.get() instanceof Error e) {
            throw e;
        }

        if (error.get() instanceof Exception e) {
            throw e;
        }

        return resultado.get();
    }
}