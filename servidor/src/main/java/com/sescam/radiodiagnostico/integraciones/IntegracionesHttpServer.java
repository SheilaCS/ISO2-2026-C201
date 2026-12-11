package com.sescam.radiodiagnostico.integraciones;

import com.sescam.radiodiagnostico.autenticacion.AutenticacionServiceImpl;
import com.sescam.radiodiagnostico.autenticacion.IAutenticacionService;
import com.sescam.radiodiagnostico.autenticacion.Rol;
import com.sescam.radiodiagnostico.autenticacion.Sesion;
import com.sescam.radiodiagnostico.roles.IRolesService;
import com.sescam.radiodiagnostico.roles.Permiso;
import com.sescam.radiodiagnostico.roles.RepositorioRolesEnMemoria;
import com.sescam.radiodiagnostico.roles.RolesServiceImpl;
import com.sescam.radiodiagnostico.seguridad.ISeguridadService;
import com.sescam.radiodiagnostico.seguridad.SeguridadServiceImpl;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Servidor HTTP de configuración de integraciones (CDU22, RF20).
 */
public final class IntegracionesHttpServer {

    private static final int MAX_CUERPO = 16_384;

    private IntegracionesHttpServer() {
    }

    public static HttpServer crearServidor(int puerto) throws IOException {
        IRolesService roles =
                new RolesServiceImpl(new RepositorioRolesEnMemoria());

        return crearServidor(
                puerto,
                new IntegracionesServiceImpl(),
                new AutenticacionServiceImpl(),
                roles,
                new SeguridadServiceImpl(roles));
    }

    /**
     * Permite inyectar los servicios para las pruebas.
     * El llamador debe iniciar y detener el servidor.
     */
    public static HttpServer crearServidor(
            int puerto,
            IIntegracionesService servicio,
            IAutenticacionService autenticacion,
            IRolesService roles,
            ISeguridadService auditoria) throws IOException {

        Objects.requireNonNull(servicio);
        Objects.requireNonNull(autenticacion);
        Objects.requireNonNull(roles);
        Objects.requireNonNull(auditoria);

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", puerto), 0);

        servidor.createContext("/integraciones", peticion -> {
            try {
                atender(peticion, servicio, autenticacion, roles, auditoria);
            } catch (IllegalArgumentException e) {
                responder(peticion, 400, "error=" + codificar(e.getMessage()));
            } catch (IllegalStateException e) {
                responder(peticion, 409, "error=" + codificar(e.getMessage()));
            } catch (Exception e) {
                responder(peticion, 500, "error=Error+interno+del+servidor.");
            } finally {
                peticion.close();
            }
        });

        return servidor;
    }

    private static void atender(
            HttpExchange peticion,
            IIntegracionesService servicio,
            IAutenticacionService autenticacion,
            IRolesService roles,
            ISeguridadService auditoria) throws IOException {

        Optional<Sesion> sesion = autenticar(peticion, autenticacion);

        if (sesion.isEmpty()) {
            peticion.getResponseHeaders().set(
                    "WWW-Authenticate", "Basic realm=\"integraciones\"");
            responder(peticion, 401, "error=Credenciales+incorrectas.");
            return;
        }

        String usuario = sesion.orElseThrow().identificador();

        if (roles.consultarRol(usuario) != Rol.ADMINISTRADOR
                || !roles.tienePermiso(
                        usuario, Permiso.CONFIGURAR_PARAMETROS)) {
            responder(peticion, 403, "error=Acceso+no+autorizado.");
            return;
        }

        String ruta = peticion.getRequestURI().getPath();
        String metodo = peticion.getRequestMethod();

        if (!ruta.equals("/integraciones")
                && !ruta.equals("/integraciones/estado")
                && !ruta.equals("/integraciones/comprobar")
                && !ruta.equals("/integraciones/auditoria")) {
            responder(peticion, 404, "error=Ruta+no+encontrada.");
            return;
        }

        if (ruta.equals("/integraciones/auditoria")) {
            if (!metodo.equals("GET")) {
                metodoNoPermitido(peticion, "GET");
                return;
            }

            if (!roles.tienePermiso(
                    usuario, Permiso.CONSULTAR_AUDITORIA)) {
                responder(peticion, 403, "error=Sin+permiso+de+auditoria.");
                return;
            }

            String registros = auditoria.consultarLogs().stream()
                    .map(linea -> "registro=" + codificar(linea))
                    .collect(Collectors.joining("\n"));

            responder(peticion, 200, registros);
            return;
        }

        if (ruta.equals("/integraciones") && metodo.equals("GET")) {
            Map<String, String> parametros =
                    parsear(peticion.getRequestURI().getRawQuery());

            if (parametros.containsKey("sistema")) {
                SistemaExterno sistema =
                        leerSistema(parametros.get("sistema"));

                Optional<ConfiguracionIntegracion> configuracion =
                        servicio.consultar(sistema);

                if (configuracion.isEmpty()) {
                    responder(peticion, 404,
                            "error=Sistema+sin+configuracion.");
                    return;
                }

                responder(peticion, 200,
                        formatear(configuracion.orElseThrow()));
            } else {
                String listado = servicio.listar().stream()
                        .map(IntegracionesHttpServer::formatear)
                        .collect(Collectors.joining("\n"));

                responder(peticion, 200, listado);
            }
            return;
        }

        if (!metodo.equals("POST")) {
            metodoNoPermitido(
                    peticion,
                    ruta.equals("/integraciones") ? "GET, POST" : "POST");
            return;
        }

        String tipo = peticion.getRequestHeaders().getFirst("Content-Type");
        String tipoBase = tipo == null ? ""
                : tipo.split(";", 2)[0].strip();

        if (!tipoBase.equalsIgnoreCase(
                "application/x-www-form-urlencoded")) {
            responder(peticion, 415,
                    "error=Se+requiere+un+formulario.");
            return;
        }

        byte[] cuerpo = peticion.getRequestBody()
                .readNBytes(MAX_CUERPO + 1);

        if (cuerpo.length > MAX_CUERPO) {
            responder(peticion, 413,
                    "error=Peticion+demasiado+grande.");
            return;
        }

        Map<String, String> datos = parsear(
                new String(cuerpo, StandardCharsets.UTF_8));

        SistemaExterno sistema = leerSistema(datos.get("sistema"));

        if (ruta.equals("/integraciones/comprobar")) {
            Optional<ConfiguracionIntegracion> configuracion =
                    servicio.consultar(sistema);

            if (configuracion.isEmpty()) {
                responder(peticion, 404,
                        "error=Sistema+sin+configuracion.");
                return;
            }

            ComprobadorConexionHttp.Resultado resultado =
                    new ComprobadorConexionHttp().comprobar(
                            configuracion.orElseThrow());

            auditoria.registrarAuditoria(
                    usuario,
                    "COMPROBAR_INTEGRACION",
                    "sistema=" + sistema.name()
                            + ", disponible=" + resultado.disponible()
                            + ", codigoHttp=" + resultado.codigoHttp());

            responder(peticion, 200,
                    "disponible=" + resultado.disponible()
                            + "&codigoHttp=" + resultado.codigoHttp()
                            + "&mensaje=" + codificar(resultado.mensaje()));
            return;
        }

        boolean activa = leerEstado(datos.get("activa"));

        ConfiguracionIntegracion resultado;
        String accion;

        if (ruta.equals("/integraciones/estado")) {
            resultado = servicio.cambiarEstado(sistema, activa);
            accion = "CAMBIAR_ESTADO_INTEGRACION";
        } else {
            resultado = servicio.guardar(
                    sistema, datos.get("url"), activa);
            accion = "GUARDAR_INTEGRACION";
        }

        auditoria.registrarAuditoria(
                usuario,
                accion,
                "sistema=" + sistema.name() + ", activa=" + activa);

        responder(peticion, 200, formatear(resultado));
    }

    private static Optional<Sesion> autenticar(
            HttpExchange peticion,
            IAutenticacionService autenticacion) {

        String cabecera =
                peticion.getRequestHeaders().getFirst("Authorization");

        if (cabecera == null
                || !cabecera.regionMatches(true, 0, "Basic ", 0, 6)) {
            return Optional.empty();
        }

        byte[] bytes;

        try {
            bytes = Base64.getDecoder().decode(
                    cabecera.substring(6).strip());
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }

        char[] clave = null;

        try {
            String credenciales = new String(
                    bytes, StandardCharsets.UTF_8);

            int separador = credenciales.indexOf(':');

            if (separador <= 0) {
                return Optional.empty();
            }

            String usuario = credenciales.substring(0, separador);
            clave = credenciales.substring(separador + 1).toCharArray();

            return autenticacion.iniciarSesion(usuario, clave);
        } finally {
            Arrays.fill(bytes, (byte) 0);

            if (clave != null) {
                Arrays.fill(clave, '\0');
            }
        }
    }

    private static SistemaExterno leerSistema(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException(
                    "El sistema externo es obligatorio.");
        }

        try {
            return SistemaExterno.valueOf(texto.strip());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "El sistema externo no es válido.");
        }
    }

    private static boolean leerEstado(String texto) {
        if ("true".equals(texto)) {
            return true;
        }

        if ("false".equals(texto)) {
            return false;
        }

        throw new IllegalArgumentException(
                "El estado debe ser true o false.");
    }

    private static Map<String, String> parsear(String texto) {
        Map<String, String> datos = new LinkedHashMap<>();

        if (texto == null || texto.isEmpty()) {
            return datos;
        }

        for (String parte : texto.split("&", -1)) {
            String[] pareja = parte.split("=", 2);

            if (pareja.length != 2) {
                throw new IllegalArgumentException(
                        "El formulario no es válido.");
            }

            String clave = URLDecoder.decode(
                    pareja[0], StandardCharsets.UTF_8);

            String valor = URLDecoder.decode(
                    pareja[1], StandardCharsets.UTF_8);

            if (datos.putIfAbsent(clave, valor) != null) {
                throw new IllegalArgumentException(
                        "Hay parámetros repetidos.");
            }
        }

        return datos;
    }

    private static String formatear(
            ConfiguracionIntegracion configuracion) {

        return "sistema=" + configuracion.sistema().name()
                + "&url=" + codificar(configuracion.url())
                + "&activa=" + configuracion.activa();
    }

    private static String codificar(String texto) {
        return URLEncoder.encode(
                texto == null ? "" : texto,
                StandardCharsets.UTF_8);
    }

    private static void metodoNoPermitido(
            HttpExchange peticion,
            String permitidos) throws IOException {

        peticion.getResponseHeaders().set("Allow", permitidos);
        responder(peticion, 405, "error=Metodo+no+permitido.");
    }

    private static void responder(
            HttpExchange peticion,
            int codigo,
            String texto) throws IOException {

        byte[] contenido = texto.getBytes(StandardCharsets.UTF_8);

        peticion.getResponseHeaders().set(
                "Content-Type", "text/plain; charset=UTF-8");

        peticion.getResponseHeaders().set(
                "Cache-Control", "no-store");

        if (contenido.length == 0) {
            peticion.sendResponseHeaders(codigo, -1);
            return;
        }

        peticion.sendResponseHeaders(codigo, contenido.length);
        peticion.getResponseBody().write(contenido);
    }

    public static void main(String[] args) throws IOException {
        int puerto = Integer.getInteger(
                "integraciones.puerto", 8100);

        HttpServer servidor = crearServidor(puerto);
        servidor.start();

        System.out.println(
                "Integraciones: http://127.0.0.1:"
                        + servidor.getAddress().getPort()
                        + "/integraciones");
    }
}