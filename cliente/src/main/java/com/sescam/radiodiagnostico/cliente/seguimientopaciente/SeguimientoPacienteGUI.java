package com.sescam.radiodiagnostico.cliente.seguimientopaciente;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

/**
 * Pantalla del paciente para consultar sus seguimientos y revisiones
 * periódicas (CDU17, RF22).
 */
public class SeguimientoPacienteGUI extends JFrame {

    private final JTextField txtUsuario;
    private final JPasswordField txtClave;
    private final JTextField txtIdSeguimiento;
    private final JTextArea areaResultado;

    private final SeguimientoPacienteHttpClient clienteHttp;

    public SeguimientoPacienteGUI() {
        this(new SeguimientoPacienteHttpClient());
    }

    public SeguimientoPacienteGUI(SeguimientoPacienteHttpClient clienteHttp) {
        this.clienteHttp = clienteHttp;

        setTitle("SESCAM - Mis seguimientos y revisiones (CDU17)");
        setSize(700, 520);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        txtUsuario = new JTextField();
        txtClave = new JPasswordField();
        txtIdSeguimiento = new JTextField();

        panel.add(new JLabel("Usuario (paciente):"));
        panel.add(txtUsuario);
        panel.add(new JLabel("Contraseña:"));
        panel.add(txtClave);
        panel.add(new JLabel("ID Seguimiento (opcional):"));
        panel.add(txtIdSeguimiento);

        JPanel panelBotones = new JPanel(new FlowLayout());
        JButton btnTodos = new JButton("Ver mis seguimientos");
        JButton btnUno = new JButton("Ver seguimiento");
        panelBotones.add(btnTodos);
        panelBotones.add(btnUno);

        areaResultado = new JTextArea();
        areaResultado.setEditable(false);

        JPanel panelCentro = new JPanel(new BorderLayout());
        panelCentro.add(panel, BorderLayout.NORTH);
        panelCentro.add(panelBotones, BorderLayout.CENTER);

        add(panelCentro, BorderLayout.NORTH);
        add(new JScrollPane(areaResultado), BorderLayout.CENTER);

        btnTodos.addActionListener(e -> verMisSeguimientos());
        btnUno.addActionListener(e -> verSeguimiento());
    }

    private void prepararCredenciales() {
        String usuario = txtUsuario.getText().trim();
        char[] clave = txtClave.getPassword();
        try {
            if (!ValidacionesSeguimientoPaciente.validarTexto(usuario) || clave.length == 0) {
                throw new IllegalArgumentException("Introduce el usuario y la contraseña.");
            }
            clienteHttp.setCredenciales(usuario, new String(clave));
        } finally {
            Arrays.fill(clave, '\0');
        }
    }

    private void verMisSeguimientos() {
        try {
            prepararCredenciales();
            mostrar(clienteHttp.misSeguimientos());
        } catch (IllegalArgumentException ex) {
            mostrarError(ex.getMessage());
        } catch (Exception ex) {
            mostrarError("Error al conectar con el servidor: " + ex.getMessage());
        }
    }

    private void verSeguimiento() {
        try {
            prepararCredenciales();
            if (!ValidacionesSeguimientoPaciente.validarId(txtIdSeguimiento.getText())) {
                throw new IllegalArgumentException(
                        "El ID de seguimiento debe ser un entero positivo.");
            }
            mostrar(clienteHttp.seguimiento(
                    Integer.parseInt(txtIdSeguimiento.getText().trim())));
        } catch (IllegalArgumentException ex) {
            mostrarError(ex.getMessage());
        } catch (Exception ex) {
            mostrarError("Error al conectar con el servidor: " + ex.getMessage());
        }
    }

    private void mostrar(SeguimientoPacienteHttpClient.Respuesta respuesta) {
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
        SwingUtilities.invokeLater(() -> new SeguimientoPacienteGUI().setVisible(true));
    }
}
