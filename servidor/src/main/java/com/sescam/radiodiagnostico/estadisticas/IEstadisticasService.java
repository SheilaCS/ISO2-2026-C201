package com.sescam.radiodiagnostico.estadisticas;

import java.time.LocalDate;

public interface IEstadisticasService {

    // Consulta individual del médico (IT19).
    EstadisticasMedico calcular(
            String autorizacion,
            LocalDate desde,
            LocalDate hasta);

    // Consulta global del administrador (IT21).
    default EstadisticasMedico calcularGlobales(
            String autorizacion,
            LocalDate desde,
            LocalDate hasta) {

        throw new IllegalStateException(
                "Estadísticas globales no disponibles");
    }
}