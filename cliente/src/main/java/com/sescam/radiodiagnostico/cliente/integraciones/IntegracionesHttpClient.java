package com.sescam.radiodiagnostico.cliente.integraciones;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Comunicación HTTP con el servidor del CDU22 (RF20).
 */
public class IntegracionesHttpClient {

    private static final Duration TIEMPO_ESPERA = Duration.ofSeconds(5);
    private static final Duration TIEMPO_COMPROBACION = Duration.ofSeconds(10);

    private final String urlBase;
    private final HttpClient httpClient;

    private String autorizacion;

    public IntegracionesHttpClient() {
        this("http://127.0.0.1:"
                + Integer.getInteger("integraciones.puerto", 8100)
                + "/integraciones");
    }

    /**
     * Permite utilizar otra dirección y servidores de prueba.
     */
    public IntegracionesHttpClient(String urlBase) {
        if (urlBase == null || urlBase.isBlank()) {
            throw new IllegalArgumentException(
                    "La dirección del servidor es obligatoria.");
        }

        String direccion = urlBase.strip();
        URI uri = URI.create(direccion);

        if (!"http".equalsIgnoreCase(uri.getScheme())
                && !"https".equalsIgnoreCase(uri.getScheme())) {
            throw new IllegalArgumentException(
                    "La dirección debe utilizar HTTP o HTTPS.");
        }

        if (uri.getHost() == null
                || uri.getRawUserInfo() != null
                || uri.getRawQuery() != null
                || uri.getRawFragment() != null
                || uri.getPort() == 0
                || uri.getPort() > 65535) {
            throw new IllegalArgumentException(
                    "La dirección del servidor no es válida.");
        }

        this.urlBase = direccion.endsWith("/")
                ? direccion.substring(0, direccion.length() - 1)
                : direccion;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(TIEMPO_ESPERA)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    /**
     * Prepara HTTP Basic sin modificar la contraseña recibida.
     */
    public void setCredenciales(String usuario, char[] clave) {
        limpiarCredenciales();

        if (usuario == null || usuario.isBlank()
                || usuario.contains(":")
                || clave == null || clave.length == 0) {
            throw new IllegalArgumentException(
                    "Introduce un usuario y una contraseña válidos.");
        }

        byte[] datos = (usuario.strip() + ":" + new String(clave))
                .getBytes(StandardCharsets.UTF_8);

        try {
            autorizacion = "Basic "
                    + Base64.getEncoder().encodeToString(datos);
        } finally {
            Arrays.fill(datos, (byte) 0);
        }
    }

    public void limpiarCredenciales() {
        autorizacion = null;
    }

    public String listar() throws IOException, InterruptedException {
        return enviar("", null);
    }

    public String consultar(String sistema)
            throws IOException, InterruptedException {

        return enviar(
                "?sistema=" + codificar(obligatorio(
                        sistema, "El sistema es obligatorio.")),
                null);
    }

    public String guardar(String sistema, String url, boolean activa)
            throws IOException, InterruptedException {

        String formulario =
                "sistema=" + codificar(obligatorio(
                        sistema, "El sistema es obligatorio."))
                + "&url=" + codificar(obligatorio(
                        url, "La dirección del servicio es obligatoria."))
                + "&activa=" + activa;

        return enviar("", formulario);
    }

    public String cambiarEstado(String sistema, boolean activa)
            throws IOException, InterruptedException {

        String formulario =
                "sistema=" + codificar(obligatorio(
                        sistema, "El sistema es obligatorio."))
                + "&activa=" + activa;

        return enviar("/estado", formulario);
    }

    public String comprobar(String sistema)
            throws IOException, InterruptedException {

        String formulario = "sistema=" + codificar(
                obligatorio(sistema, "El sistema es obligatorio."));

        return enviar("/comprobar", formulario);
    }

    public String consultarAuditoria()
            throws IOException, InterruptedException {

        return enviar("/auditoria", null);
    }

    private String enviar(String ruta, String formulario)
            throws IOException, InterruptedException {

        String credenciales = autorizacion;

        if (credenciales == null) {
            throw new IllegalStateException(
                    "Introduce las credenciales antes de continuar.");
        }

        // El servidor puede tardar hasta cinco segundos en comprobar
        // el endpoint externo. Dejamos margen para recibir su respuesta.
        Duration espera = "/comprobar".equals(ruta)
                ? TIEMPO_COMPROBACION : TIEMPO_ESPERA;

        HttpRequest.Builder peticion = HttpRequest.newBuilder()
                .uri(URI.create(urlBase + ruta))
                .timeout(espera)
                .header("Authorization", credenciales)
                .header("Accept", "text/plain");

        if (formulario == null) {
            peticion.GET();
        } else {
            peticion.header(
                    "Content-Type",
                    "application/x-www-form-urlencoded; charset=UTF-8");

            peticion.POST(HttpRequest.BodyPublishers.ofString(
                    formulario, StandardCharsets.UTF_8));
        }

        HttpResponse<String> respuesta = httpClient.send(
                peticion.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        if (respuesta.statusCode() != 200) {
            throw new IOException(
                    mensajeError(respuesta.statusCode(), respuesta.body()));
        }

        return respuesta.body();
    }

    private static String mensajeError(int codigo, String cuerpo) {
        String mensaje = switch (codigo) {
            case 400 -> "Los datos enviados no son válidos.";
            case 401 -> "Usuario o contraseña incorrectos.";
            case 403 -> "No tienes permiso para realizar esta operación.";
            case 404 -> "La configuración o la ruta no existe.";
            case 405 -> "La operación no está permitida.";
            case 409 -> "La configuración no permite realizar la operación.";
            case 413 -> "La petición es demasiado grande.";
            case 415 -> "El formato de la petición no es válido.";
            case 500 -> "Se ha producido un error interno en el servidor.";
            default -> "No se ha podido completar la operación.";
        };

        if (codigo == 400 || codigo == 409) {
            try {
                String detalle = parsearLinea(cuerpo).get("error");

                if (detalle != null && !detalle.isBlank()) {
                    mensaje = detalle;
                }
            } catch (IllegalArgumentException e) {
                // Conservamos el mensaje general ante respuestas incorrectas.
            }
        }

        return "Error " + codigo + ": " + mensaje;
    }

    /**
     * Interpreta una línea de formulario devuelta por el servidor.
     */
    public static Map<String, String> parsearLinea(String linea) {
        Map<String, String> datos = new LinkedHashMap<>();

        if (linea == null || linea.isBlank()) {
            return datos;
        }

        for (String parte : linea.split("&", -1)) {
            String[] pareja = parte.split("=", 2);

            if (pareja.length != 2) {
                throw new IllegalArgumentException(
                        "La respuesta del servidor no es válida.");
            }

            String clave = URLDecoder.decode(
                    pareja[0], StandardCharsets.UTF_8);

            String valor = URLDecoder.decode(
                    pareja[1], StandardCharsets.UTF_8);

            if (datos.putIfAbsent(clave, valor) != null) {
                throw new IllegalArgumentException(
                        "La respuesta contiene campos repetidos.");
            }
        }

        return datos;
    }

    private static String obligatorio(String texto, String mensaje) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }

        return texto.strip();
    }

    private static String codificar(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8);
    }
}