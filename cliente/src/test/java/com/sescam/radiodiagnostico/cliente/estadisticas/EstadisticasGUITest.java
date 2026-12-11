package com.sescam.radiodiagnostico.cliente.estadisticas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("CDU19 · Pantalla de estadísticas del médico")
class EstadisticasGUITest {

    /** Cliente de mentira: apunta lo que se le pide y devuelve lo que preparamos. */
    private static class ClienteFalso extends EstadisticasHttpClient {
        boolean llamado;
        String usuario;
        String desde;
        String hasta;
        EstadisticasHttpClient.Respuesta respuesta = new Respuesta(200, "Solicitudes: 3");
        IOException fallo;

        ClienteFalso() {
            super("http://127.0.0.1:1/estadisticas");
        }

        @Override
        public void setCredenciales(String usuario, String clave) {
            this.usuario = usuario;
        }

        @Override
        public Respuesta consultar(String desde, String hasta) throws IOException {
            llamado = true;
            this.desde = desde;
            this.hasta = hasta;
            if (fallo != null) {
                throw fallo;
            }
            return respuesta;
        }
    }

    /** Pantalla que guarda el último error en lugar de abrir una ventana. */
    private static class PantallaDePrueba extends EstadisticasGUI {
        String ultimoError;

        PantallaDePrueba(EstadisticasHttpClient cliente) {
            super(cliente);
        }

        @Override
        protected void mostrarError(String mensaje) {
            ultimoError = mensaje;
        }
    }

    private ClienteFalso cliente;
    private PantallaDePrueba gui;

    @BeforeEach
    void preparar() {
        cliente = new ClienteFalso();
        gui = new PantallaDePrueba(cliente);
        gui.txtUsuario.setText("medico.demo");
        gui.txtClave.setText("demo");
    }

    @AfterEach
    void cerrar() {
        gui.dispose();
    }

    @Test
    @DisplayName("La pantalla tiene su título y el resultado no se puede editar")
    void pantalla() {
        assertEquals("SESCAM - Estadísticas del médico (CDU19)", gui.getTitle());
        assertFalse(gui.areaResultado.isEditable());
    }

    @Test
    @DisplayName("Una consulta correcta muestra las estadísticas")
    void consultaCorrecta() {
        gui.txtDesde.setText(" 2026-12-01 ");

        gui.consultar();

        assertEquals("Solicitudes: 3", gui.areaResultado.getText());
        assertEquals("medico.demo", cliente.usuario);
        assertEquals("2026-12-01", cliente.desde);
        assertEquals("", cliente.hasta);
        assertNull(gui.ultimoError);
    }

    @ParameterizedTest(name = "usuario=\"{0}\", clave=\"{1}\"")
    @DisplayName("Sin usuario o contraseña avisa y no consulta")
    @CsvSource({"'', demo", "medico.demo, ''", "'   ', ''"})
    void sinCredenciales(String usuario, String clave) {
        gui.txtUsuario.setText(usuario);
        gui.txtClave.setText(clave);

        gui.consultar();

        assertEquals("Introduce el usuario y la contraseña.", gui.ultimoError);
        assertFalse(cliente.llamado);
    }

    @Test
    @DisplayName("Una fecha mal escrita avisa y no consulta")
    void fechaIncorrecta() {
        gui.txtHasta.setText("31/12/2026");

        gui.consultar();

        assertTrue(gui.ultimoError.contains("AAAA-MM-DD"));
        assertFalse(cliente.llamado);
    }

    @Test
    @DisplayName("Un periodo invertido avisa y no consulta")
    void periodoInvertido() {
        gui.txtDesde.setText("2026-12-10");
        gui.txtHasta.setText("2026-12-01");

        gui.consultar();

        assertTrue(gui.ultimoError.contains("posterior"));
        assertFalse(cliente.llamado);
    }

    @Test
    @DisplayName("Si el servidor responde 403 se muestra el error")
    void accesoDenegado() {
        cliente.respuesta = new EstadisticasHttpClient.Respuesta(403,
                "Acceso denegado: se requiere el permiso SOLICITAR_PRUEBAS");

        gui.consultar();

        assertEquals("Error 403: Acceso denegado: se requiere el permiso SOLICITAR_PRUEBAS",
                gui.ultimoError);
        assertEquals("", gui.areaResultado.getText());
    }

    @Test
    @DisplayName("Si el servidor está apagado se avisa de que no se puede conectar")
    void servidorApagado() {
        cliente.fallo = new IOException("Connection refused");

        gui.consultar();

        assertTrue(gui.ultimoError.contains("No se puede conectar"));
    }
}