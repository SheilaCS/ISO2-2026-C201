package com.sescam.radiodiagnostico.realizacion;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class RealizacionServiceImplPairwiseTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource(value = {
            "R1 | 0 | ' Prueba completada ' | ''                         | REALIZADA",
            "R2 | 0 | ''                    | ' Paciente con molestias ' | REALIZADA_CON_INCIDENCIA",
            "R3 | 0 | ' Prueba completada ' | ' Paciente con molestias ' | REALIZADA_CON_INCIDENCIA",
            "R4 | 1 | ' Prueba completada ' | ''                         | REALIZADA",
            "R5 | 1 | ''                    | ' Paciente con molestias ' | REALIZADA_CON_INCIDENCIA"
    }, delimiter = '|')
    void registraRealizacionConCombinacionesValidas(
            String caso,
            int diasAntes,
            String observaciones,
            String incidencia,
            String estadoEsperado) {

        int idCita = 10;
        int idSolicitud = 5;
        var servicio = new RealizacionServiceImpl(cita -> cita == idCita);
        LocalDate fecha = LocalDate.now().minusDays(diasAntes);

        RealizacionPrueba registro = servicio.registrarRealizacion(
                idCita, idSolicitud, fecha, observaciones, incidencia);

        assertAll(
                () -> assertNotNull(registro.id()),
                () -> assertEquals(idCita, registro.idCita()),
                () -> assertEquals(idSolicitud, registro.idSolicitud()),
                () -> assertEquals(fecha, registro.fechaRealizacion()),
                () -> assertEquals(observaciones.trim(), registro.observaciones()),
                () -> assertEquals(incidencia.trim(), registro.incidencia()),
                () -> assertEquals(estadoEsperado, registro.estado()),
                () -> assertEquals(registro, servicio.consultarPorCita(idCita).orElseThrow()),
                () -> assertEquals(List.of(registro), servicio.listarRealizaciones())
        );
    }
}