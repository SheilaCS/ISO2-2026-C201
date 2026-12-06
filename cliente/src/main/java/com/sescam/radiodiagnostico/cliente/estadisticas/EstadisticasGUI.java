package com.sescam.radiodiagnostico.cliente.estadisticas;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Pantalla de estadísticas del médico (CDU19, RF11).
 */
public class EstadisticasGUI extends JFrame {

    final JTextField txtUsuario = new JTextField();
    final JPasswordField txtClave = new JPasswordField();
    final JTextField txtDesde = new JTextField();
    final JTextField txtHasta = new JTextField();
    final JTextArea areaResultado = new JTextArea();

    private final EstadisticasHttpClient clienteHttp;

    public EstadisticasGUI() {
        this(new EstadisticasHttpClient());
    }

    public EstadisticasGUI(EstadisticasHttpClient clienteHttp) {
        this.clienteHttp = clienteHttp;

        setTitle("SESCAM - Estadísticas del médico (CDU19)");
        setSize(620, 520);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridLayout(4, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.add(new JLabel("Usuario (médico):"));
        panel.add(txtUsuario);
        panel.add(new JLabel("Contraseña:"));
        panel.add(txtClave);
        panel.add(new JLabel("Desde (AAAA-MM-DD, opcional):"));
        panel.add(txtDesde);
        panel.add(new JLabel("Hasta (AAAA-MM-DD, opcional):"));
        panel.add(txtHasta);

        JButton btnConsultar = new JButton("Consultar");
        JPanel panelBotones = new JPanel(new FlowLayout());
        panelBotones.add(btnConsultar);

        areaResultado.setEditable(false);
        areaResultado.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        JPanel arriba = new JPanel(new BorderLayout());
        arriba.add(panel, BorderLayout.NORTH);
        arriba.add(panelBotones, BorderLayout.CENTER);
        add(arriba, BorderLayout.NORTH);
        add(new JScrollPane(areaResultado), BorderLayout.CENTER);

        btnConsultar.addActionListener(e -> consultar());
    }

    void consultar() {
        String usuario = txtUsuario.getText().trim();
        String clave = new String(txtClave.getPassword());
        String desde = txtDesde.getText().trim();
        String hasta = txtHasta.getText().trim();

        if (!ValidacionesEstadisticas.validarTexto(usuario)
                || !ValidacionesEstadisticas.validarTexto(clave)) {
            mostrarError("Introduce el usuario y la contraseña.");
            return;
        }
        if (!ValidacionesEstadisticas.validarFecha(desde)
                || !ValidacionesEstadisticas.validarFecha(hasta)) {
            mostrarError("Las fechas deben tener el formato AAAA-MM-DD.");
            return;
        }
        if (!ValidacionesEstadisticas.validarPeriodo(desde, hasta)) {
            mostrarError("La fecha «desde» no puede ser posterior a «hasta».");
            return;
        }

        areaResultado.setText("");
        try {
            clienteHttp.setCredenciales(usuario, clave);
            EstadisticasHttpClient.Respuesta respuesta = clienteHttp.consultar(desde, hasta);
            if (respuesta.correcta()) {
                areaResultado.setText(respuesta.texto());
            } else {
                mostrarError("Error " + respuesta.codigo() + ": " + respuesta.texto());
            }
        } catch (IOException ex) {
            mostrarError("No se puede conectar con el servidor de estadísticas (puerto 8098).");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            mostrarError("La consulta se ha interrumpido.");
        }
    }

    protected void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new EstadisticasGUI().setVisible(true));
    }
}
