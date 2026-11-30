package com.sescam.radiodiagnostico.cliente.notificaciones;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class NotificacionesHttpClient {

    private final String urlBase;
    private final HttpClient http;

    public NotificacionesHttpClient() {
        this("http://127.0.0.1:"
                + Integer.getInteger("notificaciones.puerto", 8094)
                + "/notificaciones");
    }

    public NotificacionesHttpClient(String urlBase) {
        this.urlBase = urlBase;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    public List<Map<String, String>> consultar(
            String usuario, char[] clave)
            throws IOException, InterruptedException {

        String cuerpo = enviar("GET", "", usuario, clave);
        List<Map<String, String>> notificaciones = new ArrayList<>();

        for (String linea : cuerpo.split("\\R")) {
            if (!linea.isBlank()) {
                notificaciones.add(leerCampos(linea));
            }
        }

        return notificaciones;
    }

    public void marcarLeida(
            UUID id, String usuario, char[] clave)
            throws IOException, InterruptedException {

        if (id == null) {
            throw new IllegalArgumentException("Selecciona una notificación.");
        }

        enviar("POST", "/" + id + "/leida", usuario, clave);
    }

    private String enviar(
            String metodo, String ruta, String usuario, char[] clave)
            throws IOException, InterruptedException {

        if (usuario == null || usuario.isBlank()
                || clave == null || clave.length == 0) {
            throw new IllegalArgumentException(
                    "Introduce usuario y contraseña.");
        }

        byte[] credenciales = (usuario.strip() + ":" + new String(clave))
                .getBytes(StandardCharsets.UTF_8);

        String token;
        try {
            token = Base64.getEncoder().encodeToString(credenciales);
        } finally {
            Arrays.fill(credenciales, (byte) 0);
        }

        HttpRequest peticion = HttpRequest.newBuilder()
                .uri(URI.create(urlBase + ruta))
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", "Basic " + token)
                .method(metodo, HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> respuesta = http.send(
                peticion,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        if (respuesta.statusCode() < 200 || respuesta.statusCode() >= 300) {
            String mensaje = switch (respuesta.statusCode()) {
                case 401 -> "Usuario o contraseña incorrectos.";
                case 403 -> "No tienes permiso para esta operación.";
                case 404 -> "La notificación no existe o no está disponible.";
                default -> "El servidor ha rechazado la operación.";
            };

            throw new IOException(
                    "Error " + respuesta.statusCode() + ": " + mensaje);
        }

        return respuesta.body();
    }

    static Map<String, String> leerCampos(String linea) throws IOException {
        Map<String, String> campos = new LinkedHashMap<>();

        try {
            for (String parte : linea.split("&")) {
                String[] par = parte.split("=", 2);

                if (par.length != 2) {
                    throw new IOException(
                            "Respuesta del servidor no válida.");
                }

                campos.put(
                        URLDecoder.decode(par[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(par[1], StandardCharsets.UTF_8));
            }
        } catch (IllegalArgumentException e) {
            throw new IOException(
                    "Respuesta del servidor mal codificada.", e);
        }

        return campos;
    }
}