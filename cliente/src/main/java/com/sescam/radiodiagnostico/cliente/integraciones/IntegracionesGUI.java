package com.sescam.radiodiagnostico.cliente.integraciones;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/**
 * Pantalla de configuración de integraciones (CDU22, RF20).
 */
public class IntegracionesGUI extends JFrame {

    private final JTextField txtUsuario = new JTextField(18);
    private final JPasswordField txtClave = new JPasswordField(18);

    private final JComboBox<String> cmbSistema = new JComboBox<>(
            new String[]{"SSO", "HCE", "ADMISION", "RIS_PACS"});

    private final JTextField txtUrl = new JTextField(35);
    private final JCheckBox chkActiva = new JCheckBox("Activa");

    private final JButton btnListar = new JButton("Listar");
    private final JButton btnConsultar = new JButton("Consultar");
    private final JButton btnGuardar = new JButton("Guardar");
    private final JButton btnEstado = new JButton("Aplicar estado");
    private final JButton btnComprobar =
            new JButton("Comprobar disponibilidad");
    private final JButton btnAuditoria = new JButton("Ver auditoría");
    private final JButton btnLimpiar = new JButton("Limpiar");

    private final DefaultTableModel modeloTabla = new DefaultTableModel(
            new Object[]{"Sistema", "Dirección", "Activa"}, 0) {

        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };

    private final JTable tabla = new JTable(modeloTabla);
    private final IntegracionesHttpClient clienteHttp;

    public IntegracionesGUI() {
        this(new IntegracionesHttpClient());
    }

    /**
     * Permite inyectar el cliente para las pruebas.
     */
    public IntegracionesGUI(IntegracionesHttpClient clienteHttp) {
        super("SESCAM - Configuración de integraciones");

        this.clienteHttp = Objects.requireNonNull(clienteHttp);

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        construirPantalla();
        registrarEventos();

        pack();
        setMinimumSize(new Dimension(950, 450));
        setLocationRelativeTo(null);
    }

    private void construirPantalla() {
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBorder(
                BorderFactory.createEmptyBorder(12, 12, 12, 12));

        GridBagConstraints restricciones = new GridBagConstraints();
        restricciones.insets = new Insets(5, 5, 5, 5);
        restricciones.anchor = GridBagConstraints.WEST;
        restricciones.fill = GridBagConstraints.HORIZONTAL;

        agregarCampo(formulario, restricciones, 0,
                "Usuario:", txtUsuario);
        agregarCampo(formulario, restricciones, 1,
                "Contraseña:", txtClave);
        agregarCampo(formulario, restricciones, 2,
                "Sistema:", cmbSistema);
        agregarCampo(formulario, restricciones, 3,
                "Dirección HTTP/HTTPS:", txtUrl);
        agregarCampo(formulario, restricciones, 4,
                "Estado:", chkActiva);

        JPanel botones = new JPanel(new GridLayout(0, 4, 6, 6));
        botones.setBorder(
                BorderFactory.createEmptyBorder(0, 12, 12, 12));

        botones.add(btnListar);
        botones.add(btnConsultar);
        botones.add(btnGuardar);
        botones.add(btnEstado);
        botones.add(btnComprobar);
        botones.add(btnAuditoria);
        botones.add(btnLimpiar);

        JPanel parteSuperior = new JPanel(new BorderLayout());
        parteSuperior.add(formulario, BorderLayout.CENTER);
        parteSuperior.add(botones, BorderLayout.SOUTH);

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);

        JLabel aviso = new JLabel(
                "La comprobación HTTP no verifica el protocolo "
                        + "ni la autenticación del sistema externo.");
        aviso.setBorder(
                BorderFactory.createEmptyBorder(8, 12, 8, 12));

        setLayout(new BorderLayout());
        add(parteSuperior, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(aviso, BorderLayout.SOUTH);
    }

    private static void agregarCampo(
            JPanel panel,
            GridBagConstraints restricciones,
            int fila,
            String etiqueta,
            JComponent campo) {

        restricciones.gridy = fila;
        restricciones.gridx = 0;
        restricciones.weightx = 0;
        panel.add(new JLabel(etiqueta), restricciones);

        restricciones.gridx = 1;
        restricciones.weightx = 1;
        panel.add(campo, restricciones);
    }

    private void registrarEventos() {
        btnListar.addActionListener(evento ->
                ejecutar(Accion.LISTAR));

        btnConsultar.addActionListener(evento ->
                ejecutar(Accion.CONSULTAR));

        btnGuardar.addActionListener(evento ->
                ejecutar(Accion.GUARDAR));

        btnEstado.addActionListener(evento ->
                ejecutar(Accion.ESTADO));

        btnComprobar.addActionListener(evento ->
                ejecutar(Accion.COMPROBAR));

        btnAuditoria.addActionListener(evento ->
                ejecutar(Accion.AUDITORIA));

        btnLimpiar.addActionListener(evento -> limpiar());

        tabla.getSelectionModel().addListSelectionListener(evento -> {
            if (evento.getValueIsAdjusting()) {
                return;
            }

            int fila = tabla.getSelectedRow();

            if (fila >= 0) {
                int filaModelo = tabla.convertRowIndexToModel(fila);

                cmbSistema.setSelectedItem(
                        modeloTabla.getValueAt(filaModelo, 0));

                txtUrl.setText(String.valueOf(
                        modeloTabla.getValueAt(filaModelo, 1)));

                chkActiva.setSelected(Boolean.parseBoolean(
                        String.valueOf(
                                modeloTabla.getValueAt(filaModelo, 2))));
            }
        });
    }

    private void ejecutar(Accion accion) {
        String usuario = txtUsuario.getText().strip();
        char[] clave = txtClave.getPassword();

        String sistema = (String) cmbSistema.getSelectedItem();
        String url = txtUrl.getText().strip();
        boolean activa = chkActiva.isSelected();

        try {
            if (usuario.isBlank() || usuario.contains(":")
                    || clave.length == 0) {
                mostrarError(
                        "Introduce un usuario y una contraseña válidos.");
                return;
            }

            if (accion == Accion.GUARDAR && url.isBlank()) {
                mostrarError("Introduce la dirección del servicio.");
                return;
            }

            clienteHttp.setCredenciales(usuario, clave);
        } catch (IllegalArgumentException e) {
            mostrarError(e.getMessage());
            return;
        } finally {
            Arrays.fill(clave, '\0');
            txtClave.setText("");
        }

        modeloTabla.setRowCount(0);
        cambiarDisponibilidad(false);

        SwingWorker<String, Void> tarea = new SwingWorker<>() {

            @Override
            protected String doInBackground() throws Exception {
                return switch (accion) {
                    case LISTAR -> clienteHttp.listar();
                    case CONSULTAR -> clienteHttp.consultar(sistema);
                    case GUARDAR ->
                            clienteHttp.guardar(sistema, url, activa);
                    case ESTADO ->
                            clienteHttp.cambiarEstado(sistema, activa);
                    case COMPROBAR ->
                            clienteHttp.comprobar(sistema);
                    case AUDITORIA ->
                            clienteHttp.consultarAuditoria();
                };
            }

            @Override
            protected void done() {
                try {
                    String respuesta = get();

                    if (accion == Accion.AUDITORIA) {
                        mostrarAuditoria(respuesta);
                    } else if (accion == Accion.COMPROBAR) {
                        mostrarComprobacion(respuesta);
                    } else {
                        cargarTabla(respuesta);

                        if (accion == Accion.GUARDAR) {
                            mostrarInfo("Configuración guardada.");
                        } else if (accion == Accion.ESTADO) {
                            mostrarInfo("Estado actualizado.");
                        } else if (modeloTabla.getRowCount() == 0) {
                            mostrarInfo(
                                    "No hay configuraciones registradas.");
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarError("La operación se ha interrumpido.");
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    String detalle = causa == null
                            ? null : causa.getMessage();

                    mostrarError(detalle == null || detalle.isBlank()
                            ? "No se ha podido comunicar con el servidor."
                            : detalle);
                } catch (IllegalArgumentException e) {
                    modeloTabla.setRowCount(0);
                    mostrarError(e.getMessage());
                } finally {
                    clienteHttp.limpiarCredenciales();
                    cambiarDisponibilidad(true);
                }
            }
        };

        tarea.execute();
    }

    private void cargarTabla(String respuesta) {
        List<Object[]> filas = new ArrayList<>();

        if (respuesta != null && !respuesta.isBlank()) {
            for (String linea : respuesta.lines().toList()) {
                if (linea.isBlank()) {
                    continue;
                }

                Map<String, String> datos =
                        IntegracionesHttpClient.parsearLinea(linea);

                String sistema = datos.get("sistema");
                String url = datos.get("url");
                String activa = datos.get("activa");

                if (!esSistemaValido(sistema)
                        || url == null || url.isBlank()
                        || !("true".equals(activa)
                                || "false".equals(activa))) {
                    throw new IllegalArgumentException(
                            "La respuesta del servidor no es válida.");
                }

                filas.add(new Object[]{
                        sistema, url, Boolean.parseBoolean(activa)});
            }
        }

        modeloTabla.setRowCount(0);

        for (Object[] fila : filas) {
            modeloTabla.addRow(fila);
        }
    }

    private static boolean esSistemaValido(String sistema) {
        return "SSO".equals(sistema)
                || "HCE".equals(sistema)
                || "ADMISION".equals(sistema)
                || "RIS_PACS".equals(sistema);
    }

    private void mostrarComprobacion(String respuesta) {
        Map<String, String> datos =
                IntegracionesHttpClient.parsearLinea(respuesta);

        String disponibleTexto = datos.get("disponible");
        String codigoTexto = datos.get("codigoHttp");
        String mensaje = datos.get("mensaje");

        if (!("true".equals(disponibleTexto)
                || "false".equals(disponibleTexto))
                || codigoTexto == null
                || mensaje == null || mensaje.isBlank()) {
            throw new IllegalArgumentException(
                    "La respuesta de comprobación no es válida.");
        }

        int codigo;

        try {
            codigo = Integer.parseInt(codigoTexto);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "El código HTTP recibido no es válido.");
        }

        if (codigo != 0 && (codigo < 100 || codigo > 599)) {
            throw new IllegalArgumentException(
                    "El código HTTP recibido no es válido.");
        }

        boolean disponible = Boolean.parseBoolean(disponibleTexto);
        boolean codigoCorrecto = codigo >= 200 && codigo < 300;

        if (disponible != codigoCorrecto) {
            throw new IllegalArgumentException(
                    "El resultado de comprobación es incoherente.");
        }

        String detalle = mensaje
                + (codigo == 0 ? "" : "\nCódigo HTTP: " + codigo)
                + "\n\nEsta comprobación no verifica el protocolo "
                + "ni la autenticación del sistema externo.";

        if (disponible) {
            mostrarInfo(detalle);
        } else {
            mostrarError(detalle);
        }
    }

    private void mostrarAuditoria(String respuesta) {
        StringBuilder contenido = new StringBuilder();

        if (respuesta != null && !respuesta.isBlank()) {
            for (String linea : respuesta.lines().toList()) {
                if (linea.isBlank()) {
                    continue;
                }

                String registro = IntegracionesHttpClient
                        .parsearLinea(linea).get("registro");

                if (registro == null) {
                    throw new IllegalArgumentException(
                            "La respuesta de auditoría no es válida.");
                }

                contenido.append(registro).append('\n');
            }
        }

        JTextArea texto = new JTextArea(
                contenido.length() == 0
                        ? "No hay registros de auditoría."
                        : contenido.toString(),
                16, 70);

        texto.setEditable(false);
        texto.setCaretPosition(0);

        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(texto),
                "Auditoría de integraciones",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void limpiar() {
        txtUsuario.setText("");
        txtClave.setText("");
        txtUrl.setText("");
        cmbSistema.setSelectedIndex(0);
        chkActiva.setSelected(false);
        modeloTabla.setRowCount(0);
        clienteHttp.limpiarCredenciales();
        txtUsuario.requestFocusInWindow();
    }

    private void cambiarDisponibilidad(boolean disponible) {
        txtUsuario.setEnabled(disponible);
        txtClave.setEnabled(disponible);
        cmbSistema.setEnabled(disponible);
        txtUrl.setEnabled(disponible);
        chkActiva.setEnabled(disponible);
        tabla.setEnabled(disponible);

        btnListar.setEnabled(disponible);
        btnConsultar.setEnabled(disponible);
        btnGuardar.setEnabled(disponible);
        btnEstado.setEnabled(disponible);
        btnComprobar.setEnabled(disponible);
        btnAuditoria.setEnabled(disponible);
        btnLimpiar.setEnabled(disponible);
    }

    protected void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(
                this, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }

    protected void mostrarInfo(String mensaje) {
        JOptionPane.showMessageDialog(
                this, mensaje, "Integraciones",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private enum Accion {
        LISTAR,
        CONSULTAR,
        GUARDAR,
        ESTADO,
        COMPROBAR,
        AUDITORIA
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() ->
                new IntegracionesGUI().setVisible(true));
    }
}