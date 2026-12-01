package com.sescam.radiodiagnostico.seguimientos;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Seguimientos guardados en memoria. Se pierden al reiniciar el servidor.
 */
public class RepositorioSeguimientosEnMemoria implements RepositorioSeguimientos {

    private final Map<Integer, Seguimiento> seguimientos = new ConcurrentSkipListMap<>();
    private final AtomicInteger contador = new AtomicInteger();

    @Override
    public int siguienteId() {
        return contador.incrementAndGet();
    }

    @Override
    public void guardar(Seguimiento seguimiento) {
        seguimientos.put(seguimiento.id(), seguimiento);
    }

    @Override
    public Optional<Seguimiento> buscar(int id) {
        return Optional.ofNullable(seguimientos.get(id));
    }

    @Override
    public List<Seguimiento> buscarPorPaciente(int idPaciente) {
        return seguimientos.values().stream()
                .filter(s -> s.idPaciente() == idPaciente)
                .toList();
    }
}
