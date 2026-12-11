package com.sescam.radiodiagnostico.cliente.seguimientos;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import com.sescam.radiodiagnostico.autenticacion.AutenticacionServiceImpl;
import com.sescam.radiodiagnostico.roles.RepositorioRolesEnMemoria;
import com.sescam.radiodiagnostico.roles.RolesServiceImpl;
import com.sescam.radiodiagnostico.seguimientos.GestionSeguimientosHttpServer;
import com.sescam.radiodiagnostico.seguimientos.IGeneradorSolicitudes;
import com.sescam.radiodiagnostico.seguimientos.RepositorioSeguimientosEnMemoria;
import com.sescam.radiodiagnostico.seguimientos.SeguimientosException;
import com.sescam.radiodiagnostico.seguimientos.SeguimientosServiceImpl;
import com.sun.net.httpserver.HttpServer;

/**
 * Servidor real de seguimientos en un puerto libre, con la fecha fija del
 * 1 de diciembre de 2026 y un generador de solicitudes que no necesita el CDU2.
 */
final class ServidorSeguimientosDePrueba {

    static final LocalDate HOY = LocalDate.of(2026, 12, 1);

    /** Si es true, el generador simula que el servidor de solicitudes está caído. */
    boolean solicitudesCaidas;
    private int siguienteSolicitud = 1;
    final HttpServer servidor;

    ServidorSeguimientosDePrueba() throws IOException {
        IGeneradorSolicitudes generador = (autorizacion, paciente, tipo, indicacion,
                justificacion, prioridad) -> {
            if (solicitudesCaidas) {
                throw new SeguimientosException(
                        SeguimientosException.Codigo.SERVICIO_NO_DISPONIBLE,
                        "El servidor de solicitudes no está disponible (puerto 8083).");
            }
            return siguienteSolicitud++;
        };
        Clock reloj = Clock.fixed(HOY.atStartOfDay(ZoneId.of("Europe/Madrid")).toInstant(),
                ZoneId.of("Europe/Madrid"));
        servidor = GestionSeguimientosHttpServer.crearServidor(0,
                new SeguimientosServiceImpl(new RepositorioSeguimientosEnMemoria(),
                        generador, reloj),
                new AutenticacionServiceImpl(),
                new RolesServiceImpl(new RepositorioRolesEnMemoria()));
        servidor.start();
    }

    String url() {
        return "http://127.0.0.1:" + servidor.getAddress().getPort() + "/seguimientos";
    }

    void parar() {
        servidor.stop(0);
    }
}
