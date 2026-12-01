package com.sescam.radiodiagnostico.seguimientos;

import java.util.List;

/**
 * Contrato del servicio de seguimientos periódicos (CDU16, RF07).
 *
 * Todas las operaciones lanzan {@link SeguimientosException} cuando se
 * rechazan, sin modificar los seguimientos guardados.
 */
public interface ISeguimientosService {

    /**
     * Prescribe un seguimiento y genera en el CDU2 la solicitud de cada
     * revisión. Si el servidor de solicitudes falla, el seguimiento se guarda
     * igualmente y las revisiones sin solicitud quedan pendientes.
     *
     * @param medico       usuario autenticado que prescribe
     * @param autorizacion credenciales del médico para el servidor de solicitudes
     */
    Seguimiento prescribir(String medico, String autorizacion, Prescripcion datos);

    Seguimiento consultar(int id);

    List<Seguimiento> listarPorPaciente(int idPaciente);

    /**
     * Vuelve a intentar generar las solicitudes de las revisiones pendientes.
     * Solo puede hacerlo el médico que prescribió el seguimiento.
     */
    Seguimiento generarPendientes(String medico, String autorizacion, int id);
}
