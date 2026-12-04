package com.sescam.radiodiagnostico.seguimientopaciente;

import java.util.List;

/**
 * Origen de los seguimientos de un paciente. La implementación real,
 * {@link ProveedorSeguimientosHttp}, consulta el servidor del CDU16 (RF07)
 * sin modificarlo.
 */
public interface ISeguimientosProveedor {

    /**
     * Devuelve los seguimientos prescritos al paciente.
     *
     * @throws IllegalStateException si el servidor de seguimientos no está
     *                               disponible o rechaza la consulta
     */
    List<SeguimientoPaciente> seguimientosDe(int idPaciente);
}
