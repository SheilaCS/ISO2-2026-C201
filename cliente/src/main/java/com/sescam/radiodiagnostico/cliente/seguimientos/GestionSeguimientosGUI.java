package com.sescam.radiodiagnostico.cliente.seguimientos;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;

import com.sescam.radiodiagnostico.cliente.seguimientos.SeguimientosHttpClient.DatosPrescripcion;
import com.sescam.radiodiagnostico.cliente.seguimientos.SeguimientosHttpClient.Respuesta;
import com.sescam.radiodiagnostico.solicitudes.Prioridad;

/**
 * Pantalla del médico para prescribir y consultar seguimientos periódicos
 * (CDU16, RF07).
 */
public class GestionSeguimientosGUI extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient SeguimientosHttpClient cliente;

    private final JTextField campoUsuario = nombrar(new JTextField(), "usuario");
    private final JPasswordField campoClave = nombrar(new JPasswordField(), "clave");
    private final JTextField campoPaciente = nombrar(new JTextField(), "idPaciente");
    private final JTextField campoTipo = nombrar(new JTextField(), "tipoPrueba");
    private final JTextField campoIndicacion = nombrar(new JTextField(), "indicacionClinica");
    private final JComboBox<Prioridad> campoPrioridad =
            nombrar(new JComboBox<>(Prioridad.values()), "prioridad");
    private final JTextField campoPrimeraRevision = nombrar(
            new JTextField(LocalDate.now().plusMonths(1).toString()), "fechaPrimeraRevision");
    private final JSpinner campoMeses =
            nombrar(new JSpinner(new SpinnerNumberModel(6, 1, 24, 1)), "meses");
    private final JSpinner campoRevisiones =
            nombrar(new JSpinner(new SpinnerNumberModel(4, 1, 12, 1)), "revisiones");
    private final JTextField campoSeguimiento = nombrar(new JTextField(), "idSeguimiento");
    private final JTextArea resultado = nombrar(new JTextArea(14, 60), "resultado");

    @FunctionalInterface
    interface Operacion {
        Respuesta ejecutar() throws IOException, InterruptedException;
    }

    public GestionSeguimientosGUI() {
        this(new SeguimientosHttpClient());
    }

    GestionSeguimientosGUI(SeguimientosHttpClient cliente) {
        super("SESCAM - Seguimientos periódicos");
        this.cliente = cliente;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JPanel credenciales = new JPanel(new GridLayout(1, 4, 8, 8));
        credenciales.setBorder(BorderFactory.createTitledBorder("Médico"));
        credenciales.add(new JLabel("Usuario:"));
        credenciales.add(campoUsuario);
        credenciales.add(new JLabel("Contraseña:"));
        credenciales.add(campoClave);

        JPanel prescripcion = new JPanel(new GridLayout(8, 2, 8, 8));
        prescripcion.setBorder(BorderFactory.createTitledBorder("Prescribir seguimiento"));
        prescripcion.add(new JLabel("ID paciente:"));
        prescripcion.add(campoPaciente);
        prescripcion.add(new JLabel("Tipo de prueba:"));
        prescripcion.add(campoTipo);
        prescripcion.add(new JLabel("Indicación clínica:"));
        prescripcion.add(campoIndicacion);
        prescripcion.add(new JLabel("Prioridad:"));
        prescripcion.add(campoPrioridad);
        prescripcion.add(new JLabel("Primera revisión (AAAA-MM-DD):"));
        prescripcion.add(campoPrimeraRevision);
        prescripcion.add(new JLabel("Meses entre revisiones:"));
        prescripcion.add(campoMeses);
        prescripcion.add(new JLabel("Número de revisiones:"));
        prescripcion.add(campoRevisiones);
        prescripcion.add(new JLabel());
        prescripcion.add(boton("Prescribir seguimiento", this::prescribir));

        JPanel consulta = new JPanel(new GridLayout(4, 2, 8, 8));
        consulta.setBorder(BorderFactory.createTitledBorder("Consultar seguimientos"));
        consulta.add(new JLabel("ID seguimiento:"));
        consulta.add(campoSeguimiento);
        consulta.add(boton("Consultar seguimiento", this::consultar));
        consulta.add(boton("Generar solicitudes pendientes", this::generarPendientes));
        consulta.add(new JLabel("Usa el ID paciente de la izquierda:"));
        consulta.add(boton("Seguimientos del paciente", this::listarPorPaciente));

        JPanel centro = new JPanel(new GridLayout(1, 2, 10, 10));
        centro.add(prescripcion);
        centro.add(consulta);

        resultado.setEditable(false);
        resultado.setText("Introduce tus credenciales de médico.");

        add(credenciales, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
        add(new JScrollPane(resultado), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
    }

    private static <T extends JComponent> T nombrar(T componente, String nombre) {
        componente.setName(nombre);
        return componente;
    }

    private static JButton boton(String texto, Runnable accion) {
        JButton boton = new JButton(texto);
        boton.addActionListener(evento -> accion.run());
        return boton;
    }

    private void prescribir() {
        if (!comprobarPaciente()) {
            return;
        }
        if (!ValidacionesSeguimientos.textoObligatorio(
                campoTipo.getText(), ValidacionesSeguimientos.MAX_TIPO_PRUEBA)) {
            resultado.setText("Debes indicar el tipo de prueba (máximo "
                    + ValidacionesSeguimientos.MAX_TIPO_PRUEBA + " caracteres).");
            return;
        }
        if (!ValidacionesSeguimientos.textoObligatorio(
                campoIndicacion.getText(), ValidacionesSeguimientos.MAX_INDICACION)) {
            resultado.setText("Debes indicar la indicación clínica (máximo "
                    + ValidacionesSeguimientos.MAX_INDICACION + " caracteres).");
            return;
        }
        if (!ValidacionesSeguimientos.fechaValida(campoPrimeraRevision.getText())) {
            resultado.setText("La fecha de la primera revisión debe tener el formato AAAA-MM-DD.");
            return;
        }
        DatosPrescripcion datos = new DatosPrescripcion(
                campoPaciente.getText(),
                campoTipo.getText(),
                campoIndicacion.getText(),
                ((Prioridad) campoPrioridad.getSelectedItem()).name(),
                campoPrimeraRevision.getText(),
                (Integer) campoMeses.getValue(),
                (Integer) campoRevisiones.getValue());
        ejecutar(() -> cliente.prescribir(datos));
    }

    private void consultar() {
        if (comprobarSeguimiento()) {
            String id = campoSeguimiento.getText();
            ejecutar(() -> cliente.consultar(id));
        }
    }

    private void generarPendientes() {
        if (comprobarSeguimiento()) {
            String id = campoSeguimiento.getText();
            ejecutar(() -> cliente.generarPendientes(id));
        }
    }

    private void listarPorPaciente() {
        if (comprobarPaciente()) {
            String id = campoPaciente.getText();
            ejecutar(() -> cliente.listarPorPaciente(id));
        }
    }

    private boolean comprobarPaciente() {
        if (!ValidacionesSeguimientos.idValido(campoPaciente.getText())) {
            resultado.setText("El ID de paciente debe ser un número entero mayor que 0.");
            return false;
        }
        return true;
    }

    private boolean comprobarSeguimiento() {
        if (!ValidacionesSeguimientos.idValido(campoSeguimiento.getText())) {
            resultado.setText("El ID de seguimiento debe ser un número entero mayor que 0.");
            return false;
        }
        return true;
    }

    private void ejecutar(Operacion operacion) {
        char[] clave = campoClave.getPassword();
        try {
            if (!ValidacionesSeguimientos.credencialesCompletas(campoUsuario.getText(), clave)) {
                resultado.setText("Debes introducir usuario y contraseña.");
                return;
            }
            cliente.setCredenciales(campoUsuario.getText().strip(), new String(clave));

            Respuesta respuesta = operacion.ejecutar();
            resultado.setText(respuesta.correcta()
                    ? respuesta.texto()
                    : "Error " + respuesta.codigo() + ": " + respuesta.texto());
            resultado.setCaretPosition(0);
        } catch (IOException e) {
            resultado.setText(
                    "No se puede conectar con el servidor de seguimientos (puerto 8095).");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            resultado.setText("La operación se ha interrumpido.");
        } finally {
            Arrays.fill(clave, '\0');
            cliente.setCredenciales("", "");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GestionSeguimientosGUI().setVisible(true));
    }
}
