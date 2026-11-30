package com.sescam.radiodiagnostico.cliente.estadosolicitudes;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;

class EstadoSolicitudesGUITest {

    private static class EstadoHttpClientOK
            extends EstadoSolicitudesHttpClient {

        @Override
        public Respuesta consultarEstado(int id) {

            return new Respuesta(
                    200,
                    "Pendiente");
        }

        @Override
        public Respuesta consultarAgenda(int id) {

            return new Respuesta(
                    200,
                    "Agenda médica");
        }
    }

    private static class EstadoHttpClientError
            extends EstadoSolicitudesHttpClient {

        @Override
        public Respuesta consultarEstado(int id)
                throws java.io.IOException {

            throw new java.io.IOException(
                    "fallo");
        }

        @Override
        public Respuesta consultarAgenda(int id)
                throws java.io.IOException {

            throw new java.io.IOException(
                    "fallo");
        }
    }

    private static class EstadoGUIFake
            extends EstadoSolicitudesGUI {

        private String ultimoError;

        EstadoGUIFake() {

            this(
                    new EstadoSolicitudesHttpClient(
                            "http://localhost"));
        }

        EstadoGUIFake(
                EstadoSolicitudesHttpClient cliente) {

            super(cliente);
        }

        @Override
        protected void mostrarError(
                String mensaje) {

            ultimoError = mensaje;
        }
    }

    private Object campo(
            EstadoSolicitudesGUI gui,
            String nombre)
            throws Exception {

        Field field =
                EstadoSolicitudesGUI.class
                        .getDeclaredField(
                                nombre);

        field.setAccessible(true);

        return field.get(gui);
    }

    @Test
    void constructor() {

        EstadoGUIFake gui =
                new EstadoGUIFake();

        assertEquals(
                "SESCAM - Estado de solicitudes y agendas (CDU14)",
                gui.getTitle());

        gui.dispose();
    }

    @Test
    void areaResultadoNoEditable()
            throws Exception {

        EstadoGUIFake gui =
                new EstadoGUIFake();

        JTextArea area =
                (JTextArea) campo(
                        gui,
                        "areaResultado");

        assertFalse(
                area.isEditable());

        gui.dispose();
    }

    @Test
    void componentesCreados()
            throws Exception {

        EstadoGUIFake gui =
                new EstadoGUIFake();

        assertNotNull(
                campo(gui,
                        "txtUsuario"));

        assertNotNull(
                campo(gui,
                        "txtClave"));

        assertNotNull(
                campo(gui,
                        "txtIdSolicitud"));

        assertNotNull(
                campo(gui,
                        "txtIdMedico"));

        gui.dispose();
    }

    @Test
    void mostrarCorrecto()
            throws Exception {

        EstadoGUIFake gui =
                new EstadoGUIFake();

        Method metodo =
                EstadoSolicitudesGUI.class
                        .getDeclaredMethod(
                                "mostrar",
                                EstadoSolicitudesHttpClient.Respuesta.class);

        metodo.setAccessible(true);

        metodo.invoke(
                gui,
                new EstadoSolicitudesHttpClient.Respuesta(
                        200,
                        "OK"));

        JTextArea area =
                (JTextArea) campo(
                        gui,
                        "areaResultado");

        assertEquals(
                "OK",
                area.getText());

        gui.dispose();
    }

    @Test
    void mostrarError()
            throws Exception {

        EstadoGUIFake gui =
                new EstadoGUIFake();

        Method metodo =
                EstadoSolicitudesGUI.class
                        .getDeclaredMethod(
                                "mostrar",
                                EstadoSolicitudesHttpClient.Respuesta.class);

        metodo.setAccessible(true);

        metodo.invoke(
                gui,
                new EstadoSolicitudesHttpClient.Respuesta(
                        404,
                        "No encontrado"));

        assertEquals(
                "Error 404: No encontrado",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void consultarEstadoUsuarioVacio()
            throws Exception {

        EstadoGUIFake gui =
                new EstadoGUIFake();

        Method metodo =
                EstadoSolicitudesGUI.class
                        .getDeclaredMethod(
                                "consultarEstado");

        metodo.setAccessible(true);

        metodo.invoke(gui);

        assertEquals(
                "Introduce el usuario y la contraseña.",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void consultarEstadoIdInvalido()
            throws Exception {

        EstadoGUIFake gui =
                new EstadoGUIFake();

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("medico");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        ((JTextField) campo(gui, "txtIdSolicitud"))
                .setText("abc");

        Method metodo =
                EstadoSolicitudesGUI.class
                        .getDeclaredMethod(
                                "consultarEstado");

        metodo.setAccessible(true);

        metodo.invoke(gui);

        assertEquals(
                "El ID de solicitud debe ser un entero positivo.",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void consultarEstadoCorrecto()
            throws Exception {

        EstadoGUIFake gui =
                new EstadoGUIFake(
                        new EstadoHttpClientOK());

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("medico");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        ((JTextField) campo(gui, "txtIdSolicitud"))
                .setText("1");

        Method metodo =
                EstadoSolicitudesGUI.class
                        .getDeclaredMethod(
                                "consultarEstado");

        metodo.setAccessible(true);

        metodo.invoke(gui);

        JTextArea area =
                (JTextArea) campo(
                        gui,
                        "areaResultado");

        assertEquals(
                "Pendiente",
                area.getText());

        gui.dispose();
    }

    @Test
    void consultarEstadoErrorServidor()
            throws Exception {

        EstadoGUIFake gui =
                new EstadoGUIFake(
                        new EstadoHttpClientError());

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("medico");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        ((JTextField) campo(gui, "txtIdSolicitud"))
                .setText("1");

        Method metodo =
                EstadoSolicitudesGUI.class
                        .getDeclaredMethod(
                                "consultarEstado");

        metodo.setAccessible(true);

        metodo.invoke(gui);

        assertEquals(
                "Error al conectar con el servidor: fallo",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void consultarAgendaIdInvalido()
            throws Exception {

        EstadoGUIFake gui =
                new EstadoGUIFake();

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("medico");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        ((JTextField) campo(gui, "txtIdMedico"))
                .setText("abc");

        Method metodo =
                EstadoSolicitudesGUI.class
                        .getDeclaredMethod(
                                "consultarAgenda");

        metodo.setAccessible(true);

        metodo.invoke(gui);

        assertEquals(
                "El ID de médico debe ser un entero positivo.",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void consultarAgendaCorrecto()
            throws Exception {

        EstadoGUIFake gui =
                new EstadoGUIFake(
                        new EstadoHttpClientOK());

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("medico");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        ((JTextField) campo(gui, "txtIdMedico"))
                .setText("5");

        Method metodo =
                EstadoSolicitudesGUI.class
                        .getDeclaredMethod(
                                "consultarAgenda");

        metodo.setAccessible(true);

        metodo.invoke(gui);

        JTextArea area =
                (JTextArea) campo(
                        gui,
                        "areaResultado");

        assertEquals(
                "Agenda médica",
                area.getText());

        gui.dispose();
    }

    @Test
    void consultarAgendaErrorServidor()
            throws Exception {

        EstadoGUIFake gui =
                new EstadoGUIFake(
                        new EstadoHttpClientError());

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("medico");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        ((JTextField) campo(gui, "txtIdMedico"))
                .setText("5");

        Method metodo =
                EstadoSolicitudesGUI.class
                        .getDeclaredMethod(
                                "consultarAgenda");

        metodo.setAccessible(true);

        metodo.invoke(gui);

        assertEquals(
                "Error al conectar con el servidor: fallo",
                gui.ultimoError);

        gui.dispose();
    }
}