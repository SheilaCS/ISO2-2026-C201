package com.sescam.radiodiagnostico.seguimientopaciente;

import java.util.Comparator;
import java.util.List;

import com.sescam.radiodiagnostico.historial.IVinculoPaciente;
import com.sescam.radiodiagnostico.seguimientopaciente.SeguimientoPacienteException.Codigo;

/**
 * Consulta de seguimientos por el paciente (CDU17, RF22).
 *
 * No guarda datos propios: obtiene los seguimientos del CDU16 a través de
 * {@link ISeguimientosProveedor}, y el paciente de cada usuario a través del
 * vínculo usuario-paciente que ya utilizan el CDU12 y el CDU18.
 */
public class SeguimientoPacienteServiceImpl implements ISeguimientoPacienteService {

    private final ISeguimientosProveedor proveedor;
    private final IVinculoPaciente vinculo;

    public SeguimientoPacienteServiceImpl(ISeguimientosProveedor proveedor,
            IVinculoPaciente vinculo) {
        if (proveedor == null || vinculo == null) {
            throw new IllegalArgumentException("El proveedor y el vínculo son obligatorios.");
        }
        this.proveedor = proveedor;
        this.vinculo = vinculo;
    }

    @Override
    public List<SeguimientoPaciente> misSeguimientos(String usuario) {
        int idPaciente = pacienteDe(usuario);
        try {
            return proveedor.seguimientosDe(idPaciente).stream()
                    .filter(s -> s.idPaciente() == idPaciente)
                    .sorted(Comparator.comparingInt(SeguimientoPaciente::id))
                    .toList();
        } catch (IllegalStateException e) {
            throw new SeguimientoPacienteException(Codigo.SERVICIO_NO_DISPONIBLE,
                    "El servidor de seguimientos no está disponible.");
        }
    }

    @Override
    public SeguimientoPaciente miSeguimiento(String usuario, int idSeguimiento) {
        if (idSeguimiento <= 0) {
            throw new SeguimientoPacienteException(Codigo.DATOS_INVALIDOS,
                    "El ID de seguimiento debe ser un entero mayor que 0.");
        }
        return misSeguimientos(usuario).stream()
                .filter(s -> s.id() == idSeguimiento)
                .findFirst()
                .orElseThrow(() -> new SeguimientoPacienteException(Codigo.NO_ENCONTRADO,
                        "No tiene ningún seguimiento con el ID " + idSeguimiento + "."));
    }

    /** Número de paciente del usuario, según el vínculo usuario-paciente. */
    private int pacienteDe(String usuario) {
        String id = vinculo.idPacienteDe(usuario).orElseThrow(() ->
                new SeguimientoPacienteException(Codigo.SIN_PACIENTE,
                        "Su usuario no está vinculado a ningún paciente."));
        try {
            int numero = Integer.parseInt(id.strip());
            if (numero > 0) {
                return numero;
            }
        } catch (NumberFormatException e) {
            // se trata abajo
        }
        throw new SeguimientoPacienteException(Codigo.SIN_PACIENTE,
                "Su usuario no está vinculado a un paciente válido.");
    }
}
