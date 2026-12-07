package com.sescam.radiodiagnostico.estadisticasglobales;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CDU21 · Servidor · Combinaciones válidas (pairwise)")
class EstadisticasGlobalesServiceImplPairwiseTest {

    private static final LocalDate DESDE =
            LocalDate.of(2026, 12, 1);

    private void comprobar(
            boolean variosDias,
            boolean citas,
            boolean auditoria,
            boolean pendientes) {

        LocalDate hasta;

        if (variosDias) {
            hasta = DESDE.plusDays(5);
        } else {
            hasta = DESDE;
        }

        IFuentesEstadisticasGlobales fuentes =
                new IFuentesEstadisticasGlobales() {

            @Override
            public boolean esAdministrador(String auth) {
                return true;
            }

            @Override
            public EstadisticasMedicas obtenerEstadisticasMedicas(
                    String auth, LocalDate d, LocalDate h) {

                return new EstadisticasMedicas(10, 8, 2);
            }

            @Override
            public Ocupacion obtenerOcupacion(
                    String auth, LocalDate d, LocalDate h) {

                return new Ocupacion(
                        20, 15, 75.0,
                        "MEDICOS_INDICADOS",
                        "COINCIDENCIA_HORARIA");
            }

            @Override
            public Cancelaciones obtenerCancelaciones(
                    String auth, LocalDate d, LocalDate h) {

                if (citas) {
                    return new Cancelaciones(10, 2, 1);
                } else {
                    return new Cancelaciones(0, 0, 0);
                }
            }

            @Override
            public Esperas obtenerEsperas(String auth) {

                if (pendientes) {
                    return new Esperas(hasta, 5, 4.5, 10);
                } else {
                    return new Esperas(hasta, 0, 0, 0);
                }
            }

            @Override
            public List<String> obtenerAuditoria(String auth) {

                if (auditoria) {

                    return List.of(
                            DESDE + " | Detalles: Acceso DENEGADO",
                            hasta + " | Detalles: Acceso PERMITIDO");

                } else {

                    return List.of();
                }
            }
        };

        EstadisticasGlobalesServiceImpl servicio =
                new EstadisticasGlobalesServiceImpl(fuentes);

        ReporteGlobal r = servicio.generarReporte(
                "Basic prueba", DESDE, hasta);

        assertEquals(DESDE, r.desde());
        assertEquals(hasta, r.hasta());

        assertEquals(10, r.totalSolicitudes());
        assertEquals(8, r.pruebasRealizadas());
        assertEquals(2, r.pruebasConIncidencias());

        assertEquals(75.0, r.porcentajeOcupacion(), 0.001);

        if (citas) {

            assertEquals(10, r.totalCitas());
            assertEquals(2, r.citasCanceladas());
            assertEquals(1, r.cambiosSolicitados());
            assertEquals(20.0, r.porcentajeCancelaciones(), 0.001);

        } else {

            assertEquals(0, r.totalCitas());
            assertEquals(0, r.citasCanceladas());
            assertEquals(0, r.cambiosSolicitados());
            assertEquals(0.0, r.porcentajeCancelaciones(), 0.001);
        }

        if (auditoria) {

            assertEquals(2, r.actividadesRegistradas());
            assertEquals(1, r.accesosDenegados());

        } else {

            assertEquals(0, r.actividadesRegistradas());
            assertEquals(0, r.accesosDenegados());
        }

        if (pendientes) {

            assertEquals(5, r.solicitudesPendientes());
            assertEquals(4.5, r.tiempoMedioEspera(), 0.001);
            assertEquals(10, r.tiempoMaximoEspera());

        } else {

            assertEquals(0, r.solicitudesPendientes());
            assertEquals(0.0, r.tiempoMedioEspera(), 0.001);
            assertEquals(0, r.tiempoMaximoEspera());
        }
    }

    @Test
    @DisplayName("Caso 1: varios días, citas, auditoría y pendientes")
    void caso1() {

        comprobar(true, true, true, true);
    }

    @Test
    @DisplayName("Caso 2: varios días, sin citas, auditoría ni pendientes")
    void caso2() {

        comprobar(true, false, false, false);
    }

    @Test
    @DisplayName("Caso 3: un día, con citas, sin auditoría ni pendientes")
    void caso3() {

        comprobar(false, true, false, false);
    }

    @Test
    @DisplayName("Caso 4: un día, sin citas, con auditoría y sin pendientes")
    void caso4() {

        comprobar(false, false, true, false);
    }

    @Test
    @DisplayName("Caso 5: un día, sin citas ni auditoría, con pendientes")
    void caso5() {

        comprobar(false, false, false, true);
    }
}