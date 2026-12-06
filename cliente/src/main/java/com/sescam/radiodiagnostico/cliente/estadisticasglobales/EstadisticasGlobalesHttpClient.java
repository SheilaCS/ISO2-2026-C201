package com.sescam.radiodiagnostico.cliente.estadisticasglobales;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

public class EstadisticasGlobalesHttpClient {

    private final HttpClient cliente;
    private final String urlBase;

    public EstadisticasGlobalesHttpClient() {

        this("http://127.0.0.1:8099/estadisticas-globales");
    }

    public EstadisticasGlobalesHttpClient(String urlBase) {

        this.urlBase = urlBase;

        cliente = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public record Respuesta(int codigo, String texto) {
    }

    public Respuesta generarReporte(
            String usuario,
            String contrasena,
            String desde,
            String hasta)
            throws IOException, InterruptedException {

        String credenciales = usuario + ":" + contrasena;

        String autorizacion = "Basic "
                + Base64.getEncoder().encodeToString(
                        credenciales.getBytes(
                                StandardCharsets.UTF_8));

        String url = urlBase + "/reporte"
                + "?desde=" + desde
                + "&hasta=" + hasta;

        HttpRequest peticion = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Authorization", autorizacion)
                .timeout(Duration.ofSeconds(120))
                .GET()
                .build();

        HttpResponse<String> respuesta =
                cliente.send(
                        peticion,
                        HttpResponse.BodyHandlers.ofString(
                                StandardCharsets.UTF_8));

        return new Respuesta(
                respuesta.statusCode(),
                respuesta.body());
    }
}