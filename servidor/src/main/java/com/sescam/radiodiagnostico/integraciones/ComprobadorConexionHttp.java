package com.sescam.radiodiagnostico.integraciones;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;

/**
 * Comprueba la disponibilidad HTTP de un endpoint.
 *
 * No comprueba autenticación SSO ni compatibilidad con protocolos clínicos.
 */
public class ComprobadorConexionHttp {

    private static final Duration TIEMPO_ESPERA = Duration.ofSeconds(5);

    private final HttpClient cliente;

    public ComprobadorConexionHttp() {
        cliente = HttpClient.newBuilder()
                .connectTimeout(TIEMPO_ESPERA)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public Resultado comprobar(ConfiguracionIntegracion configuracion) {
        Objects.requireNonNull(
                configuracion, "La configuración es obligatoria.");

        if (!configuracion.activa()) {
            throw new IllegalStateException(
                    "Activa la configuración antes de comprobarla.");
        }

        HttpRequest peticion = HttpRequest.newBuilder()
                .uri(URI.create(configuracion.url()))
                .timeout(TIEMPO_ESPERA)
                .method("HEAD", HttpRequest.BodyPublishers.noBody())
                .build();

        try {
            HttpResponse<Void> respuesta = cliente.send(
                    peticion, HttpResponse.BodyHandlers.discarding());

            int codigo = respuesta.statusCode();

            if (codigo >= 200 && codigo < 300) {
                return new Resultado(
                        true,
                        codigo,
                        "El endpoint responde correctamente a HEAD.");
            }

            String mensaje = switch (codigo) {
                case 401, 403 ->
                        "El endpoint responde, pero exige autorización.";
                case 405 ->
                        "El endpoint no permite HEAD; "
                                + "no se puede confirmar su disponibilidad "
                                + "con esta comprobación.";
                default ->
                        "La comprobación no ha obtenido una respuesta "
                                + "HTTP satisfactoria.";
            };

            return new Resultado(false, codigo, mensaje);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            return new Resultado(
                    false, 0, "La comprobación se ha interrumpido.");

        } catch (IOException e) {
            return new Resultado(
                    false, 0,
                    "No se ha podido conectar con el endpoint "
                            + "dentro del tiempo disponible.");
        }
    }

    public record Resultado(
            boolean disponible,
            int codigoHttp,
            String mensaje) {
    }
}