package com.sescam.radiodiagnostico.estadisticasglobales;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FuentesEstadisticasGlobalesHttp
        implements IFuentesEstadisticasGlobales {

    private final HttpClient cliente;

    private final String urlSeguridad;
    private final String urlRoles;
    private final String urlEstadisticas;
    private final String urlInformes;

    private final String medicos;

    public FuentesEstadisticasGlobalesHttp() {

        this(
            "http://127.0.0.1:8087/seguridad",
            "http://127.0.0.1:8091/roles",
            "http://127.0.0.1:8098/estadisticas",
            "http://127.0.0.1:8097/informes-operativos",
            System.getProperty("estadisticasglobales.medicos", "")
        );
    }

    public FuentesEstadisticasGlobalesHttp(
            String urlSeguridad,
            String urlRoles,
            String urlEstadisticas,
            String urlInformes,
            String medicos) {

        this.urlSeguridad = urlSeguridad;
        this.urlRoles = urlRoles;
        this.urlEstadisticas = urlEstadisticas;
        this.urlInformes = urlInformes;
        this.medicos = medicos;

        cliente = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    // IT10: comprobar el rol del usuario.
    @Override
    public boolean esAdministrador(String autorizacion) {

        if (autorizacion == null
                || !autorizacion.regionMatches(
                        true, 0, "Basic ", 0, 6)) {

            return false;
        }

        try {

            String credenciales = new String(
                    Base64.getDecoder().decode(
                            autorizacion.substring(6).trim()),
                    StandardCharsets.UTF_8);

            int separador = credenciales.indexOf(':');

            if (separador <= 0) {

                return false;
            }

            String usuario = credenciales.substring(
                    0, separador);

            String respuesta = consultar(
                    urlRoles + "/usuarios?usuario="
                    + codificar(usuario),
                    autorizacion);

            Map<String, String> datos =
                    leerFormulario(respuesta);

            return "ADMINISTRADOR".equals(
                    datos.get("rol"));

        } catch (IllegalArgumentException
                | SecurityException e) {

            return false;
        }
    }

    // IT19: estadísticas médicas globales.
    @Override
    public EstadisticasMedicas obtenerEstadisticasMedicas(
            String autorizacion,
            LocalDate desde,
            LocalDate hasta) {

        String respuesta = consultar(
                urlEstadisticas + "/globales"
                + periodo(desde, hasta),
                autorizacion);

        Map<String, String> datos =
                leerFormulario(respuesta);

        return new EstadisticasMedicas(
                entero(datos, "totalSolicitudes"),
                entero(datos, "realizadas"),
                entero(datos, "conIncidencia"));
    }

    // IT20: ocupación de los médicos indicados.
    @Override
    public Ocupacion obtenerOcupacion(
            String autorizacion,
            LocalDate desde,
            LocalDate hasta) {

        if (medicos == null || medicos.isBlank()) {

            // Sin médicos configurados el informe sigue siendo válido:
            // la ocupación se indica como no calculada.
            return new Ocupacion(
                    0,
                    0,
                    0.0,
                    "SIN_MEDICOS_CONFIGURADOS",
                    "NO_CALCULADA (use -Destadisticasglobales.medicos=1,2)");
        }

        String respuesta = consultar(
                urlInformes + "/globales/ocupacion"
                + periodo(desde, hasta)
                + "&medicos=" + codificar(medicos),
                autorizacion);

        Map<String, String> datos =
                leerFormulario(respuesta);

        return new Ocupacion(
                entero(datos, "totalHorarios"),
                entero(datos, "totalOcupados"),
                decimal(datos, "porcentaje"),
                obligatorio(datos, "alcance"),
                obligatorio(datos, "metodo"));
    }

    // IT20: cancelaciones de citas.
    @Override
    public Cancelaciones obtenerCancelaciones(
            String autorizacion,
            LocalDate desde,
            LocalDate hasta) {

        String respuesta = consultar(
                urlInformes + "/globales/cancelaciones"
                + periodo(desde, hasta),
                autorizacion);

        Map<String, String> datos =
                leerFormulario(respuesta);

        return new Cancelaciones(
                entero(datos, "total"),
                entero(datos, "canceladas"),
                entero(datos, "cambiosSolicitados"));
    }

    // IT20 e IT15: tiempos de espera actuales.
    @Override
    public Esperas obtenerEsperas(String autorizacion) {

        String respuesta = consultar(
                urlInformes + "/globales/esperas",
                autorizacion);

        Map<String, String> datos =
                leerFormulario(respuesta);

        return new Esperas(
                LocalDate.parse(
                        obligatorio(datos, "fecha")),
                entero(datos, "total"),
                decimal(datos, "mediaDias"),
                entero(datos, "maximoDias"));
    }

    // IT11: consultar los registros de auditoría.
    @Override
    public List<String> obtenerAuditoria(
            String autorizacion) {

        String respuesta = consultar(
                urlSeguridad + "/logs",
                autorizacion);

        List<String> registros = new ArrayList<>();

        if (respuesta.isBlank()
                || respuesta.strip().equals(
                        "No hay registros de auditoría.")) {

            return registros;
        }

        for (String linea : respuesta.split("\\R")) {

            if (!linea.isBlank()) {

                registros.add(linea);
            }
        }

        return registros;
    }

    // Construir los parámetros del periodo.
    private String periodo(
            LocalDate desde,
            LocalDate hasta) {

        return "?desde=" + desde
                + "&hasta=" + hasta;
    }

    // Realizar una petición HTTP GET.
    private String consultar(
            String url,
            String autorizacion) {

        HttpRequest.Builder peticion =
                HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(10))
                        .GET();

        if (autorizacion != null
                && !autorizacion.isBlank()) {

            peticion.header(
                    "Authorization", autorizacion);
        }

        try {

            HttpResponse<String> respuesta =
                    cliente.send(
                        peticion.build(),
                        HttpResponse.BodyHandlers.ofString(
                                StandardCharsets.UTF_8));

            if (respuesta.statusCode() == 401
                    || respuesta.statusCode() == 403) {

                throw new SecurityException(
                        "Acceso denegado al servicio: " + url);
            }

            if (respuesta.statusCode() != 200) {

                throw new IllegalStateException(
                        "Error HTTP "
                        + respuesta.statusCode()
                        + " al consultar " + url);
            }

            return respuesta.body();

        } catch (IOException e) {

            throw new IllegalStateException(
                    "No se puede conectar con " + url, e);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Consulta interrumpida", e);
        }
    }

    // Convertir la respuesta HTTP en un mapa.
    private Map<String, String> leerFormulario(
            String respuesta) {

        Map<String, String> datos = new HashMap<>();

        for (String parte : respuesta.strip().split("&")) {

            String[] par = parte.split("=", 2);

            if (par.length == 2) {

                datos.put(
                        URLDecoder.decode(
                                par[0],
                                StandardCharsets.UTF_8),

                        URLDecoder.decode(
                                par[1],
                                StandardCharsets.UTF_8));
            }
        }

        return datos;
    }

    private String obligatorio(
            Map<String, String> datos,
            String clave) {

        String valor = datos.get(clave);

        if (valor == null || valor.isBlank()) {

            throw new IllegalStateException(
                    "Falta el campo " + clave
                    + " en la respuesta del servidor");
        }

        return valor;
    }

    private int entero(
            Map<String, String> datos,
            String clave) {

        try {

            return Integer.parseInt(
                    obligatorio(datos, clave));

        } catch (NumberFormatException e) {

            throw new IllegalStateException(
                    "Valor incorrecto para " + clave, e);
        }
    }

    private double decimal(
            Map<String, String> datos,
            String clave) {

        try {

            double valor = Double.parseDouble(
                    obligatorio(datos, clave));

            if (!Double.isFinite(valor)) {

                throw new IllegalStateException(
                        "Valor incorrecto para " + clave);
            }

            return valor;

        } catch (NumberFormatException e) {

            throw new IllegalStateException(
                    "Valor incorrecto para " + clave, e);
        }
    }

    private String codificar(String texto) {

        return URLEncoder.encode(
                texto, StandardCharsets.UTF_8);
    }
}