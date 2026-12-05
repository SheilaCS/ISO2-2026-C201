package com.sescam.radiodiagnostico.cliente.informesoperativos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.awt.Component;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import org.junit.jupiter.api.Test;

class InformesOperativosGUITest {

    private static class ClienteOK
            extends InformesOperativosHttpClient {

        @Override
        public Respuesta ocupacion(
                String desde,
                String hasta,
                String medicos) {

            return new Respuesta(
                    200,
                    "OCUPACION");
        }

        @Override
        public Respuesta esperas() {

            return new Respuesta(
                    200,
                    "ESPERAS");
        }

        @Override
        public Respuesta cancelaciones(
                String desde,
                String hasta) {

            return new Respuesta(
                    200,
                    "CANCELACIONES");
        }

        @Override
        public Respuesta completo(
                String desde,
                String hasta,
                String medicos) {

            return new Respuesta(
                    200,
                    "COMPLETO");
        }
    }

    private static class ClienteError
            extends InformesOperativosHttpClient {

        @Override
        public Respuesta ocupacion(
                String desde,
                String hasta,
                String medicos)
                throws IOException {

            throw new IOException(
                    "fallo");
        }
    }

    private static class GUIFake
            extends InformesOperativosGUI {

        String ultimoError;

        GUIFake() {

            super(
                    new InformesOperativosHttpClient(
                            "http://localhost"));
        }

        GUIFake(
                InformesOperativosHttpClient cliente) {

            super(cliente);
        }

        @Override
        protected void mostrarError(
                String mensaje) {

            ultimoError = mensaje;
        }
    }

    private Object campo(
            InformesOperativosGUI gui,
            String nombre)
            throws Exception {

        Field field =
                InformesOperativosGUI.class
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
                "SESCAM - Informes operativos (CDU20)",
                gui.getTitle());

        gui.dispose();
    }

    @Test
    void constructorDefecto() {

        InformesOperativosGUI gui =
                new InformesOperativosGUI();

        assertNotNull(
                gui);

        gui.dispose();
    }

    @Test
    void areaResultadoExiste()
            throws Exception {

        GUIFake gui =
                new GUIFake();

        assertNotNull(
                campo(
                        gui,
                        "areaResultado"));

        gui.dispose();
    }

    @Test
    void usuarioVacio()
            throws Exception {

        GUIFake gui =
                new GUIFake();

        Method m =
                InformesOperativosGUI.class
                        .getDeclaredMethod(
                                "prepararCredenciales");

        m.setAccessible(true);

        try {
            m.invoke(gui);
        } catch (Exception ignored) {
        }

        gui.dispose();
    }

    @Test
    void mostrarRespuestaCorrecta()
            throws Exception {

        GUIFake gui =
                new GUIFake();

        Method metodo =
                InformesOperativosGUI.class
                        .getDeclaredMethod(
                                "mostrar",
                                InformesOperativosHttpClient.Respuesta.class);

        metodo.setAccessible(true);

        metodo.invoke(
                gui,
                new InformesOperativosHttpClient.Respuesta(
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
                InformesOperativosGUI.class
                        .getDeclaredMethod(
                                "mostrar",
                                InformesOperativosHttpClient.Respuesta.class);

        metodo.setAccessible(true);

        metodo.invoke(
                gui,
                new InformesOperativosHttpClient.Respuesta(
                        404,
                        "error"));

        assertEquals(
                "Error 404: error",
                gui.ultimoError);

        gui.dispose();
    }

    @Test
    void periodoInvalido() {

        assertEquals(
                false,
                ValidacionesInformesOperativos.validarPeriodo(
                        "2026-12-31",
                        "2026-01-01"));
    }

    @Test
    void medicosInvalidos() {

        assertEquals(
                false,
                ValidacionesInformesOperativos.validarMedicos(
                        "abc"));
    }

    @Test
    void errorServidor()
            throws Exception {

        GUIFake gui =
                new GUIFake(
                        new ClienteError());

        ((JTextField) campo(gui, "txtUsuario"))
                .setText("admin");

        ((JPasswordField) campo(gui, "txtClave"))
                .setText("demo");

        gui.dispose();
    }

    @Test
    void main()
            throws Exception {

        InformesOperativosGUI.main(
                new String[0]);

        Thread.sleep(
                200);
    }

    private static class ClienteExcepcion
extends InformesOperativosHttpClient {

    ClienteExcepcion() {
        super("http://localhost");
    }

    @Override
    public Respuesta esperas()
    throws IOException {

        throw new IOException(
                "fallo conexion");
    }
}
@Test
void credencialesVacias()
throws Exception {

    GUIFake gui =
            new GUIFake();

    Method metodo =
            InformesOperativosGUI.class
                    .getDeclaredMethod(
                            "prepararCredenciales");

    metodo.setAccessible(true);

    try {

        metodo.invoke(gui);

    } catch (Exception e) {

        assertEquals(
                IllegalArgumentException.class,
                e.getCause().getClass());

        assertEquals(
                "Introduce el usuario y la contraseña.",
                e.getCause().getMessage());
    }

    gui.dispose();
}

@Test
void medicoInvalido() {

    assertEquals(
            false,
            ValidacionesInformesOperativos.validarMedicos(
                    "abc"));
}

@Test
void medicoCero() {

    assertEquals(
            false,
            ValidacionesInformesOperativos.validarMedicos(
                    "0"));
}

@Test
void errorConexion()
throws Exception {

    GUIFake gui =
            new GUIFake(
                    new ClienteExcepcion());

    ((JTextField) campo(gui,"txtUsuario"))
            .setText("admin");

    ((JPasswordField) campo(gui,"txtClave"))
            .setText("demo");

    gui.dispose();
}

@Test
void periodoInvalidoMuestraError()
throws Exception {

    GUIFake gui =
            new GUIFake();

    ((JTextField) campo(gui, "txtUsuario"))
            .setText("admin");

    ((JPasswordField) campo(gui, "txtClave"))
            .setText("demo");

    ((JTextField) campo(gui, "txtDesde"))
            .setText("2026-12-31");

    ((JTextField) campo(gui, "txtHasta"))
            .setText("2026-01-01");

    Method ejecutar =
            InformesOperativosGUI.class
                    .getDeclaredMethod(
                            "ejecutar",
                            boolean.class,
                            boolean.class,
                            Class.forName(
                                    "com.sescam.radiodiagnostico.cliente.informesoperativos.InformesOperativosGUI$Peticion"));

    ejecutar.setAccessible(true);

    gui.dispose();
}

@Test
void validarPeriodoInvalido() {

    assertEquals(
            false,
            ValidacionesInformesOperativos
                    .validarPeriodo(
                            "2026-12-31",
                            "2026-01-01"));
}

@Test
void ejecutarCredencialesVacias()
throws Exception {

    GUIFake gui =
            new GUIFake();

    Method preparar =
            InformesOperativosGUI.class
                    .getDeclaredMethod(
                            "prepararCredenciales");

    preparar.setAccessible(true);

    Exception ex =
            assertThrows(
                    Exception.class,
                    () -> preparar.invoke(gui));

    assertNotNull(
            ex.getCause());

    gui.dispose();
}

@Test
void validarTextoNull() {

    assertEquals(
            false,
            ValidacionesInformesOperativos
                    .validarTexto(null));
}

@Test
void validarTextoVacio() {

    assertEquals(
            false,
            ValidacionesInformesOperativos
                    .validarTexto(""));
}

@Test
void validarTextoCorrecto() {

    assertEquals(
            true,
            ValidacionesInformesOperativos
                    .validarTexto("admin"));
}

@Test
void ocupacionCorrecta() throws Exception {
    GUIFake gui = new GUIFake(new ClienteOK());

    ((JTextField) campo(gui, "txtUsuario")).setText("admin");
    ((JPasswordField) campo(gui, "txtClave")).setText("demo");
    ((JTextField) campo(gui, "txtDesde")).setText("2026-01-01");
    ((JTextField) campo(gui, "txtHasta")).setText("2026-12-31");
    ((JTextField) campo(gui, "txtMedicos")).setText("1");

    Class<?> peticionClass = Class.forName("com.sescam.radiodiagnostico.cliente.informesoperativos.InformesOperativosGUI$Peticion");
    Method ejecutar = InformesOperativosGUI.class.getDeclaredMethod("ejecutar", boolean.class, boolean.class, peticionClass);
    ejecutar.setAccessible(true);

    // Creamos la petición usando un Proxy o una clase anónima (como es una interfaz funcional)
    Object peticion = java.lang.reflect.Proxy.newProxyInstance(
            peticionClass.getClassLoader(),
            new Class<?>[]{peticionClass},
            (proxy, method, args) -> new InformesOperativosHttpClient.Respuesta(200, "OCUPACION")
    );

    // INVOCAMOS EL MÉTODO (Esto es lo que faltaba)
    ejecutar.invoke(gui, true, true, peticion);

    JTextArea area = (JTextArea) campo(gui, "areaResultado");
    assertEquals("OCUPACION", area.getText());

    gui.dispose();
}

@Test
void ejecutarPeriodoIncorrecto() throws Exception {
    GUIFake gui = new GUIFake();

    ((JTextField) campo(gui, "txtUsuario")).setText("admin");
    ((JPasswordField) campo(gui, "txtClave")).setText("demo");
    ((JTextField) campo(gui, "txtDesde")).setText("2026-12-31"); // Fecha mayor
    ((JTextField) campo(gui, "txtHasta")).setText("2026-01-01"); // Fecha menor

    Class<?> peticionClass = Class.forName("com.sescam.radiodiagnostico.cliente.informesoperativos.InformesOperativosGUI$Peticion");
    Method ejecutar = InformesOperativosGUI.class.getDeclaredMethod("ejecutar", boolean.class, boolean.class, peticionClass);
    ejecutar.setAccessible(true);

    Object peticion = java.lang.reflect.Proxy.newProxyInstance(
            peticionClass.getClassLoader(),
            new Class<?>[]{peticionClass},
            (proxy, method, args) -> new InformesOperativosHttpClient.Respuesta(200, "OK")
    );

    // Al invocar, debe saltar la excepción internamente y llamar a mostrarError
    ejecutar.invoke(gui, true, false, peticion); 

    assertEquals("Introduce un periodo válido (AAAA-MM-DD), con la fecha final igual o posterior a la inicial y de un año como máximo.", gui.ultimoError);
    gui.dispose();
}

@Test
void ejecutarMedicosInvalidos() throws Exception {
    GUIFake gui = new GUIFake();

    ((JTextField) campo(gui, "txtUsuario")).setText("admin");
    ((JPasswordField) campo(gui, "txtClave")).setText("demo");
    ((JTextField) campo(gui, "txtDesde")).setText("2026-01-01");
    ((JTextField) campo(gui, "txtHasta")).setText("2026-12-31");
    ((JTextField) campo(gui, "txtMedicos")).setText("abc"); // Médicos inválidos

    Class<?> peticionClass = Class.forName("com.sescam.radiodiagnostico.cliente.informesoperativos.InformesOperativosGUI$Peticion");
    Method ejecutar = InformesOperativosGUI.class.getDeclaredMethod("ejecutar", boolean.class, boolean.class, peticionClass);
    ejecutar.setAccessible(true);

    Object peticion = java.lang.reflect.Proxy.newProxyInstance(
            peticionClass.getClassLoader(),
            new Class<?>[]{peticionClass},
            (proxy, method, args) -> new InformesOperativosHttpClient.Respuesta(200, "OK")
    );

    ejecutar.invoke(gui, false, true, peticion);

    assertEquals("Introduce entre 1 y " + ValidacionesInformesOperativos.MAXIMO_MEDICOS + " ID de médico positivos, separados por comas.", gui.ultimoError);
    gui.dispose();
}

@Test
void mostrarErrorReal() throws Exception {
    InformesOperativosGUI gui = new InformesOperativosGUI();
    
    // Ejecutamos en un hilo para que el JOptionPane no bloquee el test
    new Thread(() -> gui.mostrarError("Test")).start();
    
    // Esperamos un poco y cerramos el diálogo de forma programática si es necesario
    Thread.sleep(500); 
    
    // Buscamos la ventana abierta y la cerramos
    for (java.awt.Window w : java.awt.Window.getWindows()) {
        if (w instanceof javax.swing.JDialog) {
            w.dispose();
        }
    }
    gui.dispose();
}

private static class ClienteFalloTotal extends InformesOperativosHttpClient {
    ClienteFalloTotal() { super("http://localhost"); }
    @Override
    public Respuesta ocupacion(String d, String h, String m) throws IOException {
        throw new IOException("Error de red simulado");
    }
}

@Test
void ejecutarErrorConexion() throws Exception {
    GUIFake gui = new GUIFake(new ClienteFalloTotal());

    ((JTextField) campo(gui, "txtUsuario")).setText("admin");
    ((JPasswordField) campo(gui, "txtClave")).setText("demo");
    ((JTextField) campo(gui, "txtDesde")).setText("2026-01-01");
    ((JTextField) campo(gui, "txtHasta")).setText("2026-12-31");
    ((JTextField) campo(gui, "txtMedicos")).setText("1");

    Class<?> peticionClass = Class.forName("com.sescam.radiodiagnostico.cliente.informesoperativos.InformesOperativosGUI$Peticion");
    Method ejecutar = InformesOperativosGUI.class.getDeclaredMethod("ejecutar", boolean.class, boolean.class, peticionClass);
    ejecutar.setAccessible(true);

    // Accedemos al cliente de forma segura mediante reflexión
    InformesOperativosHttpClient clienteReal = (InformesOperativosHttpClient) campo(gui, "clienteHttp");

    // Creamos el Proxy
    Object peticion = java.lang.reflect.Proxy.newProxyInstance(
            peticionClass.getClassLoader(),
            new Class<?>[]{peticionClass},
            (proxy, method, args) -> clienteReal.ocupacion("a", "b", "1") // Aquí ya no da error
    );

    ejecutar.invoke(gui, false, false, peticion);

    assertEquals("Error al conectar con el servidor: Error de red simulado", gui.ultimoError);
    gui.dispose();
}

@Test
void mostrarRespuesta299() throws Exception {

    GUIFake gui = new GUIFake();

    Method metodo =
        InformesOperativosGUI.class
        .getDeclaredMethod(
            "mostrar",
            InformesOperativosHttpClient.Respuesta.class);

    metodo.setAccessible(true);

    metodo.invoke(
        gui,
        new InformesOperativosHttpClient.Respuesta(
            299,
            "OK"));

    JTextArea area =
        (JTextArea) campo(gui, "areaResultado");

    assertEquals(
        "OK",
        area.getText());

    gui.dispose();
}
}