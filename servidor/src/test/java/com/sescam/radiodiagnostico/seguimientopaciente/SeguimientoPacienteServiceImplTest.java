package com.sescam.radiodiagnostico.seguimientopaciente;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import com.sescam.radiodiagnostico.historial.IVinculoPaciente;

class SeguimientoPacienteServiceImplTest {

    private static class VinculoStub
            implements IVinculoPaciente {

        private Optional<String> valor;

        VinculoStub(
                Optional<String> valor) {

            this.valor = valor;
        }

        @Override
        public Optional<String> idPacienteDe(
                String usuario) {

            return valor;
        }
    }

    private static class ProveedorStub
            implements ISeguimientosProveedor {

        private List<SeguimientoPaciente> seguimientos;

        private boolean error;

        ProveedorStub(
                List<SeguimientoPaciente> seguimientos) {

            this.seguimientos = seguimientos;
        }

        @Override
        public List<SeguimientoPaciente> seguimientosDe(
                int idPaciente) {

            if (error) {
                throw new IllegalStateException(
                        "error");
            }

            return seguimientos;
        }
    }

    private SeguimientoPaciente seguimiento(
            int id,
            int paciente) {

        return new SeguimientoPaciente(
                id,
                paciente,
                "medico",
                "RX",
                "control",
                "NORMAL",
                6,
                LocalDate.now(),
                List.of());
    }

    @Test
    void constructorProveedorNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new SeguimientoPacienteServiceImpl(
                        null,
                        new VinculoStub(
                                Optional.of("1"))));
    }

    @Test
    void constructorVinculoNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new SeguimientoPacienteServiceImpl(
                        new ProveedorStub(
                                List.of()),
                        null));
    }

    @Test
    void pacienteSinVinculo() {

        SeguimientoPacienteServiceImpl servicio =
                new SeguimientoPacienteServiceImpl(
                        new ProveedorStub(
                                List.of()),
                        new VinculoStub(
                                Optional.empty()));

        SeguimientoPacienteException ex =
                assertThrows(
                        SeguimientoPacienteException.class,
                        () -> servicio.misSeguimientos(
                                "paciente"));

        assertEquals(
                SeguimientoPacienteException.Codigo.SIN_PACIENTE,
                ex.getCodigo());
    }

    @Test
    void pacienteNoNumerico() {

        SeguimientoPacienteServiceImpl servicio =
                new SeguimientoPacienteServiceImpl(
                        new ProveedorStub(
                                List.of()),
                        new VinculoStub(
                                Optional.of("abc")));

        SeguimientoPacienteException ex =
                assertThrows(
                        SeguimientoPacienteException.class,
                        () -> servicio.misSeguimientos(
                                "paciente"));

        assertEquals(
                SeguimientoPacienteException.Codigo.SIN_PACIENTE,
                ex.getCodigo());
    }

    @Test
    void pacienteCero() {

        SeguimientoPacienteServiceImpl servicio =
                new SeguimientoPacienteServiceImpl(
                        new ProveedorStub(
                                List.of()),
                        new VinculoStub(
                                Optional.of("0")));

        SeguimientoPacienteException ex =
                assertThrows(
                        SeguimientoPacienteException.class,
                        () -> servicio.misSeguimientos(
                                "paciente"));

        assertEquals(
                SeguimientoPacienteException.Codigo.SIN_PACIENTE,
                ex.getCodigo());
    }

    @Test
    void misSeguimientosVacio() {

        SeguimientoPacienteServiceImpl servicio =
                new SeguimientoPacienteServiceImpl(
                        new ProveedorStub(
                                List.of()),
                        new VinculoStub(
                                Optional.of("1")));

        assertEquals(
                0,
                servicio.misSeguimientos(
                        "paciente")
                        .size());
    }

    @Test
    void misSeguimientosCorrecto() {

        SeguimientoPacienteServiceImpl servicio =
                new SeguimientoPacienteServiceImpl(
                        new ProveedorStub(
                                List.of(
                                        seguimiento(
                                                1,
                                                1))),
                        new VinculoStub(
                                Optional.of("1")));

        assertEquals(
                1,
                servicio.misSeguimientos(
                        "paciente")
                        .size());
    }

    @Test
    void filtraSeguimientosOtroPaciente() {

        SeguimientoPacienteServiceImpl servicio =
                new SeguimientoPacienteServiceImpl(
                        new ProveedorStub(
                                List.of(
                                        seguimiento(
                                                1,
                                                1),
                                        seguimiento(
                                                2,
                                                2))),
                        new VinculoStub(
                                Optional.of("1")));

        assertEquals(
                1,
                servicio.misSeguimientos(
                        "paciente")
                        .size());
    }

    @Test
    void ordenaSeguimientos() {

        SeguimientoPacienteServiceImpl servicio =
                new SeguimientoPacienteServiceImpl(
                        new ProveedorStub(
                                List.of(
                                        seguimiento(
                                                3,
                                                1),
                                        seguimiento(
                                                1,
                                                1),
                                        seguimiento(
                                                2,
                                                1))),
                        new VinculoStub(
                                Optional.of("1")));

        List<SeguimientoPaciente> lista =
                servicio.misSeguimientos(
                        "paciente");

        assertEquals(
                1,
                lista.get(0).id());

        assertEquals(
                2,
                lista.get(1).id());

        assertEquals(
                3,
                lista.get(2).id());
    }

    @Test
    void servicioNoDisponible() {

        ProveedorStub proveedor =
                new ProveedorStub(
                        List.of());

        proveedor.error = true;

        SeguimientoPacienteServiceImpl servicio =
                new SeguimientoPacienteServiceImpl(
                        proveedor,
                        new VinculoStub(
                                Optional.of("1")));

        SeguimientoPacienteException ex =
                assertThrows(
                        SeguimientoPacienteException.class,
                        () -> servicio.misSeguimientos(
                                "paciente"));

        assertEquals(
                SeguimientoPacienteException.Codigo.SERVICIO_NO_DISPONIBLE,
                ex.getCodigo());
    }

    @Test
    void seguimientoExistente() {

        SeguimientoPaciente seguimiento =
                seguimiento(
                        7,
                        1);

        SeguimientoPacienteServiceImpl servicio =
                new SeguimientoPacienteServiceImpl(
                        new ProveedorStub(
                                List.of(
                                        seguimiento)),
                        new VinculoStub(
                                Optional.of("1")));

        assertDoesNotThrow(
                () -> servicio.miSeguimiento(
                        "paciente",
                        7));
    }

    @Test
    void seguimientoNoExiste() {

        SeguimientoPacienteServiceImpl servicio =
                new SeguimientoPacienteServiceImpl(
                        new ProveedorStub(
                                List.of()),
                        new VinculoStub(
                                Optional.of("1")));

        SeguimientoPacienteException ex =
                assertThrows(
                        SeguimientoPacienteException.class,
                        () -> servicio.miSeguimiento(
                                "paciente",
                                999));

        assertEquals(
                SeguimientoPacienteException.Codigo.NO_ENCONTRADO,
                ex.getCodigo());
    }

    @Test
    void seguimientoIdCero() {

        SeguimientoPacienteServiceImpl servicio =
                new SeguimientoPacienteServiceImpl(
                        new ProveedorStub(
                                List.of()),
                        new VinculoStub(
                                Optional.of("1")));

        SeguimientoPacienteException ex =
                assertThrows(
                        SeguimientoPacienteException.class,
                        () -> servicio.miSeguimiento(
                                "paciente",
                                0));

        assertEquals(
                SeguimientoPacienteException.Codigo.DATOS_INVALIDOS,
                ex.getCodigo());
    }

    @Test
    void seguimientoIdNegativo() {

        SeguimientoPacienteServiceImpl servicio =
                new SeguimientoPacienteServiceImpl(
                        new ProveedorStub(
                                List.of()),
                        new VinculoStub(
                                Optional.of("1")));

        SeguimientoPacienteException ex =
                assertThrows(
                        SeguimientoPacienteException.class,
                        () -> servicio.miSeguimiento(
                                "paciente",
                                -1));

        assertEquals(
                SeguimientoPacienteException.Codigo.DATOS_INVALIDOS,
                ex.getCodigo());
    }

    @Test
void seguimientoExistenteIdMinimo() {

    SeguimientoPaciente seguimiento =
            seguimiento(
                    1,
                    1);

    SeguimientoPacienteServiceImpl servicio =
            new SeguimientoPacienteServiceImpl(
                    new ProveedorStub(
                            List.of(
                                    seguimiento)),
                    new VinculoStub(
                            Optional.of("1")));

    assertDoesNotThrow(
            () -> servicio.miSeguimiento(
                    "paciente",
                    1));
}
}