package com.sescam.radiodiagnostico.informesoperativos;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * Periodo de fechas de un informe operativo (CDU20, RF16).
 * Las dos fechas están incluidas.
 */
public record PeriodoInforme(LocalDate desde, LocalDate hasta) {

    /** Duración máxima de un periodo: un año. */
    public static final int MAXIMO_DIAS = 366;

    public PeriodoInforme {
        if (desde == null || hasta == null) {
            throw new IllegalArgumentException("Las fechas del periodo son obligatorias");
        }
        if (hasta.isBefore(desde)) {
            throw new IllegalArgumentException(
                    "La fecha final no puede ser anterior a la inicial");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) + 1 > MAXIMO_DIAS) {
            throw new IllegalArgumentException(
                    "El periodo no puede superar " + MAXIMO_DIAS + " días");
        }
    }

    /** Crea el periodo a partir de dos fechas con formato AAAA-MM-DD. */
    public static PeriodoInforme de(String desde, String hasta) {
        return new PeriodoInforme(leer(desde), leer(hasta));
    }

    public boolean contiene(LocalDate fecha) {
        return fecha != null && !fecha.isBefore(desde) && !fecha.isAfter(hasta);
    }

    private static LocalDate leer(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("Las fechas del periodo son obligatorias");
        }
        try {
            return LocalDate.parse(texto.strip());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Las fechas deben tener el formato AAAA-MM-DD");
        }
    }
}
