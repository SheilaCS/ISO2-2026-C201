package com.sescam.radiodiagnostico.cliente.informesoperativos;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

/**
 * Cliente HTTP del servidor de informes operativos (CDU20, RF16).
 */
public class InformesOperativosHttpClient {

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

    public InformesOperativosHttpClient() {
        this("http://localhost:" + Integer.getInteger("informesoperativos.puerto", 8097)
                + "/informes-operativos");
    }

    public InformesOperativosHttpClient(String urlBase) {
        this.urlBase = urlBase;
        this.cliente = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    public void setCredenciales(String usuario, String clave) {
        this.usuario = usuario == null ? "" : usuario.strip();
        this.clave = clave == null ? "" : clave;
    }

    public Respuesta ocupacion(String desde, String hasta, String medicos)
            throws IOException, InterruptedException {
        return enviar(urlBase + "/ocupacion?" + periodo(desde, hasta)
                + "&medicos=" + codificar(medicos));
    }

    public Respuesta esperas() throws IOException, InterruptedException {
        return enviar(urlBase + "/esperas");
    }

    public Respuesta cancelaciones(String desde, String hasta)
            throws IOException, InterruptedException {
        return enviar(urlBase + "/cancelaciones?" + periodo(desde, hasta));
    }

    public Respuesta completo(String desde, String hasta, String medicos)
            throws IOException, InterruptedException {
        return enviar(urlBase + "/completo?" + periodo(desde, hasta)
                + "&medicos=" + codificar(medicos));
    }

    private static String periodo(String desde, String hasta) {
        return "desde=" + codificar(desde) + "&hasta=" + codificar(hasta);
    }

    private static String codificar(String texto) {
        return URLEncoder.encode(texto == null ? "" : texto.strip(), StandardCharsets.UTF_8);
    }

    private Respuesta enviar(String url) throws IOException, InterruptedException {
        HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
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
