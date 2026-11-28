package com.sescam.radiodiagnostico.cliente.estadosolicitudes;

import javax.swing.*;
import java.awt.*;

/**
 * Pantalla de consulta del estado de solicitudes y agendas (CDU14, RF08).
 */
public class EstadoSolicitudesGUI extends JFrame {

    private final JTextField txtUsuario;
    private final JPasswordField txtClave;
    private final JTextField txtIdSolicitud;
    private final JTextField txtIdMedico;
    private final JTextArea areaResultado;

    private final EstadoSolicitudesHttpClient clienteHttp;

    public EstadoSolicitudesGUI() {
        this(new EstadoSolicitudesHttpClient());
    }

    public EstadoSolicitudesGUI(EstadoSolicitudesHttpClient clienteHttp) {
        this.clienteHttp = clienteHttp;

        setTitle("SESCAM - Estado de solicitudes y agendas (CDU14)");
        setSize(700, 520);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridLayout(4, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        txtUsuario = new JTextField();
        txtClave = new JPasswordField();
        txtIdSolicitud = new JTextField();
        txtIdMedico = new JTextField();

        panel.add(new JLabel("Usuario (médico):"));
        panel.add(txtUsuario);
        panel.add(new JLabel("Contraseña:"));
        panel.add(txtClave);
        panel.add(new JLabel("ID Solicitud:"));
        panel.add(txtIdSolicitud);
        panel.add(new JLabel("ID Médico (para la agenda):"));
        panel.add(txtIdMedico);

        JPanel panelBotones = new JPanel(new FlowLayout());
        JButton btnEstado = new JButton("Consultar estado");
        JButton btnAgenda = new JButton("Consultar agenda");
        panelBotones.add(btnEstado);
        panelBotones.add(btnAgenda);

        areaResultado = new JTextArea();
        areaResultado.setEditable(false);

        JPanel panelCentro = new JPanel(new BorderLayout());
        panelCentro.add(panel, BorderLayout.NORTH);
        panelCentro.add(panelBotones, BorderLayout.CENTER);

        add(panelCentro, BorderLayout.NORTH);
        add(new JScrollPane(areaResultado), BorderLayout.CENTER);

        btnEstado.addActionListener(e -> consultarEstado());
        btnAgenda.addActionListener(e -> consultarAgenda());
    }

    private void prepararCredenciales() {
        String usuario = txtUsuario.getText().trim();
        String clave = new String(txtClave.getPassword());
        if (!ValidacionesEstadoSolicitudes.validarTexto(usuario)
                || !ValidacionesEstadoSolicitudes.validarTexto(clave)) {
            throw new IllegalArgumentException("Introduce el usuario y la contraseña.");
        }
        clienteHttp.setCredenciales(usuario, clave);
    }

    private void consultarEstado() {
        try {
            prepararCredenciales();
            if (!ValidacionesEstadoSolicitudes.validarId(txtIdSolicitud.getText())) {
                throw new IllegalArgumentException("El ID de solicitud debe ser un entero positivo.");
            }
            mostrar(clienteHttp.consultarEstado(
                    Integer.parseInt(txtIdSolicitud.getText().trim())));
        } catch (IllegalArgumentException ex) {
            mostrarError(ex.getMessage());
        } catch (Exception ex) {
            mostrarError("Error al conectar con el servidor: " + ex.getMessage());
        }
    }

    private void consultarAgenda() {
        try {
            prepararCredenciales();
            if (!ValidacionesEstadoSolicitudes.validarId(txtIdMedico.getText())) {
                throw new IllegalArgumentException("El ID de médico debe ser un entero positivo.");
            }
            mostrar(clienteHttp.consultarAgenda(
                    Integer.parseInt(txtIdMedico.getText().trim())));
        } catch (IllegalArgumentException ex) {
            mostrarError(ex.getMessage());
        } catch (Exception ex) {
            mostrarError("Error al conectar con el servidor: " + ex.getMessage());
        }
    }

    private void mostrar(EstadoSolicitudesHttpClient.Respuesta respuesta) {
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
        SwingUtilities.invokeLater(() -> new EstadoSolicitudesGUI().setVisible(true));
    }
}
