
package com.sescam.radiodiagnostico.cliente.agendas;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class AgendasHttpClient {

    // Direccion del servidor de agendas
    private final String urlBase;

    // Cliente utilizado para enviar peticiones HTTP
    private final HttpClient cliente = HttpClient.newHttpClient();

    // Credenciales del usuario que ha iniciado sesion
    private String usuario = "";
    private String clave = "";

    // Constructor normal de la aplicacion
    public AgendasHttpClient() {
        this("http://localhost:8081/agendas");
    }

    // Constructor para utilizar un servidor de pruebas
    public AgendasHttpClient(String urlBase) {
        this.urlBase = urlBase;
    }

    // Indicar el usuario y la contrasena que se envian al servidor
    public void setCredenciales(String usuario, String clave) {
        this.usuario = usuario == null ? "" : usuario.strip();
        this.clave = clave == null ? "" : clave;
    }

    // Anadir la cabecera Authorization si hay credenciales
    private HttpRequest.Builder conCredenciales(
            HttpRequest.Builder peticion) {

        if (!usuario.isEmpty()) {
            String token = Base64.getEncoder().encodeToString(
                    (usuario + ":" + clave)
                            .getBytes(StandardCharsets.UTF_8));
            peticion.header("Authorization", "Basic " + token);
        }

        return peticion;
    }

    // Crear un horario para un medico
    public String crearHorario(int idMedico, String fecha,
                               String inicio, String fin)
            throws IOException, InterruptedException {

        String datos = "idMedico=" + idMedico
                + "&fecha=" + codificar(fecha)
                + "&inicio=" + codificar(inicio)
                + "&fin=" + codificar(fin);

        return enviarPost("/crear", datos);
    }

    // Consultar los horarios de un medico
    public String consultarAgenda(int idMedico)
            throws IOException, InterruptedException {

        HttpRequest peticion = conCredenciales(HttpRequest.newBuilder()
                .uri(URI.create(urlBase + "/consultar?idMedico=" + idMedico))
                .GET())
                .build();

        HttpResponse<String> respuesta = cliente.send(
                peticion, HttpResponse.BodyHandlers.ofString());

        return respuesta.body();
    }

    // Modificar un horario existente
    public String modificarHorario(int idHorario, String fecha,
                                   String inicio, String fin)
            throws IOException, InterruptedException {

        String datos = "idHorario=" + idHorario
                + "&fecha=" + codificar(fecha)
                + "&inicio=" + codificar(inicio)
                + "&fin=" + codificar(fin);

        return enviarPost("/modificar", datos);
    }

    // Eliminar un horario existente
    public String eliminarHorario(int idHorario)
            throws IOException, InterruptedException {

        return enviarPost("/eliminar", "idHorario=" + idHorario);
    }

    // Enviar peticiones POST al servidor
    private String enviarPost(String ruta, String datos)
            throws IOException, InterruptedException {

        HttpRequest peticion = conCredenciales(HttpRequest.newBuilder()
                .uri(URI.create(urlBase + ruta))
                .header("Content-Type",
                        "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(datos)))
                .build();

        HttpResponse<String> respuesta = cliente.send(
                peticion, HttpResponse.BodyHandlers.ofString());

        return respuesta.body();
    }

    // Codificar los parametros para enviarlos por HTTP
    private String codificar(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8);
    }
}
