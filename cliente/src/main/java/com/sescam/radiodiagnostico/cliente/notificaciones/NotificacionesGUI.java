package com.sescam.radiodiagnostico.cliente.notificaciones;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

public class NotificacionesGUI extends JFrame {

    private final NotificacionesHttpClient cliente;

    private final JTextField campoUsuario = new JTextField();
    private final JPasswordField campoClave = new JPasswordField();
    private final JButton actualizar = new JButton("Actualizar");
    private final JButton marcarLeida = new JButton("Marcar como leída");
    private final JLabel mensaje = new JLabel(
            "Introduce tus credenciales y pulsa Actualizar.");

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{
                    "ID", "Tipo", "Asunto", "Mensaje", "Fecha", "Leída"
            }, 0) {

        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };

    private final JTable tabla = new JTable(modelo);

    public NotificacionesGUI() {
        this(new NotificacionesHttpClient());
    }

    public NotificacionesGUI(NotificacionesHttpClient cliente) {
        super("SESCAM - Notificaciones y recordatorios");
        this.cliente = Objects.requireNonNull(cliente);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1000, 500);
        setLocationRelativeTo(null);

        JPanel credenciales = new JPanel(new GridLayout(1, 4, 8, 8));
        credenciales.add(new JLabel("Usuario:"));
        credenciales.add(campoUsuario);
        credenciales.add(new JLabel("Contraseña:"));
        credenciales.add(campoClave);

        JPanel botones = new JPanel();
        botones.add(actualizar);
        botones.add(marcarLeida);

        JPanel superior = new JPanel(new BorderLayout(8, 8));
        superior.add(credenciales, BorderLayout.CENTER);
        superior.add(botones, BorderLayout.SOUTH);

        JPanel contenido = new JPanel(new BorderLayout(10, 10));
        contenido.setBorder(
                BorderFactory.createEmptyBorder(12, 12, 12, 12));
        contenido.add(superior, BorderLayout.NORTH);
        contenido.add(new JScrollPane(tabla), BorderLayout.CENTER);
        contenido.add(mensaje, BorderLayout.SOUTH);
        setContentPane(contenido);

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        actualizar.addActionListener(evento -> cargar(null));
        marcarLeida.addActionListener(evento -> marcarSeleccionada());

        // Evita mostrar avisos de una identidad anterior al cambiar de usuario.
        campoUsuario.getDocument().addDocumentListener(
                new javax.swing.event.DocumentListener() {

                    private void limpiar() {
                        modelo.setRowCount(0);
                        mensaje.setText("Pulsa Actualizar para consultar tus avisos.");
                    }

                    @Override
                    public void insertUpdate(
                            javax.swing.event.DocumentEvent evento) {
                        limpiar();
                    }

                    @Override
                    public void removeUpdate(
                            javax.swing.event.DocumentEvent evento) {
                        limpiar();
                    }

                    @Override
                    public void changedUpdate(
                            javax.swing.event.DocumentEvent evento) {
                        limpiar();
                    }
                });
    }

    private void marcarSeleccionada() {
        int fila = tabla.getSelectedRow();

        if (fila < 0) {
            mensaje.setText("Selecciona una notificación.");
            return;
        }

        try {
            int indice = tabla.convertRowIndexToModel(fila);
            UUID id = UUID.fromString(
                    modelo.getValueAt(indice, 0).toString());
            cargar(id);
        } catch (IllegalArgumentException e) {
            mensaje.setText("El identificador de la notificación no es válido.");
        }
    }

    private void cargar(UUID idParaMarcar) {
        String usuario = campoUsuario.getText().strip();
        char[] clave = campoClave.getPassword();

        if (usuario.isBlank() || clave.length == 0) {
            Arrays.fill(clave, '\0');
            mensaje.setText("Introduce usuario y contraseña.");
            return;
        }

        modelo.setRowCount(0);
        activarControles(false);
        mensaje.setText("Consultando el servidor...");

        new SwingWorker<List<Map<String, String>>, Void>() {

            @Override
            protected List<Map<String, String>> doInBackground()
                    throws Exception {
                try {
                    if (idParaMarcar != null) {
                        cliente.marcarLeida(idParaMarcar, usuario, clave);
                    }
                    return cliente.consultar(usuario, clave);
                } finally {
                    Arrays.fill(clave, '\0');
                }
            }

            @Override
            protected void done() {
                try {
                    List<Map<String, String>> avisos = get();

                    for (Map<String, String> aviso : avisos) {
                        modelo.addRow(new Object[]{
                                aviso.getOrDefault("id", ""),
                                aviso.getOrDefault("tipo", ""),
                                aviso.getOrDefault("asunto", ""),
                                aviso.getOrDefault("mensaje", ""),
                                aviso.getOrDefault("fecha", ""),
                                Boolean.parseBoolean(aviso.get("leida"))
                                        ? "Sí" : "No"
                        });
                    }

                    mensaje.setText(avisos.isEmpty()
                            ? "No tienes notificaciones disponibles."
                            : avisos.size() + " notificaciones disponibles.");

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mensaje.setText("Operación interrumpida.");

                } catch (ExecutionException e) {
                    String detalle = e.getCause().getMessage();
                    mensaje.setText(detalle == null
                            ? "No se pudo completar la operación."
                            : detalle);

                } finally {
                    activarControles(true);
                }
            }
        }.execute();
    }

    private void activarControles(boolean activos) {
        actualizar.setEnabled(activos);
        marcarLeida.setEnabled(activos);
        campoUsuario.setEnabled(activos);
        campoClave.setEnabled(activos);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(
                () -> new NotificacionesGUI().setVisible(true));
    }
}