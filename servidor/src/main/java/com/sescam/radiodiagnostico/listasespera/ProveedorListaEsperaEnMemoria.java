package com.sescam.radiodiagnostico.listasespera;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * ORIGEN SIMULADO DE SOLICITUDES SIN CITA Y DE HUECOS LIBRES.
 * Iteracion 15 - RF15.
 *
 * Guarda los datos en memoria hasta que los modulos de solicitudes,
 * agendas y citas ofrezcan un listado. Tambien se usa en las pruebas.
 */
public class ProveedorListaEsperaEnMemoria
        implements ISolicitudesPendientesProveedor, IHuecosProveedor {

    private final List<SolicitudEnEspera> solicitudes = new ArrayList<>();
    private final List<Hueco> huecos = new ArrayList<>();

    public synchronized void agregarSolicitud(SolicitudEnEspera solicitud) {
        solicitudes.add(solicitud);
    }

    public synchronized void agregarHueco(Hueco hueco) {
        huecos.add(hueco);
    }

    /**
     * Carga datos de demostracion para poder probar el CDU15 mientras
     * los modulos de solicitudes, agendas y citas no ofrezcan un listado.
     * Se activa con -Dlistaespera.demo=true (ver GestionListaEsperaHttpServer).
     * Las fechas de los huecos son relativas al dia actual.
     */
    public synchronized void cargarDatosDemo() {
        LocalDate hoy = LocalDate.now();

        solicitudes.add(new SolicitudEnEspera(
                101, 1, "Radiografia de torax", Prioridad.ORDINARIO,
                hoy.minusDays(10)));
        solicitudes.add(new SolicitudEnEspera(
                102, 2, "Ecografia abdominal", Prioridad.PREFERENTE,
                hoy.minusDays(7)));
        solicitudes.add(new SolicitudEnEspera(
                103, 3, "Resonancia de rodilla", Prioridad.URGENTE,
                hoy.minusDays(2)));
        solicitudes.add(new SolicitudEnEspera(
                104, 4, "TAC craneal", Prioridad.URGENTE,
                hoy.minusDays(5)));

        huecos.add(new Hueco(1, hoy.plusDays(1),
                LocalTime.of(9, 0), LocalTime.of(9, 30)));
        huecos.add(new Hueco(1, hoy.plusDays(1),
                LocalTime.of(9, 30), LocalTime.of(10, 0)));
        huecos.add(new Hueco(2, hoy.plusDays(2),
                LocalTime.of(11, 0), LocalTime.of(11, 30)));
        huecos.add(new Hueco(2, hoy.plusDays(3),
                LocalTime.of(12, 0), LocalTime.of(12, 30)));
    }

    @Override
    public synchronized List<SolicitudEnEspera> solicitudesSinCita() {
        return new ArrayList<>(solicitudes);
    }

    @Override
    public synchronized List<Hueco> huecosLibres() {
        return new ArrayList<>(huecos);
    }
}
