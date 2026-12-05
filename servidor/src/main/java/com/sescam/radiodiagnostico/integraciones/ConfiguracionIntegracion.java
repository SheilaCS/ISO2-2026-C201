package com.sescam.radiodiagnostico.integraciones;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Configuración de un conector externo.
 * No almacena credenciales ni secretos.
 */
public record ConfiguracionIntegracion(
        SistemaExterno sistema,
        String url,
        boolean activa) {

    public ConfiguracionIntegracion {
        if (sistema == null) {
            throw new IllegalArgumentException(
                    "El sistema externo es obligatorio.");
        }

        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException(
                    "La dirección del servicio es obligatoria.");
        }

        url = url.strip();

        URI direccion;
        try {
            direccion = new URI(url);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException(
                    "La dirección del servicio no es válida.");
        }

        String esquema = direccion.getScheme();

        if (!"http".equalsIgnoreCase(esquema)
                && !"https".equalsIgnoreCase(esquema)) {
            throw new IllegalArgumentException(
                    "La dirección debe utilizar HTTP o HTTPS.");
        }

        if (direccion.getHost() == null
                || direccion.getHost().isBlank()) {
            throw new IllegalArgumentException(
                    "La dirección debe incluir un servidor válido.");
        }

        if (direccion.getRawUserInfo() != null
                || direccion.getRawQuery() != null
                || direccion.getRawFragment() != null) {
            throw new IllegalArgumentException(
                    "La dirección no puede incluir credenciales, "
                            + "parámetros ni fragmentos.");
        }

        int puerto = direccion.getPort();
        if (puerto == 0 || puerto > 65535) {
            throw new IllegalArgumentException(
                    "El puerto debe estar entre 1 y 65535.");
        }
    }
}