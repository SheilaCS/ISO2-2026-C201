package com.sescam.radiodiagnostico.notificaciones;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class NotificacionesServiceImpl implements INotificacionesService {

    private static final Set<String> TIPOS =
            Set.of("CITA", "RECORDATORIO", "PREPARACION", "INFORME");

    private final Map<UUID, Notificacion> notificaciones =
            new HashMap<>();

    private final Map<String, UUID> eventos = new HashMap<>();
    private final Clock reloj;

    public NotificacionesServiceImpl() {
        this(Clock.systemDefaultZone());
    }

    public NotificacionesServiceImpl(Clock reloj) {
        this.reloj = Objects.requireNonNull(reloj);
    }

    @Override 
    public synchronized Notificacion publicar(
            String claveEvento,
            String destinatario,
            String tipo,
            String asunto,
            String mensaje,
            LocalDateTime disponibleDesde) {

        String evento = textoObligatorio(claveEvento);
        String usuario = textoObligatorio(destinatario);
        String tipoAviso = textoObligatorio(tipo);

        if (!TIPOS.contains(tipoAviso)) {
            throw new IllegalArgumentException(
                    "El tipo de notificación no es válido.");
        }

        Objects.requireNonNull(
                disponibleDesde, "La fecha es obligatoria.");

        String asuntoValidado = textoObligatorio(asunto);
        String mensajeValidado = textoObligatorio(mensaje);

        String clave = usuario.length() + ":" + usuario + ":" + evento;
        UUID existente = eventos.get(clave);

        if (existente != null) {
            return notificaciones.get(existente);
        }

        Notificacion aviso = new Notificacion(
                UUID.randomUUID(),
                usuario,
                tipoAviso,
                asuntoValidado,
                mensajeValidado,
                disponibleDesde,
                false);

        notificaciones.put(aviso.id(), aviso);
        eventos.put(clave, aviso.id());

        return aviso;
    }

    @Override 
    public synchronized List<Notificacion> consultar(
            String destinatario) {

        String usuario = textoObligatorio(destinatario);
        LocalDateTime ahora = LocalDateTime.now(reloj);

        return notificaciones.values().stream()
                .filter(aviso ->
                        aviso.destinatario().equals(usuario))
                .filter(aviso ->
                        !aviso.fecha().isAfter(ahora))
                .sorted(Comparator.comparing(Notificacion::fecha)
                        .reversed()
                        .thenComparing(Notificacion::id))
                .toList();
    }

    @Override 
    public synchronized Optional<Notificacion> marcarLeida(
            UUID id, String destinatario) {

        Objects.requireNonNull(
                id, "El identificador es obligatorio.");

        String usuario = textoObligatorio(destinatario);
        Notificacion aviso = notificaciones.get(id);

        if (aviso == null
                || !aviso.destinatario().equals(usuario)
                || aviso.fecha().isAfter(LocalDateTime.now(reloj))) {
            return Optional.empty();
        }

        Notificacion actualizada = aviso.marcarLeida();
        notificaciones.put(id, actualizada);

        return Optional.of(actualizada);
    }

    /**
     * Actualiza únicamente los avisos generados por la integración.
     * Primero valida la lista completa y después modifica la memoria.
     */
    @Override  
    public synchronized void sincronizar(
            String usuario,
            List<IntegracionNotificaciones.Aviso> avisos) {

        String destinatario = textoObligatorio(usuario);

        String prefijo = destinatario.length()
                + ":" + destinatario + ":integracion:";

        Map<String, Notificacion> preparados = new HashMap<>();

        for (IntegracionNotificaciones.Aviso aviso : avisos) {
            String clave = prefijo
                    + textoObligatorio(aviso.evento());

            if (!TIPOS.contains(aviso.tipo())) {
                throw new IllegalArgumentException(
                        "Tipo de aviso no válido.");
            }

            UUID anteriorId = eventos.get(clave);
            Notificacion anterior =
                    notificaciones.get(anteriorId);

            boolean mismoContenido = anterior != null
                    && anterior.asunto().equals(aviso.asunto())
                    && anterior.mensaje().equals(aviso.mensaje())
                    && anterior.tipo().equals(aviso.tipo());

            Notificacion nueva = new Notificacion(
                    anterior == null
                            ? UUID.randomUUID()
                            : anterior.id(),
                    destinatario,
                    aviso.tipo(),
                    aviso.asunto(),
                    aviso.mensaje(),
                    mismoContenido
                            ? anterior.fecha()
                            : aviso.fecha(),
                    mismoContenido && anterior.leida());

            if (preparados.putIfAbsent(clave, nueva) != null) {
                throw new IllegalArgumentException(
                        "Evento duplicado en el origen.");
            }
        }

        // Retira los avisos anteriores de citas cambiadas o canceladas.
        var iterador = eventos.entrySet().iterator();

        while (iterador.hasNext()) {
            var entrada = iterador.next();

            if (entrada.getKey().startsWith(prefijo)
                    && !preparados.containsKey(entrada.getKey())) {

                notificaciones.remove(entrada.getValue());
                iterador.remove();
            }
        }

        preparados.forEach((clave, aviso) -> {
            eventos.put(clave, aviso.id());
            notificaciones.put(aviso.id(), aviso);
        });
    }

    private static String textoObligatorio(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                    "Los campos de texto son obligatorios.");
        }

        return valor.strip();
    }
}