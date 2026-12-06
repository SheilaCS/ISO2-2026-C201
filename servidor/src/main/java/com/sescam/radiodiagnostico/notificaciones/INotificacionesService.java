package com.sescam.radiodiagnostico.notificaciones;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Operaciones de notificaciones y recordatorios (CDU13, RF03).
 */
public interface INotificacionesService {

    Notificacion publicar(String claveEvento, String destinatario, String tipo,
            String asunto, String mensaje, LocalDateTime disponibleDesde);

    List<Notificacion> consultar(String destinatario);

    Optional<Notificacion> marcarLeida(UUID id, String destinatario);

    void sincronizar(String usuario, List<IntegracionNotificaciones.Aviso> avisos);
}
