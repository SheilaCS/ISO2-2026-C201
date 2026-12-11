package com.sescam.radiodiagnostico.seguimientopaciente;

import java.util.ArrayList;
import java.util.List;

/**
 * Proveedor de seguimientos en memoria, para las pruebas y para ejecutar el
 * CDU17 sin el servidor del CDU16.
 */
public class ProveedorSeguimientosEnMemoria implements ISeguimientosProveedor {

    private final List<SeguimientoPaciente> seguimientos = new ArrayList<>();

    public synchronized void anadir(SeguimientoPaciente seguimiento) {
        seguimientos.add(seguimiento);
    }

    @Override
    public synchronized List<SeguimientoPaciente> seguimientosDe(int idPaciente) {
        return seguimientos.stream()
                .filter(s -> s.idPaciente() == idPaciente)
                .toList();
    }
}
