package com.sescam.radiodiagnostico.seguimientos;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.sescam.radiodiagnostico.seguimientos.SeguimientosException.Codigo;
import com.sescam.radiodiagnostico.solicitudes.Prioridad;

/**
 * Crea las solicitudes llamando por HTTP al servidor de solicitudes del CDU2
 * ({@code POST /solicitudes/crear}), sin modificarlo.
 *
 * Reenvía las credenciales del médico, de modo que el CDU2 aplica su propio
 * control de acceso y registra al médico como autor de la solicitud.
 */
public class GeneradorSolicitudesHttp implements IGeneradorSolicitudes {

    private static final Pattern ID_CREADO = Pattern.compile("Solicitud\\s+(\\d+)\\b");
    private static final String NO_DISPONIBLE =
            "El servidor de solicitudes no está disponible (puerto 8083).";

    private final String urlSolicitudes;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    public GeneradorSolicitudesHttp() {
        this("http://127.0.0.1:" + Integer.getInteger("solicitudes.puerto", 8083)
                + "/solicitudes");
    }

    public GeneradorSolicitudesHttp(String urlSolicitudes) {
        this.urlSolicitudes = urlSolicitudes;
    }

    @Override
    public int generarSolicitud(String autorizacion, int idPaciente, String tipoPrueba,
            String indicacionClinica, String justificacion, Prioridad prioridad) {

        String formulario = "idPaciente=" + idPaciente
                + "&tipoPrueba=" + codificar(tipoPrueba)
                + "&indicacionClinica=" + codificar(indicacionClinica)
                + "&justificacion=" + codificar(justificacion)
                + "&prioridad=" + prioridad.name();

        HttpRequest.Builder peticion = HttpRequest.newBuilder()
                .uri(URI.create(urlSolicitudes + "/crear"))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(formulario, StandardCharsets.UTF_8));
        if (autorizacion != null) {
            peticion.header("Authorization", autorizacion);
        }

        HttpResponse<String> respuesta;
        try {
            respuesta = http.send(peticion.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new SeguimientosException(Codigo.SERVICIO_NO_DISPONIBLE, NO_DISPONIBLE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SeguimientosException(Codigo.SERVICIO_NO_DISPONIBLE, NO_DISPONIBLE);
        }

        return leerRespuesta(respuesta.statusCode(), respuesta.body());
    }

    private static int leerRespuesta(int codigo, String cuerpo) {
        if (codigo == 201 || codigo == 200) {
            Matcher m = ID_CREADO.matcher(cuerpo == null ? "" : cuerpo);
            if (m.find()) {
                return Integer.parseInt(m.group(1));
            }
            throw new SeguimientosException(Codigo.SERVICIO_NO_DISPONIBLE,
                    "Respuesta no válida del servidor de solicitudes.");
        }
        if (codigo == 400) {
            throw new SeguimientosException(Codigo.DATOS_INVALIDOS,
                    "El servidor de solicitudes ha rechazado los datos: " + cuerpo);
        }
        if (codigo == 401 || codigo == 403) {
            throw new SeguimientosException(Codigo.OPERACION_NO_PERMITIDA,
                    "El servidor de solicitudes no permite crear la solicitud: " + cuerpo);
        }
        throw new SeguimientosException(Codigo.SERVICIO_NO_DISPONIBLE, NO_DISPONIBLE);
    }

    private static String codificar(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8);
    }
}
