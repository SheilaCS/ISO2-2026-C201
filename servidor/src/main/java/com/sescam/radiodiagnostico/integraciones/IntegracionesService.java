package com.sescam.radiodiagnostico.integraciones;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Gestión en memoria de las configuraciones del CDU22 (RF20).
 */
public class IntegracionesService {

    private final Map<SistemaExterno, ConfiguracionIntegracion>
            configuraciones = new EnumMap<>(SistemaExterno.class);

    /**
     * Crea o sustituye la configuración de un sistema.
     */
    public synchronized ConfiguracionIntegracion guardar(
            SistemaExterno sistema,
            String url,
            boolean activa) {

        ConfiguracionIntegracion configuracion =
                new ConfiguracionIntegracion(sistema, url, activa);

        configuraciones.put(sistema, configuracion);
        return configuracion;
    }

    /**
     * Consulta la configuración de un sistema.
     */
    public synchronized Optional<ConfiguracionIntegracion> consultar(
            SistemaExterno sistema) {

        validarSistema(sistema);
        return Optional.ofNullable(configuraciones.get(sistema));
    }

    /**
     * Devuelve las configuraciones en el orden de SistemaExterno.
     */
    public synchronized List<ConfiguracionIntegracion> listar() {
        return List.copyOf(configuraciones.values());
    }

    /**
     * Activa o desactiva una configuración existente.
     */
    public synchronized ConfiguracionIntegracion cambiarEstado(
            SistemaExterno sistema,
            boolean activa) {

        validarSistema(sistema);

        ConfiguracionIntegracion actual = configuraciones.get(sistema);

        if (actual == null) {
            throw new IllegalStateException(
                    "El sistema todavía no tiene una configuración.");
        }

        ConfiguracionIntegracion actualizada =
                new ConfiguracionIntegracion(
                        sistema, actual.url(), activa);

        configuraciones.put(sistema, actualizada);
        return actualizada;
    }

    private static void validarSistema(SistemaExterno sistema) {
        if (sistema == null) {
            throw new IllegalArgumentException(
                    "El sistema externo es obligatorio.");
        }
    }
}