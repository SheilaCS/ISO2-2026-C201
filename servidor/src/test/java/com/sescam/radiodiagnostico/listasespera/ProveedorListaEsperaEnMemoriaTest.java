package com.sescam.radiodiagnostico.listasespera;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProveedorListaEsperaEnMemoriaTest {

    @Test
    @DisplayName("Por defecto el origen esta vacio")
    void porDefectoEstaVacio() {
        ProveedorListaEsperaEnMemoria proveedor =
                new ProveedorListaEsperaEnMemoria();

        assertTrue(proveedor.solicitudesSinCita().isEmpty());
        assertTrue(proveedor.huecosLibres().isEmpty());
    }

    @Test
    @DisplayName("Los datos de demostracion cargan solicitudes y huecos")
    void cargarDatosDemoAnadeSolicitudesYHuecos() {
        ProveedorListaEsperaEnMemoria proveedor =
                new ProveedorListaEsperaEnMemoria();

        proveedor.cargarDatosDemo();

        assertEquals(4, proveedor.solicitudesSinCita().size());
        assertEquals(4, proveedor.huecosLibres().size());
    }

    @Test
    @DisplayName("Con datos de demostracion el servicio propone una asignacion")
    void conDatosDemoHayPropuesta() {
        ProveedorListaEsperaEnMemoria proveedor =
                new ProveedorListaEsperaEnMemoria();
        proveedor.cargarDatosDemo();
        ListaEsperaServiceImpl servicio = new ListaEsperaServiceImpl(
                proveedor, proveedor,
                (idSolicitud, idPaciente, fecha, inicio) -> true);

        assertTrue(servicio.proponerAsignacion().isPresent());
        assertEquals(Prioridad.URGENTE,
                servicio.consultarListaEspera().get(0).prioridad());
    }
}
