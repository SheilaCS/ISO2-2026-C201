package com.sescam.radiodiagnostico.cliente.informes;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class InformeGUITest {

    private static class InformeGUIFake
        extends InformeGUI {

    private String ultimoError;

    InformeGUIFake() {
        this(new InformesHttpClient(
                "http://localhost"));
    }

    InformeGUIFake(
            InformesHttpClient cliente) {

        super(cliente);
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

    @Test
void crearInformeUsuarioVacio() throws Exception {

    InformeGUIFake gui = new InformeGUIFake();

    ((javax.swing.JTextField) campo(gui, "txtUsuario"))
            .setText("");

    ((javax.swing.JPasswordField) campo(gui, "txtClave"))
            .setText("demo");

    Method metodo =
            InformeGUI.class.getDeclaredMethod("crearInforme");

    metodo.setAccessible(true);
    metodo.invoke(gui);

    assertEquals(
            "Introduce el usuario y la contraseña.",
            gui.ultimoError);

    gui.dispose();
}

@Test
void crearInformeClaveVacia() throws Exception {

    InformeGUIFake gui = new InformeGUIFake();

    ((javax.swing.JTextField) campo(gui, "txtUsuario"))
            .setText("medico");

    ((javax.swing.JPasswordField) campo(gui, "txtClave"))
            .setText("");

    Method metodo =
            InformeGUI.class.getDeclaredMethod("crearInforme");

    metodo.setAccessible(true);
    metodo.invoke(gui);

    assertEquals(
            "Introduce el usuario y la contraseña.",
            gui.ultimoError);

    gui.dispose();
}

@Test
void crearInformePacienteInvalido() throws Exception {

    InformeGUIFake gui = new InformeGUIFake();

    ((javax.swing.JTextField) campo(gui, "txtUsuario"))
            .setText("medico");

    ((javax.swing.JPasswordField) campo(gui, "txtClave"))
            .setText("demo");

    ((javax.swing.JTextField) campo(gui, "txtIdPaciente"))
            .setText("abc");

    Method metodo =
            InformeGUI.class.getDeclaredMethod("crearInforme");

    metodo.setAccessible(true);
    metodo.invoke(gui);

    assertEquals(
            "El ID de paciente debe ser un entero positivo.",
            gui.ultimoError);

    gui.dispose();
}

@Test
void crearInformePruebaInvalida() throws Exception {

    InformeGUIFake gui = new InformeGUIFake();

    ((javax.swing.JTextField) campo(gui, "txtUsuario"))
            .setText("medico");

    ((javax.swing.JPasswordField) campo(gui, "txtClave"))
            .setText("demo");

    ((javax.swing.JTextField) campo(gui, "txtIdPaciente"))
            .setText("1");

    ((javax.swing.JTextField) campo(gui, "txtIdPrueba"))
            .setText("abc");

    Method metodo =
            InformeGUI.class.getDeclaredMethod("crearInforme");

    metodo.setAccessible(true);
    metodo.invoke(gui);

    assertEquals(
            "El ID de prueba debe ser un entero positivo.",
            gui.ultimoError);

    gui.dispose();
}

@Test
void crearInformeTipoPruebaVacio() throws Exception {

    InformeGUIFake gui = new InformeGUIFake();

    ((javax.swing.JTextField) campo(gui, "txtUsuario"))
            .setText("medico");

    ((javax.swing.JPasswordField) campo(gui, "txtClave"))
            .setText("demo");

    ((javax.swing.JTextField) campo(gui, "txtIdPaciente"))
            .setText("1");

    ((javax.swing.JTextField) campo(gui, "txtIdPrueba"))
            .setText("2");

    ((javax.swing.JTextField) campo(gui, "txtTipoPrueba"))
            .setText("");

    Method metodo =
            InformeGUI.class.getDeclaredMethod("crearInforme");

    metodo.setAccessible(true);
    metodo.invoke(gui);

    assertEquals(
            "El tipo de prueba no puede estar vacío.",
            gui.ultimoError);

    gui.dispose();
}

@Test
void crearInformeContenidoVacio() throws Exception {

    InformeGUIFake gui = new InformeGUIFake();

    ((javax.swing.JTextField) campo(gui, "txtUsuario"))
            .setText("medico");

    ((javax.swing.JPasswordField) campo(gui, "txtClave"))
            .setText("demo");

    ((javax.swing.JTextField) campo(gui, "txtIdPaciente"))
            .setText("1");

    ((javax.swing.JTextField) campo(gui, "txtIdPrueba"))
            .setText("2");

    ((javax.swing.JTextField) campo(gui, "txtTipoPrueba"))
            .setText("RX");

    ((javax.swing.JTextField) campo(gui, "txtContenido"))
            .setText("");

    Method metodo =
            InformeGUI.class.getDeclaredMethod("crearInforme");

    metodo.setAccessible(true);
    metodo.invoke(gui);

    assertEquals(
            "El informe no puede estar vacío.",
            gui.ultimoError);

    gui.dispose();
}

@Test
void crearInformeImagenesInvalidas() throws Exception {

    InformeGUIFake gui = new InformeGUIFake();

    ((javax.swing.JTextField) campo(gui, "txtUsuario"))
            .setText("medico");

    ((javax.swing.JPasswordField) campo(gui, "txtClave"))
            .setText("demo");

    ((javax.swing.JTextField) campo(gui, "txtIdPaciente"))
            .setText("1");

    ((javax.swing.JTextField) campo(gui, "txtIdPrueba"))
            .setText("2");

    ((javax.swing.JTextField) campo(gui, "txtTipoPrueba"))
            .setText("RX");

    ((javax.swing.JTextField) campo(gui, "txtContenido"))
            .setText("Informe");

    ((javax.swing.JTextField) campo(gui, "txtImagenes"))
            .setText("img1,,img3");

    Method metodo =
            InformeGUI.class.getDeclaredMethod("crearInforme");

    metodo.setAccessible(true);
    metodo.invoke(gui);

    assertEquals(
            "Hay una referencia de imagen vacía.",
            gui.ultimoError);

    gui.dispose();
}

@Test
void validarImagenesCorrectas() {
    assertTrue(
            ValidacionesInformes.validarImagenes(
                    "img1,img2,img3"));
}

@Test
void validarImagenesVaciasPermitidas() {
    assertTrue(
            ValidacionesInformes.validarImagenes(""));
}

@Test
void validarImagenesIncorrectas() {
    assertFalse(
            ValidacionesInformes.validarImagenes(
                    "img1,,img3"));
}

@Test
void validarIdNulo() {
    assertFalse(
            ValidacionesInformes.validarId(null));
}

private static class InformesHttpClientOK
        extends InformesHttpClient {

    @Override
    public Respuesta crearInforme(
            int idPaciente,
            int idPrueba,
            String tipoPrueba,
            String contenido,
            String imagenes) {

        return new Respuesta(
                200,
                "Informe creado");
    }

    @Override
    public Respuesta consultarInforme(int idInforme) {

        return new Respuesta(
                200,
                "Informe encontrado");
    }

    @Override
    public Respuesta consultarInformesPaciente(int idPaciente) {

        return new Respuesta(
                200,
                "Listado informes");
    }
}

private static class InformesHttpClientError
        extends InformesHttpClient {

    @Override
    public Respuesta crearInforme(
            int idPaciente,
            int idPrueba,
            String tipoPrueba,
            String contenido,
            String imagenes)
            throws java.io.IOException {

        throw new java.io.IOException("fallo");
    }

    @Override
    public Respuesta consultarInforme(int idInforme)
            throws java.io.IOException {

        throw new java.io.IOException("fallo");
    }

    @Override
    public Respuesta consultarInformesPaciente(int idPaciente)
            throws java.io.IOException {

        throw new java.io.IOException("fallo");
    }
}

@Test
void crearInformeCorrecto() throws Exception {

    InformeGUIFake gui =
            new InformeGUIFake(
                    new InformesHttpClientOK());

    ((JTextField) campo(gui, "txtUsuario"))
            .setText("medico");

    ((JPasswordField) campo(gui, "txtClave"))
            .setText("demo");

    ((JTextField) campo(gui, "txtIdPaciente"))
            .setText("1");

    ((JTextField) campo(gui, "txtIdPrueba"))
            .setText("2");

    ((JTextField) campo(gui, "txtTipoPrueba"))
            .setText("RX");

    ((JTextField) campo(gui, "txtContenido"))
            .setText("Informe correcto");

    ((JTextField) campo(gui, "txtImagenes"))
            .setText("img1");

    Method metodo =
            InformeGUI.class.getDeclaredMethod(
                    "crearInforme");

    metodo.setAccessible(true);
    metodo.invoke(gui);

    JTextArea area =
            (JTextArea) campo(gui, "areaResultado");

    assertEquals(
            "Informe creado",
            area.getText());

    gui.dispose();
}

@Test
void crearInformeErrorServidor() throws Exception {

    InformeGUIFake gui =
            new InformeGUIFake(
                    new InformesHttpClientError());

    ((JTextField) campo(gui, "txtUsuario"))
            .setText("medico");

    ((JPasswordField) campo(gui, "txtClave"))
            .setText("demo");

    ((JTextField) campo(gui, "txtIdPaciente"))
            .setText("1");

    ((JTextField) campo(gui, "txtIdPrueba"))
            .setText("2");

    ((JTextField) campo(gui, "txtTipoPrueba"))
            .setText("RX");

    ((JTextField) campo(gui, "txtContenido"))
            .setText("Informe");

    Method metodo =
            InformeGUI.class.getDeclaredMethod(
                    "crearInforme");

    metodo.setAccessible(true);
    metodo.invoke(gui);

    assertEquals(
            "Error al conectar con el servidor: fallo",
            gui.ultimoError);

    gui.dispose();
}

@Test
void consultarInformeCorrecto() throws Exception {

    InformeGUIFake gui =
            new InformeGUIFake(
                    new InformesHttpClientOK());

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
    metodo.invoke(gui);

    JTextArea area =
            (JTextArea) campo(gui,
                    "areaResultado");

    assertEquals(
            "Informe encontrado",
            area.getText());

    gui.dispose();
}

@Test
void consultarInformeErrorServidor() throws Exception {

    InformeGUIFake gui =
            new InformeGUIFake(
                    new InformesHttpClientError());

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
    metodo.invoke(gui);

    assertEquals(
            "Error al conectar con el servidor: fallo",
            gui.ultimoError);

    gui.dispose();
}

@Test
void consultarPacienteCorrecto() throws Exception {

    InformeGUIFake gui =
            new InformeGUIFake(
                    new InformesHttpClientOK());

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
    metodo.invoke(gui);

    JTextArea area =
            (JTextArea) campo(gui,
                    "areaResultado");

    assertEquals(
            "Listado informes",
            area.getText());

    gui.dispose();
}

@Test
void consultarPacienteErrorServidor() throws Exception {

    InformeGUIFake gui =
            new InformeGUIFake(
                    new InformesHttpClientError());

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
    metodo.invoke(gui);

    assertEquals(
            "Error al conectar con el servidor: fallo",
            gui.ultimoError);

    gui.dispose();
}

@Test
void consultarInformeCero() throws Exception {

    InformeGUIFake gui =
            new InformeGUIFake();

    ((JTextField) campo(gui, "txtUsuario"))
            .setText("medico");

    ((JPasswordField) campo(gui, "txtClave"))
            .setText("demo");

    ((JTextField) campo(gui, "txtIdInforme"))
            .setText("0");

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
void consultarInformeNegativo() throws Exception {

    InformeGUIFake gui =
            new InformeGUIFake();

    ((JTextField) campo(gui, "txtUsuario"))
            .setText("medico");

    ((JPasswordField) campo(gui, "txtClave"))
            .setText("demo");

    ((JTextField) campo(gui, "txtIdInforme"))
            .setText("-1");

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
}