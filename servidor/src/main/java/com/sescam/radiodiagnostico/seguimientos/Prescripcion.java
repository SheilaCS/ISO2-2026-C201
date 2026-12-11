package com.sescam.radiodiagnostico.seguimientos;

/**
 * Datos de una prescripción tal y como llegan del formulario (CDU16, RF07).
 * El servicio los valida y los convierte a sus tipos.
 *
 * @param idPaciente           identificador del paciente
 * @param tipoPrueba           prueba que se repite en cada revisión
 * @param indicacionClinica    motivo clínico del seguimiento
 * @param prioridad            URGENTE, PREFERENTE u ORDINARIO
 * @param fechaPrimeraRevision fecha de la primera revisión (AAAA-MM-DD)
 * @param mesesEntreRevisiones periodicidad, en meses
 * @param numeroRevisiones     número total de revisiones
 */
public record Prescripcion(
        String idPaciente,
        String tipoPrueba,
        String indicacionClinica,
        String prioridad,
        String fechaPrimeraRevision,
        String mesesEntreRevisiones,
        String numeroRevisiones) {
}
