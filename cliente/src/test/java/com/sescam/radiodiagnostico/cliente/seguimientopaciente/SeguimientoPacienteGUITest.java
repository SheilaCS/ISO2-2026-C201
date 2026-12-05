package com.sescam.radiodiagnostico.cliente.seguimientopaciente;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;

class SeguimientoPacienteGUITest {

    private static class ClienteOK
            extends SeguimientoPacienteHttpClient {

        @Override
        public Respuesta misSeguimientos() {

            return new Respuesta(
                    200,
                    "MIS SEGUIMIENTOS");
        }

        @Override
        public Respuesta seguimiento(
                int idSeguimiento) {

            return new Respuesta(
                    200,
                    "SEGUIMIENTO " + idSeguimiento);
        }
    }

    private static class ClienteError
            extends SeguimientoPacienteHttpClient {

        @Override
        public Respuesta misSeguimientos()
                throws java.io.IOException {

            throw new java.io.IOException(
                    "fallo");
        }

        @Override
        public Respuesta seguimiento(
                int idSeguimiento)
                throws java.io.IOException {

            throw new java.io.IOException(
                    "fallo");
        }
    }

    private static class GUIFake
            extends SeguimientoPacienteGUI {

        private String ultimoError;

        GUIFake() {

            super(
                    new SeguimientoPacienteHttpClient(
                            "http://localhost"));
        }

        GUIFake(
                SeguimientoPacienteHttpClient cliente) {

            super(cliente);
        }

        @Override
        protected void mostrarError(
                String mensaje) {

            ultimoError = mensaje;
        }
    }

    private Object campo(
            SeguimientoPacienteGUI gui,
            String nombre)
            throws Exception {

        Field field =
                SeguimientoPacienteGUI.class
                        .getDeclaredField(
                                nombre);

        field.setAccessible(true);

        return field.get(gui);
    }

    @Test
    void constructor() {

        GUIFake gui =
                new GUIFake();

        assertEquals(
                "SESCAM - Mis seguimientos y revisiones (CDU17)",
                gui.getTitle());

        gui.dispose();
    }

    @Test
    void areaResultadoNoEditable()
            throws Exception {

        GUIFake gui =
                new GUIFake();

        JTextArea area =
                (JTextArea)
                        campo(
                                gui,
                                "areaResultado");

        assertFalse(
                area.isEditable());

        gui.dispose();
    }

    @Test
    void componentesCreados()
            throws Exception {

        GUIFake gui =
                new GUIFake();

        assertNotNull(
                campo(
                        gui,
                        "txtUsuario"));

        assertNotNull(
                campo(
                        gui,
                        "txtClave"));

        assertNotNull(
                campo(
                        gui,
                        "txtIdSeguimiento"));

        gui.dispose();
    }

    @Test
    void mostrarRespuestaCorrecta()
            throws Exception {

        GUIFake gui =
                new GUIFake();

        Method metodo =
                SeguimientoPacienteGUI.class
                        .getDeclaredMethod(
                                "mostrar",
                                SeguimientoPacienteHttpClient.Respuesta.class);

        metodo.setAccessible(true);

        metodo.invoke(
                gui,
                new SeguimientoPacienteHttpClient.Respuesta(
                        200,
                        "OK"));

        JTextArea area =
                (JTextArea)
                        campo(
                                gui,
                                "areaResultado");

        assertEquals(
                "OK",
                area.getText());

        gui.dispose();
    }

    @Test
    void mostrarRespuestaError()
            throws Exception {

        GUIFake gui =
                new GUIFake();

        Method metodo =
                SeguimientoPacienteGUI.class
                        .getDeclaredMethod(
                                "mostrar",
                                SeguimientoPacienteHttpClient.Respuesta.class);

        metodo.setAccessible(true);

        metodo.invoke(
                gui,
                new SeguimientoPacienteHttpClient.Respuesta(
                        404,
                        "No encontrado"));

        assertEquals(
                "Error 404: No encontrado",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void usuarioVacio()
            throws Exception {

        GUIFake gui =
                new GUIFake();

        Method metodo =
                SeguimientoPacienteGUI.class
                        .getDeclaredMethod(
                                "verMisSeguimientos");

        metodo.setAccessible(true);

        metodo.invoke(
                gui);

        assertEquals(
                "Introduce el usuario y la contraseña.",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void claveVacia()
            throws Exception {

        GUIFake gui =
                new GUIFake();

        ((JTextField)
                campo(
                        gui,
                        "txtUsuario"))
                .setText(
                        "paciente");

        ((JPasswordField)
                campo(
                        gui,
                        "txtClave"))
                .setText(
                        "");

        Method metodo =
                SeguimientoPacienteGUI.class
                        .getDeclaredMethod(
                                "verMisSeguimientos");

        metodo.setAccessible(true);

        metodo.invoke(
                gui);

        assertEquals(
                "Introduce el usuario y la contraseña.",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void verMisSeguimientosCorrecto()
            throws Exception {

        GUIFake gui =
                new GUIFake(
                        new ClienteOK());

        ((JTextField)
                campo(
                        gui,
                        "txtUsuario"))
                .setText(
                        "paciente");

        ((JPasswordField)
                campo(
                        gui,
                        "txtClave"))
                .setText(
                        "demo");

        Method metodo =
                SeguimientoPacienteGUI.class
                        .getDeclaredMethod(
                                "verMisSeguimientos");

        metodo.setAccessible(true);

        metodo.invoke(
                gui);

        JTextArea area =
                (JTextArea)
                        campo(
                                gui,
                                "areaResultado");

        assertEquals(
                "MIS SEGUIMIENTOS",
                area.getText());

        gui.dispose();
    }

    @Test
    void verMisSeguimientosErrorServidor()
            throws Exception {

        GUIFake gui =
                new GUIFake(
                        new ClienteError());

        ((JTextField)
                campo(
                        gui,
                        "txtUsuario"))
                .setText(
                        "paciente");

        ((JPasswordField)
                campo(
                        gui,
                        "txtClave"))
                .setText(
                        "demo");

        Method metodo =
                SeguimientoPacienteGUI.class
                        .getDeclaredMethod(
                                "verMisSeguimientos");

        metodo.setAccessible(true);

        metodo.invoke(
                gui);

        assertEquals(
                "Error al conectar con el servidor: fallo",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void seguimientoIdInvalido()
            throws Exception {

        GUIFake gui =
                new GUIFake();

        ((JTextField)
                campo(
                        gui,
                        "txtUsuario"))
                .setText(
                        "paciente");

        ((JPasswordField)
                campo(
                        gui,
                        "txtClave"))
                .setText(
                        "demo");

        ((JTextField)
                campo(
                        gui,
                        "txtIdSeguimiento"))
                .setText(
                        "abc");

        Method metodo =
                SeguimientoPacienteGUI.class
                        .getDeclaredMethod(
                                "verSeguimiento");

        metodo.setAccessible(true);

        metodo.invoke(
                gui);

        assertEquals(
                "El ID de seguimiento debe ser un entero positivo.",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void seguimientoIdCero()
            throws Exception {

        GUIFake gui =
                new GUIFake();

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("paciente");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        ((JTextField) campo(gui, "txtIdSeguimiento"))
                .setText("0");

        Method metodo =
                SeguimientoPacienteGUI.class
                        .getDeclaredMethod(
                                "verSeguimiento");

        metodo.setAccessible(true);

        metodo.invoke(gui);

        assertEquals(
                "El ID de seguimiento debe ser un entero positivo.",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void seguimientoIdNegativo()
            throws Exception {

        GUIFake gui =
                new GUIFake();

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("paciente");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        ((JTextField) campo(gui, "txtIdSeguimiento"))
                .setText("-1");

        Method metodo =
                SeguimientoPacienteGUI.class
                        .getDeclaredMethod(
                                "verSeguimiento");

        metodo.setAccessible(true);

        metodo.invoke(gui);

        assertEquals(
                "El ID de seguimiento debe ser un entero positivo.",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void seguimientoCorrecto()
            throws Exception {

        GUIFake gui =
                new GUIFake(
                        new ClienteOK());

        ((JTextField)
                campo(
                        gui,
                        "txtUsuario"))
                .setText(
                        "paciente");

        ((JPasswordField)
                campo(
                        gui,
                        "txtClave"))
                .setText(
                        "demo");

        ((JTextField)
                campo(
                        gui,
                        "txtIdSeguimiento"))
                .setText(
                        "1");

        Method metodo =
                SeguimientoPacienteGUI.class
                        .getDeclaredMethod(
                                "verSeguimiento");

        metodo.setAccessible(true);

        metodo.invoke(
                gui);

        JTextArea area =
                (JTextArea)
                        campo(
                                gui,
                                "areaResultado");

        assertEquals(
                "SEGUIMIENTO 1",
                area.getText());

        gui.dispose();
    }

    @Test
    void seguimientoErrorServidor()
            throws Exception {

        GUIFake gui =
                new GUIFake(
                        new ClienteError());

        ((JTextField)
                campo(
                        gui,
                        "txtUsuario"))
                .setText(
                        "paciente");

        ((JPasswordField)
                campo(
                        gui,
                        "txtClave"))
                .setText(
                        "demo");

        ((JTextField)
                campo(
                        gui,
                        "txtIdSeguimiento"))
                .setText(
                        "1");

        Method metodo =
                SeguimientoPacienteGUI.class
                        .getDeclaredMethod(
                                "verSeguimiento");

        metodo.setAccessible(true);

        metodo.invoke(
                gui);

        assertEquals(
                "Error al conectar con el servidor: fallo",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
void main()
        throws Exception {

    SeguimientoPacienteGUI.main(
            new String[0]);

    Thread.sleep(200);
}

@Test
void constructorPorDefecto() {

    SeguimientoPacienteGUI gui =
            new SeguimientoPacienteGUI();

    assertNotNull(gui);

    gui.dispose();
}

@Test
void seguimientoIdVacio()
        throws Exception {

    GUIFake gui =
            new GUIFake();

    ((JTextField) campo(gui, "txtUsuario"))
            .setText("paciente");

    ((JPasswordField) campo(gui, "txtClave"))
            .setText("demo");

    ((JTextField) campo(gui, "txtIdSeguimiento"))
            .setText("");

    Method metodo =
            SeguimientoPacienteGUI.class
                    .getDeclaredMethod(
                            "verSeguimiento");

    metodo.setAccessible(true);

    metodo.invoke(gui);

    assertEquals(
            "El ID de seguimiento debe ser un entero positivo.",
            gui.ultimoError);

    gui.dispose();
}
}