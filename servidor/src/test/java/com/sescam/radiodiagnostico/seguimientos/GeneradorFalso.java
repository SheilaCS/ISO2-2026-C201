package com.sescam.radiodiagnostico.seguimientos;

import java.util.ArrayList;
import java.util.List;

import com.sescam.radiodiagnostico.seguimientos.SeguimientosException.Codigo;
import com.sescam.radiodiagnostico.solicitudes.Prioridad;

/**
 * Doble del generador de solicitudes para probar el servicio sin el CDU2.
 * Registra cada llamada y puede simular que el servidor de solicitudes falla.
 */
class GeneradorFalso implements IGeneradorSolicitudes {

    /** Datos recibidos en una llamada. */
    record Llamada(String autorizacion, int idPaciente, String tipoPrueba,
            String indicacionClinica, String justificacion, Prioridad prioridad) {
    }

    final List<Llamada> llamadas = new ArrayList<>();
    private int siguienteId = 1;
    private int llamadasCorrectasRestantes = Integer.MAX_VALUE;
    private Codigo codigoFallo = Codigo.SERVICIO_NO_DISPONIBLE;

    /** A partir de ahora todas las llamadas fallan con ese código. */
    void fallar(Codigo codigo) {
        fallarTras(0, codigo);
    }

    /** Las siguientes {@code correctas} llamadas funcionan y después fallan. */
    void fallarTras(int correctas, Codigo codigo) {
        llamadasCorrectasRestantes = correctas;
        codigoFallo = codigo;
    }

    void recuperar() {
        llamadasCorrectasRestantes = Integer.MAX_VALUE;
    }

    @Override
    public int generarSolicitud(String autorizacion, int idPaciente, String tipoPrueba,
            String indicacionClinica, String justificacion, Prioridad prioridad) {
        llamadas.add(new Llamada(autorizacion, idPaciente, tipoPrueba, indicacionClinica,
                justificacion, prioridad));
        if (llamadasCorrectasRestantes <= 0) {
            throw new SeguimientosException(codigoFallo, "Fallo simulado: " + codigoFallo);
        }
        llamadasCorrectasRestantes--;
        return siguienteId++;
    }
}
