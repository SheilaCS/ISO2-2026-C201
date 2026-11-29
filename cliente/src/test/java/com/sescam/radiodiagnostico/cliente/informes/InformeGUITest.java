package com.sescam.radiodiagnostico.cliente.informes;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import javax.swing.JTextArea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;

class InformeGUITest {

    private static class InformeGUIFake
            extends InformeGUI {

        private String ultimoError;

        InformeGUIFake() {

            super(
                    new InformesHttpClient(
                            "http://localhost"));
        }

        @Override
        protected void mostrarError(
                String mensaje) {

            ultimoError = mensaje;
        }
    }

    private Object campo(
            InformeGUI gui,
            String nombre)
            throws Exception {

        Field field =
                InformeGUI.class
                        .getDeclaredField(nombre);

        field.setAccessible(true);

        return field.get(gui);
    }

    @Test
    void constructor() {

        InformeGUIFake gui =
                new InformeGUIFake();

        assertEquals(
                "SESCAM - Informes e imágenes de pacientes (CDU8)",
                gui.getTitle());

        gui.dispose();
    }

    @Test
    void areaResultadoNoEditable()
            throws Exception {

        InformeGUIFake gui =
                new InformeGUIFake();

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

        InformeGUIFake gui =
                new InformeGUIFake();

        assertNotNull(
                campo(gui,
                        "txtUsuario"));

        assertNotNull(
                campo(gui,
                        "txtClave"));

        assertNotNull(
                campo(gui,
                        "txtIdPaciente"));

        assertNotNull(
                campo(gui,
                        "txtIdPrueba"));

        assertNotNull(
                campo(gui,
                        "txtTipoPrueba"));

        assertNotNull(
                campo(gui,
                        "txtContenido"));

        assertNotNull(
                campo(gui,
                        "txtImagenes"));

        assertNotNull(
                campo(gui,
                        "txtIdInforme"));

        gui.dispose();
    }

    @Test
    void mostrarRespuestaCorrecta()
            throws Exception {

        InformeGUIFake gui =
                new InformeGUIFake();

        Method metodo =
                InformeGUI.class.getDeclaredMethod(
                        "mostrar",
                        InformesHttpClient.Respuesta.class);

        metodo.setAccessible(true);

        metodo.invoke(
                gui,
                new InformesHttpClient.Respuesta(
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

        InformeGUIFake gui =
                new InformeGUIFake();

        Method metodo =
                InformeGUI.class.getDeclaredMethod(
                        "mostrar",
                        InformesHttpClient.Respuesta.class);

        metodo.setAccessible(true);

        metodo.invoke(
                gui,
                new InformesHttpClient.Respuesta(
                        404,
                        "No encontrado"));

        assertEquals(
                "Error 404: No encontrado",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void consultarInformeInvalido()
            throws Exception {

        InformeGUIFake gui =
                new InformeGUIFake();

        Field usuario =
                InformeGUI.class.getDeclaredField(
                        "txtUsuario");

        usuario.setAccessible(true);

        ((javax.swing.JTextField)
                usuario.get(gui))
                .setText(
                        "medico");

        Field clave =
                InformeGUI.class.getDeclaredField(
                        "txtClave");

        clave.setAccessible(true);

        ((javax.swing.JPasswordField)
                clave.get(gui))
                .setText(
                        "demo");

        Field informe =
                InformeGUI.class.getDeclaredField(
                        "txtIdInforme");

        informe.setAccessible(true);

        ((javax.swing.JTextField)
                informe.get(gui))
                .setText(
                        "abc");

        Method metodo =
                InformeGUI.class.getDeclaredMethod(
                        "consultarInforme");

        metodo.setAccessible(true);

        metodo.invoke(gui);

        assertEquals(
                "El ID de informe debe ser un entero positivo.",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void pacienteInvalido()
            throws Exception {

        InformeGUIFake gui =
                new InformeGUIFake();

        Field usuario =
                InformeGUI.class.getDeclaredField(
                        "txtUsuario");

        usuario.setAccessible(true);

        ((javax.swing.JTextField)
                usuario.get(gui))
                .setText(
                        "medico");

        Field clave =
                InformeGUI.class.getDeclaredField(
                        "txtClave");

        clave.setAccessible(true);

        ((javax.swing.JPasswordField)
                clave.get(gui))
                .setText(
                        "demo");

        Field paciente =
                InformeGUI.class.getDeclaredField(
                        "txtIdPaciente");

        paciente.setAccessible(true);

        ((javax.swing.JTextField)
                paciente.get(gui))
                .setText(
                        "abc");

        Method metodo =
                InformeGUI.class.getDeclaredMethod(
                        "consultarInformesPaciente");

        metodo.setAccessible(true);

        metodo.invoke(gui);

        assertEquals(
                "El ID de paciente debe ser un entero positivo.",
                gui.ultimoError);

        gui.dispose();
    }
}