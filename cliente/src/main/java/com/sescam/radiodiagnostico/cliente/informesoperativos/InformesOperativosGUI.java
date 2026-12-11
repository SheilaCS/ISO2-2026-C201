package com.sescam.radiodiagnostico.cliente.informesoperativos;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

/**
 * Pantalla de informes operativos (CDU20, RF16): ocupación de agendas,
 * tiempos de espera y cancelaciones.
 */
public class InformesOperativosGUI extends JFrame {

    /** Operación que se realiza con el cliente HTTP una vez validados los datos. */
    @FunctionalInterface
    private interface Peticion {
        InformesOperativosHttpClient.Respuesta enviar() throws Exception;
    }

    private final JTextField txtUsuario;
    private final JPasswordField txtClave;
    private final JTextField txtDesde;
    private final JTextField txtHasta;
    private final JTextField txtMedicos;
    private final JTextArea areaResultado;

    private final InformesOperativosHttpClient clienteHttp;

    public InformesOperativosGUI() {
        this(new InformesOperativosHttpClient());
    }

    public InformesOperativosGUI(InformesOperativosHttpClient clienteHttp) {
        this.clienteHttp = clienteHttp;

        setTitle("SESCAM - Informes operativos (CDU20)");
        setSize(760, 600);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridLayout(5, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        txtUsuario = new JTextField();
        txtClave = new JPasswordField();
        txtDesde = new JTextField();
        txtHasta = new JTextField();
        txtMedicos = new JTextField();

        panel.add(new JLabel("Usuario (administrativo):"));
        panel.add(txtUsuario);
        panel.add(new JLabel("Contraseña:"));
        panel.add(txtClave);
        panel.add(new JLabel("Desde (AAAA-MM-DD):"));
        panel.add(txtDesde);
        panel.add(new JLabel("Hasta (AAAA-MM-DD):"));
        panel.add(txtHasta);
        panel.add(new JLabel("ID Médicos (separados por comas):"));
        panel.add(txtMedicos);

        JPanel panelBotones = new JPanel(new FlowLayout());
        JButton btnOcupacion = new JButton("Ocupación de agendas");
        JButton btnEsperas = new JButton("Tiempos de espera");
        JButton btnCancelaciones = new JButton("Cancelaciones");
        JButton btnCompleto = new JButton("Informe completo");
        panelBotones.add(btnOcupacion);
        panelBotones.add(btnEsperas);
        panelBotones.add(btnCancelaciones);
        panelBotones.add(btnCompleto);

        areaResultado = new JTextArea();
        areaResultado.setEditable(false);
        areaResultado.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        JPanel panelCentro = new JPanel(new BorderLayout());
        panelCentro.add(panel, BorderLayout.NORTH);
        panelCentro.add(panelBotones, BorderLayout.CENTER);

        add(panelCentro, BorderLayout.NORTH);
        add(new JScrollPane(areaResultado), BorderLayout.CENTER);

        btnOcupacion.addActionListener(e -> ejecutar(true, true, () -> clienteHttp.ocupacion(
                txtDesde.getText(), txtHasta.getText(), txtMedicos.getText())));
        btnEsperas.addActionListener(e -> ejecutar(false, false, clienteHttp::esperas));
        btnCancelaciones.addActionListener(e -> ejecutar(true, false, () -> clienteHttp.cancelaciones(
                txtDesde.getText(), txtHasta.getText())));
        btnCompleto.addActionListener(e -> ejecutar(true, true, () -> clienteHttp.completo(
                txtDesde.getText(), txtHasta.getText(), txtMedicos.getText())));
    }

    /**
     * Valida los datos que necesita el informe, envía la petición y muestra
     * el resultado o el error.
     */
    private void ejecutar(boolean necesitaPeriodo, boolean necesitaMedicos, Peticion peticion) {
        try {
            prepararCredenciales();
            if (necesitaPeriodo && !ValidacionesInformesOperativos.validarPeriodo(
                    txtDesde.getText(), txtHasta.getText())) {
                throw new IllegalArgumentException("Introduce un periodo válido (AAAA-MM-DD), "
                        + "con la fecha final igual o posterior a la inicial y de un año como máximo.");
            }
            if (necesitaMedicos && !ValidacionesInformesOperativos.validarMedicos(
                    txtMedicos.getText())) {
                throw new IllegalArgumentException("Introduce entre 1 y "
                        + ValidacionesInformesOperativos.MAXIMO_MEDICOS
                        + " ID de médico positivos, separados por comas.");
            }
            mostrar(peticion.enviar());
        } catch (IllegalArgumentException ex) {
            mostrarError(ex.getMessage());
        } catch (Exception ex) {
            mostrarError("Error al conectar con el servidor: " + ex.getMessage());
        }
    }

    private void prepararCredenciales() {
        String usuario = txtUsuario.getText().trim();
        char[] caracteres = txtClave.getPassword();
        String clave = new String(caracteres);
        Arrays.fill(caracteres, '\0');
        if (!ValidacionesInformesOperativos.validarTexto(usuario)
                || !ValidacionesInformesOperativos.validarTexto(clave)) {
            throw new IllegalArgumentException("Introduce el usuario y la contraseña.");
        }
        clienteHttp.setCredenciales(usuario, clave);
    }

    private void mostrar(InformesOperativosHttpClient.Respuesta respuesta) {
        if (respuesta.correcta()) {
            areaResultado.setText(respuesta.texto());
        } else {
            mostrarError("Error " + respuesta.codigo() + ": " + respuesta.texto());
        }
    }

    protected void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new InformesOperativosGUI().setVisible(true));
    }
}
