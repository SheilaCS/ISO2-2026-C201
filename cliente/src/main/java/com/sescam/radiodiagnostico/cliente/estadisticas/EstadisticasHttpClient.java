package com.sescam.radiodiagnostico.cliente.estadisticas;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.StringJoiner;

/**
 * Cliente HTTP del servidor de estadísticas del médico (CDU19, RF11).
 */
public class EstadisticasHttpClient {

    /** Respuesta del servidor: código HTTP y texto. */
    public record Respuesta(int codigo, String texto) {
        public boolean correcta() {
            return codigo >= 200 && codigo < 300;
        }
    }

    private final String urlBase;
    private final HttpClient cliente;
    private String usuario = "";
    private String clave = "";

    public EstadisticasHttpClient() {
        this("http://localhost:" + Integer.getInteger("estadisticas.puerto", 8096)
                + "/estadisticas");
    }

    public EstadisticasHttpClient(String urlBase) {
        this.urlBase = urlBase;
        this.cliente = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    public void setCredenciales(String usuario, String clave) {
        this.usuario = usuario == null ? "" : usuario.strip();
        this.clave = clave == null ? "" : clave;
    }

    /**
     * Pide las estadísticas del médico identificado.
     *
     * @param desde fecha AAAA-MM-DD, o vacía para no limitar
     * @param hasta fecha AAAA-MM-DD, o vacía para no limitar
     */
    public Respuesta consultar(String desde, String hasta)
            throws IOException, InterruptedException {
        StringJoiner query = new StringJoiner("&", "?", "").setEmptyValue("");
        if (desde != null && !desde.isBlank()) {
            query.add("desde=" + URLEncoder.encode(desde.strip(), StandardCharsets.UTF_8));
        }
        if (hasta != null && !hasta.isBlank()) {
            query.add("hasta=" + URLEncoder.encode(hasta.strip(), StandardCharsets.UTF_8));
        }

        HttpRequest.Builder peticion = HttpRequest.newBuilder(
                        URI.create(urlBase + "/medico" + query))
                .timeout(Duration.ofSeconds(15))
                .GET();
        if (!usuario.isEmpty()) {
            String token = Base64.getEncoder().encodeToString(
                    (usuario + ":" + clave).getBytes(StandardCharsets.UTF_8));
            peticion.header("Authorization", "Basic " + token);
        }
        HttpResponse<String> respuesta = cliente.send(peticion.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return new Respuesta(respuesta.statusCode(), respuesta.body());
    }
}