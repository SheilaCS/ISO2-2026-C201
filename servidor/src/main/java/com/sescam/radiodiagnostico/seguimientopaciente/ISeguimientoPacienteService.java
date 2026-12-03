package com.sescam.radiodiagnostico.seguimientopaciente;

import java.util.List;

/**
 * Contrato del servicio de consulta de seguimientos por el paciente
 * (CDU17, RF22).
 *
 * El paciente se identifica por su usuario autenticado, nunca por un
 * identificador enviado por el cliente. Las operaciones lanzan
 * {@link SeguimientoPacienteException} cuando se rechazan.
 */
public interface ISeguimientoPacienteService {

    /** Seguimientos del paciente vinculado al usuario. */
    List<SeguimientoPaciente> misSeguimientos(String usuario);

    /**
     * Un seguimiento concreto del paciente vinculado al usuario. Si el
     * seguimiento existe pero es de otro paciente, se responde como si no
     * existiera.
     */
    SeguimientoPaciente miSeguimiento(String usuario, int idSeguimiento);
}
