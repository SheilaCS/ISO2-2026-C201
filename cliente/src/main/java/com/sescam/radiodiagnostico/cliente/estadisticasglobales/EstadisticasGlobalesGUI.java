package com.sescam.radiodiagnostico.cliente.estadisticasglobales;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import java.awt.*;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Consumer;

public class EstadisticasGlobalesGUI extends JFrame {

    private final JTextField campoUsuario;
    private final JPasswordField campoContrasena;

    private final JTextField campoDesde;
    private final JTextField campoHasta;

    private final JTextArea areaInforme;

    private final JButton botonGenerar;
    private final JButton botonLimpiar;

    private final JLabel etiquetaEstado;

    private final EstadisticasGlobalesHttpClient cliente;
    private final Consumer<String> errores;

    public EstadisticasGlobalesGUI() {

        this(new EstadisticasGlobalesHttpClient(), null);
    }

    // Constructor que permite utilizar un servidor de pruebas.
    EstadisticasGlobalesGUI(
            EstadisticasGlobalesHttpClient cliente,
            Consumer<String> errores) {

        this.cliente = Objects.requireNonNull(cliente);

        this.errores = errores == null
                ? this::mostrarDialogo : errores;

        setTitle("SESCAM - Estadísticas globales");

        setSize(900, 750);

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        setLocationRelativeTo(null);

        setLayout(new BorderLayout(10, 10));

        // Cabecera de la aplicación.

        JPanel cabecera = new JPanel(new BorderLayout());

        cabecera.setBackground(new Color(0, 100, 85));

        cabecera.setBorder(
                new EmptyBorder(20, 20, 20, 20));

        JLabel titulo = new JLabel(
                "Gestión de estadísticas globales");

        titulo.setForeground(Color.WHITE);

        titulo.setFont(
                new Font("Arial", Font.BOLD, 24));

        JLabel subtitulo = new JLabel(
                "SESCAM - Sistema de Radiodiagnóstico");

        subtitulo.setForeground(Color.WHITE);

        cabecera.add(titulo, BorderLayout.NORTH);

        cabecera.add(subtitulo, BorderLayout.SOUTH);

        add(cabecera, BorderLayout.NORTH);

        // Panel principal.

        JPanel panelPrincipal =
                new JPanel(new BorderLayout(10, 10));

        panelPrincipal.setBorder(
                new EmptyBorder(10, 20, 10, 20));

        // Formulario de datos.

        JPanel formulario =
                new JPanel(new GridLayout(4, 2, 10, 10));

        formulario.setBorder(
                BorderFactory.createTitledBorder(
                        "Datos de consulta"));

        campoUsuario = new JTextField();

        campoContrasena = new JPasswordField();

        campoDesde = new JTextField(
                LocalDate.now().withDayOfYear(1).toString());

        campoHasta = new JTextField(
                LocalDate.now().toString());

        formulario.add(new JLabel("Usuario:"));
        formulario.add(campoUsuario);

        formulario.add(new JLabel("Contraseña:"));
        formulario.add(campoContrasena);

        formulario.add(new JLabel("Fecha desde (AAAA-MM-DD):"));
        formulario.add(campoDesde);

        formulario.add(new JLabel("Fecha hasta (AAAA-MM-DD):"));
        formulario.add(campoHasta);

        // Botones.

        JPanel botones =
                new JPanel(new FlowLayout(FlowLayout.CENTER));

        botonGenerar = new JButton("Generar informe");

        botonGenerar.setBackground(new Color(0, 100, 85));

        botonGenerar.setForeground(Color.WHITE);

        botonGenerar.setFocusPainted(false);

        botonLimpiar = new JButton("Limpiar");

        botones.add(botonGenerar);
        botones.add(botonLimpiar);

        JPanel panelSuperior =
                new JPanel(new BorderLayout(10, 10));

        panelSuperior.add(formulario, BorderLayout.CENTER);

        panelSuperior.add(botones, BorderLayout.SOUTH);

        panelPrincipal.add(
                panelSuperior, BorderLayout.NORTH);

        // Área de resultados.

        areaInforme = new JTextArea();

        areaInforme.setEditable(false);

        areaInforme.setFont(
                new Font("Monospaced", Font.PLAIN, 14));

        areaInforme.setBackground(
                new Color(248, 249, 250));

        areaInforme.setBorder(
                new EmptyBorder(10, 10, 10, 10));

        JScrollPane desplazamiento =
                new JScrollPane(areaInforme);

        desplazamiento.setBorder(
                BorderFactory.createTitledBorder(
                        "Informe global"));

        panelPrincipal.add(
                desplazamiento, BorderLayout.CENTER);

        // Estado de la consulta.

        etiquetaEstado = new JLabel(
                "Introduzca los datos para generar un informe.");

        panelPrincipal.add(
                etiquetaEstado, BorderLayout.SOUTH);

        add(panelPrincipal, BorderLayout.CENTER);

        // Eventos de los botones.

        botonGenerar.addActionListener(
                e -> generarInforme());

        botonLimpiar.addActionListener(
                e -> limpiar());
    }

    private void generarInforme() {

        String usuario = campoUsuario.getText().strip();

        char[] clave = campoContrasena.getPassword();

        String contrasena = new String(clave);

        Arrays.fill(clave, '\0');

        String desde = campoDesde.getText().strip();

        String hasta = campoHasta.getText().strip();

        // Validar las credenciales.

        if (!ValidacionesEstadisticasGlobales
                .textoValido(usuario)
                || !ValidacionesEstadisticasGlobales
                .textoValido(contrasena)) {

            mostrarError(
                    "Debe introducir el usuario y la contraseña.");

            return;
        }

        // Validar las fechas.

        if (!ValidacionesEstadisticasGlobales
                .periodoValido(desde, hasta)) {

            mostrarError(
                    "Introduzca un periodo de fechas válido.");

            return;
        }

        // Vaciar la contraseña por seguridad.

        campoContrasena.setText("");

        // Desactivar los botones durante la consulta.

        botonGenerar.setEnabled(false);

        botonLimpiar.setEnabled(false);

        areaInforme.setText("");

        etiquetaEstado.setText("Generando informe...");

        // Ejecutar la consulta sin bloquear la interfaz.

        SwingWorker<EstadisticasGlobalesHttpClient.Respuesta, Void>
                trabajador = new SwingWorker<>() {

            @Override
            protected EstadisticasGlobalesHttpClient.Respuesta
                    doInBackground() throws Exception {

                return cliente.generarReporte(
                        usuario,
                        contrasena,
                        desde,
                        hasta);
            }

            @Override
            protected void done() {

                try {

                    EstadisticasGlobalesHttpClient.Respuesta
                            respuesta = get();

                    if (respuesta.codigo() == 200) {

                        areaInforme.setText(respuesta.texto());

                        areaInforme.setCaretPosition(0);

                        etiquetaEstado.setText(
                                "Informe generado correctamente.");

                    } else {

                        mostrarError(respuesta.texto());

                        etiquetaEstado.setText(
                                "No se ha podido generar el informe.");
                    }

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();

                    mostrarError("Consulta interrumpida.");

                    etiquetaEstado.setText(
                            "Consulta interrumpida.");

                } catch (Exception e) {

                    mostrarError(
                            "No se ha podido conectar con el servidor.");

                    etiquetaEstado.setText(
                            "Error de conexión.");

                } finally {

                    // Reactivar los botones al terminar.

                    botonGenerar.setEnabled(true);

                    botonLimpiar.setEnabled(true);
                }
            }
        };

        trabajador.execute();
    }

    private void limpiar() {

        campoUsuario.setText("");

        campoContrasena.setText("");

        campoDesde.setText("");

        campoHasta.setText("");

        areaInforme.setText("");

        etiquetaEstado.setText(
                "Introduzca los datos para generar un informe.");
    }

    // Permite comprobar los errores sin bloquear los tests.

    private void mostrarError(String mensaje) {

        errores.accept(mensaje);
    }

    // Mostrar el diálogo de error al usuario real.

    private void mostrarDialogo(String mensaje) {

        JOptionPane.showMessageDialog(
                this,
                mensaje,
                "Error",
                JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            EstadisticasGlobalesGUI ventana =
                    new EstadisticasGlobalesGUI();

            ventana.setVisible(true);
        });
    }
}