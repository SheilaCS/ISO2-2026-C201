package com.sescam.radiodiagnostico.cliente.seguimientos;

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
 * Cliente HTTP del servidor de seguimientos (CDU16, RF07).
 */
public class SeguimientosHttpClient {

    /** Respuesta del servidor: código HTTP y texto recibido. */
    public record Respuesta(int codigo, String texto) {

        public boolean correcta() {
            return codigo >= 200 && codigo < 300;
        }
    }

    private final String urlBase;
    private final HttpClient http;
    private String usuario = "";
    private String clave = "";

    public SeguimientosHttpClient() {
        this("http://localhost:" + Integer.getInteger("seguimientos.puerto", 8095)
                + "/seguimientos");
    }

    public SeguimientosHttpClient(String urlBase) {
        this.urlBase = urlBase;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    public void setCredenciales(String usuario, String clave) {
        this.usuario = usuario == null ? "" : usuario;
        this.clave = clave == null ? "" : clave;
    }

    /** Datos de la prescripción tal y como se escriben en la pantalla. */
    public record DatosPrescripcion(
            String idPaciente,
            String tipoPrueba,
            String indicacionClinica,
            String prioridad,
            String fechaPrimeraRevision,
            int mesesEntreRevisiones,
            int numeroRevisiones) {
    }

    public Respuesta prescribir(DatosPrescripcion d) throws IOException, InterruptedException {
        String formulario = "idPaciente=" + codificar(d.idPaciente())
                + "&tipoPrueba=" + codificar(d.tipoPrueba())
                + "&indicacionClinica=" + codificar(d.indicacionClinica())
                + "&prioridad=" + codificar(d.prioridad())
                + "&fechaPrimeraRevision=" + codificar(d.fechaPrimeraRevision())
                + "&mesesEntreRevisiones=" + d.mesesEntreRevisiones()
                + "&numeroRevisiones=" + d.numeroRevisiones();
        return enviar("POST", "", formulario);
    }

    public Respuesta consultar(String idSeguimiento) throws IOException, InterruptedException {
        return enviar("GET", "?id=" + codificar(idSeguimiento), null);
    }

    public Respuesta listarPorPaciente(String idPaciente)
            throws IOException, InterruptedException {
        return enviar("GET", "?paciente=" + codificar(idPaciente), null);
    }

    public Respuesta generarPendientes(String idSeguimiento)
            throws IOException, InterruptedException {
        return enviar("POST", "/" + codificar(idSeguimiento) + "/generar", null);
    }

    private Respuesta enviar(String metodo, String ruta, String cuerpo)
            throws IOException, InterruptedException {

        HttpRequest.Builder peticion = HttpRequest.newBuilder()
                .uri(URI.create(urlBase + ruta))
                .timeout(Duration.ofSeconds(10))
                .method(metodo, cuerpo == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(cuerpo, StandardCharsets.UTF_8));

        if (cuerpo != null) {
            peticion.header("Content-Type",
                    "application/x-www-form-urlencoded; charset=UTF-8");
        }
        if (!usuario.isEmpty()) {
            String token = Base64.getEncoder().encodeToString(
                    (usuario + ":" + clave).getBytes(StandardCharsets.UTF_8));
            peticion.header("Authorization", "Basic " + token);
        }

        HttpResponse<String> respuesta = http.send(peticion.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return new Respuesta(respuesta.statusCode(), respuesta.body());
    }

    private static String codificar(String texto) {
        return URLEncoder.encode(texto == null ? "" : texto.strip(), StandardCharsets.UTF_8)
                .replace("+", "%20");
    }
}
