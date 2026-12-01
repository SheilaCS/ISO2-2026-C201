package com.sescam.radiodiagnostico.seguimientos;

import com.sescam.radiodiagnostico.solicitudes.Prioridad;

/**
 * Crea en el CDU2 la solicitud de cada revisión de un seguimiento.
 * Esa solicitud es la necesidad de cita que después se cita con el CDU3.
 */
public interface IGeneradorSolicitudes {

    /**
     * Crea una solicitud de prueba en nombre del médico.
     *
     * @param autorizacion cabecera Authorization del médico, que se reenvía
     *                     al servidor de solicitudes
     * @return identificador de la solicitud creada
     * @throws SeguimientosException si el servidor de solicitudes la rechaza
     *                               o no está disponible
     */
    int generarSolicitud(String autorizacion, int idPaciente, String tipoPrueba,
            String indicacionClinica, String justificacion, Prioridad prioridad);
}
