package com.sescam.radiodiagnostico.cliente.informes;

import java.awt.Window;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class InformeGUITest {

    private Object campo(
            InformeGUI gui,
            String nombre)
            throws Exception {

        Field f =
                InformeGUI.class
                        .getDeclaredField(nombre);

        f.setAccessible(true);

        return f.get(gui);
    }

    @Test
    void constructor()
            throws Exception {

        InformeGUI gui =
                new InformeGUI(
                        new InformesHttpClient(
                                "http://localhost"));

        assertEquals(
                "SESCAM - Informes e imágenes de pacientes (CDU8)",
                gui.getTitle());

        gui.dispose();
    }

    @Test
    void areaNoEditable()
            throws Exception {

        InformeGUI gui =
                new InformeGUI(
                        new InformesHttpClient(
                                "http://localhost"));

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
    void componentesExisten()
            throws Exception {

        InformeGUI gui =
                new InformeGUI(
                        new InformesHttpClient(
                                "http://localhost"));

        assertNotNull(campo(gui, "txtUsuario"));
        assertNotNull(campo(gui, "txtClave"));
        assertNotNull(campo(gui, "txtIdPaciente"));
        assertNotNull(campo(gui, "txtIdPrueba"));
        assertNotNull(campo(gui, "txtTipoPrueba"));
        assertNotNull(campo(gui, "txtContenido"));
        assertNotNull(campo(gui, "txtImagenes"));
        assertNotNull(campo(gui, "txtIdInforme"));

        gui.dispose();
    }

    @Test
    void metodoMain()
            throws Exception {

        InformeGUI.main(
                new String[0]);

        boolean encontrada = false;

        for (Window w :
                Window.getWindows()) {

            if (w instanceof InformeGUI) {

                encontrada = true;
                w.dispose();
            }
        }

        assertTrue(
                encontrada);
    }

    @Test
    void credencialesVacias()
            throws Exception {

        InformeGUI gui =
                new InformeGUI(
                        new InformesHttpClient(
                                "http://localhost"));

        Method metodo =
                InformeGUI.class.getDeclaredMethod(
                        "crearInforme");

        metodo.setAccessible(true);

        assertDoesNotThrow(
                () -> metodo.invoke(gui));

        gui.dispose();
    }

    @Test
    void idPacienteInvalido()
            throws Exception {

        InformeGUI gui =
                new InformeGUI(
                        new InformesHttpClient(
                                "http://localhost"));

        ((JTextField) campo(
                gui,
                "txtUsuario"))
                .setText("medico");

        ((JPasswordField) campo(
                gui,
                "txtClave"))
                .setText("demo");

        ((JTextField) campo(
                gui,
                "txtIdPaciente"))
                .setText("abc");

        Method metodo =
                InformeGUI.class.getDeclaredMethod(
                        "crearInforme");

        metodo.setAccessible(true);

        assertDoesNotThrow(
                () -> metodo.invoke(gui));

        gui.dispose();
    }

    @Test
    void idPruebaInvalido()
            throws Exception {

        InformeGUI gui =
                new InformeGUI(
                        new InformesHttpClient(
                                "http://localhost"));

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("medico");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        ((JTextField) campo(gui, "txtIdPaciente"))
                .setText("1");

        ((JTextField) campo(gui, "txtIdPrueba"))
                .setText("abc");

        Method metodo =
                InformeGUI.class.getDeclaredMethod(
                        "crearInforme");

        metodo.setAccessible(true);

        assertDoesNotThrow(
                () -> metodo.invoke(gui));

        gui.dispose();
    }

    @Test
    void contenidoVacio()
            throws Exception {

        InformeGUI gui =
                new InformeGUI(
                        new InformesHttpClient(
                                "http://localhost"));

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("medico");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        ((JTextField) campo(gui, "txtIdPaciente"))
                .setText("1");

        ((JTextField) campo(gui, "txtIdPrueba"))
                .setText("1");

        ((JTextField) campo(gui, "txtTipoPrueba"))
                .setText("RX");

        ((JTextField) campo(gui, "txtContenido"))
                .setText("");

        Method metodo =
                InformeGUI.class.getDeclaredMethod(
                        "crearInforme");

        metodo.setAccessible(true);

        assertDoesNotThrow(
                () -> metodo.invoke(gui));

        gui.dispose();
    }

    @Test
    void imagenesInvalidas()
            throws Exception {

        InformeGUI gui =
                new InformeGUI(
                        new InformesHttpClient(
                                "http://localhost"));

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("medico");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        ((JTextField) campo(gui, "txtIdPaciente"))
                .setText("1");

        ((JTextField) campo(gui, "txtIdPrueba"))
                .setText("1");

        ((JTextField) campo(gui, "txtTipoPrueba"))
                .setText("RX");

        ((JTextField) campo(gui, "txtContenido"))
                .setText("Normal");

        ((JTextField) campo(gui, "txtImagenes"))
                .setText("img1,,img2");

        Method metodo =
                InformeGUI.class.getDeclaredMethod(
                        "crearInforme");

        metodo.setAccessible(true);

        assertDoesNotThrow(
                () -> metodo.invoke(gui));

        gui.dispose();
    }

    @Test
    void mostrarRespuestaCorrecta()
            throws Exception {

        InformeGUI gui =
                new InformeGUI(
                        new InformesHttpClient(
                                "http://localhost"));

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

        InformeGUI gui =
                new InformeGUI(
                        new InformesHttpClient(
                                "http://localhost"));

        Method metodo =
                InformeGUI.class.getDeclaredMethod(
                        "mostrar",
                        InformesHttpClient.Respuesta.class);

        metodo.setAccessible(true);

        assertDoesNotThrow(
                () -> metodo.invoke(
                        gui,
                        new InformesHttpClient.Respuesta(
                                404,
                                "No encontrado")));

        gui.dispose();
    }

    @Test
    void errorConexionConsultar()
            throws Exception {

        InformeGUI gui =
                new InformeGUI(
                        new InformesHttpClient(
                                "http://127.0.0.1:9999/informes"));

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("medico");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        ((JTextField) campo(gui, "txtIdInforme"))
                .setText("1");

        Method metodo =
                InformeGUI.class.getDeclaredMethod(
                        "consultarInforme");

        metodo.setAccessible(true);

        assertDoesNotThrow(
                () -> metodo.invoke(gui));

        gui.dispose();
    }

    @Test
    void errorConexionPaciente()
            throws Exception {

        InformeGUI gui =
                new InformeGUI(
                        new InformesHttpClient(
                                "http://127.0.0.1:9999/informes"));

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("medico");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        ((JTextField) campo(gui, "txtIdPaciente"))
                .setText("1");

        Method metodo =
                InformeGUI.class.getDeclaredMethod(
                        "consultarInformesPaciente");

        metodo.setAccessible(true);

        assertDoesNotThrow(
                () -> metodo.invoke(gui));

        gui.dispose();
    }

    @Test
void crearInformeCorrectamente()
        throws Exception {

    InformesHttpClient cliente =
            new InformesHttpClient(
                    "http://localhost");

    InformeGUI gui =
            new InformeGUI(cliente);

    ((JTextField) campo(gui,"txtUsuario"))
            .setText("medico");

    ((JPasswordField) campo(gui,"txtClave"))
            .setText("demo");

    ((JTextField) campo(gui,"txtIdPaciente"))
            .setText("1");

    ((JTextField) campo(gui,"txtIdPrueba"))
            .setText("1");

    ((JTextField) campo(gui,"txtTipoPrueba"))
            .setText("RX");

    ((JTextField) campo(gui,"txtContenido"))
            .setText("Normal");

    Method metodo =
            InformeGUI.class.getDeclaredMethod(
                    "crearInforme");

    metodo.setAccessible(true);

    assertDoesNotThrow(
            () -> metodo.invoke(gui));

    gui.dispose();
}

@Test
void consultarInformeInvalido()
        throws Exception {

    InformeGUI gui =
            new InformeGUI(
                    new InformesHttpClient(
                            "http://localhost"));

    ((JTextField) campo(gui,"txtUsuario"))
            .setText("medico");

    ((JPasswordField) campo(gui,"txtClave"))
            .setText("demo");

    ((JTextField) campo(gui,"txtIdInforme"))
            .setText("abc");

    Method metodo =
            InformeGUI.class.getDeclaredMethod(
                    "consultarInforme");

    metodo.setAccessible(true);

    assertDoesNotThrow(
            () -> metodo.invoke(gui));

    gui.dispose();
}

@Test
void pacienteInvalido()
        throws Exception {

    InformeGUI gui =
            new InformeGUI(
                    new InformesHttpClient(
                            "http://localhost"));

    ((JTextField) campo(gui,"txtUsuario"))
            .setText("medico");

    ((JPasswordField) campo(gui,"txtClave"))
            .setText("demo");

    ((JTextField) campo(gui,"txtIdPaciente"))
            .setText("abc");

    Method metodo =
            InformeGUI.class.getDeclaredMethod(
                    "consultarInformesPaciente");

    metodo.setAccessible(true);

    assertDoesNotThrow(
            () -> metodo.invoke(gui));

    gui.dispose();
}
}