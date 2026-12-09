package com.sescam.radiodiagnostico.cliente.autenticacion;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

/**
 * Cliente HTTP del inicio de sesión (CDU1, RF01).
 *
 * Envía usuario y contraseña al servidor de autenticación con HTTP Basic
 * y convierte la respuesta en un SesionUsuario. Devuelve null si el
 * servidor rechaza las credenciales o no se puede contactar con él.
 */
public class ServicioAutenticacionHttp implements ServicioAutenticacion {

    private final String urlLogin;
    private final HttpClient cliente;

    public ServicioAutenticacionHttp() {
        this("http://localhost:8101/autenticacion/login");
    }

    public ServicioAutenticacionHttp(String urlLogin) {
        this.urlLogin = urlLogin;
        this.cliente = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    @Override
    public SesionUsuario iniciarSesion(String usuario, char[] clave) {
        String credenciales = usuario + ":" + new String(clave);
        String token = Base64.getEncoder().encodeToString(
                credenciales.getBytes(StandardCharsets.UTF_8));

        HttpRequest peticion = HttpRequest.newBuilder()
                .uri(URI.create(urlLogin))
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", "Basic " + token)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        try {
            HttpResponse<String> respuesta = cliente.send(peticion,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (respuesta.statusCode() != 200) {
                return null;
            }
            return convertir(respuesta.body());
        } catch (IOException e) {
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    private static SesionUsuario convertir(String cuerpo) {
        String identificador = null;
        String rol = null;
        for (String linea : cuerpo.split("\n")) {
            if (linea.startsWith("identificador=")) {
                identificador = linea.substring("identificador=".length());
            } else if (linea.startsWith("rol=")) {
                rol = linea.substring("rol=".length());
            }
        }
        if (identificador == null || rol == null) {
            return null;
        }
        return new SesionUsuario(identificador, rol);
    }
}
