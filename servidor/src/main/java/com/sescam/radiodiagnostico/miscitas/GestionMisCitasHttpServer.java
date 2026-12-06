
package com.sescam.radiodiagnostico.miscitas;

import com.sescam.radiodiagnostico.autenticacion.AutenticacionServiceImpl;
import com.sescam.radiodiagnostico.autenticacion.IAutenticacionService;
import com.sescam.radiodiagnostico.autenticacion.Rol;
import com.sescam.radiodiagnostico.autenticacion.Sesion;
import com.sescam.radiodiagnostico.citas.ResultadoOperacion;
import com.sescam.radiodiagnostico.historial.IVinculoPaciente;
import com.sescam.radiodiagnostico.historial.VinculoPacienteEnMemoria;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.Optional;

/**
 * SERVIDOR HTTP DE MIS CITAS.
 * Iteracion 9 - RF02.
 *
 * Todas las operaciones exigen credenciales Basic de un usuario valido
 * (401 sin credenciales validas, 403 si el rol o el paciente no
 * corresponden):
 * - PACIENTE: solo puede consultar y gestionar las citas del paciente
 *   asociado a su usuario (IVinculoPaciente). El idPaciente de la
 *   peticion debe coincidir con el suyo; si no, 403.
 * - MEDICO: solo puede consultar (GET /miscitas/consultar) las citas
 *   del idPaciente indicado.
 * - Cualquier otro rol: 403.
 *
 * Los datos incorrectos o incompletos devuelven 400.
 */
public class GestionMisCitasHttpServer {

    private static GestionMisCitasServiceImpl servicio =
            new GestionMisCitasServiceImpl();

    // Guardar la referencia al servidor principal
    static HttpServer servidorPrincipal;

    // Crear el servidor utilizando el puerto indicado
    // El puerto 0 permite utilizar uno libre para las pruebas
    public static HttpServer crearServidor(int puerto) throws IOException {
        return crearServidor(puerto,
                new AutenticacionServiceImpl(),
                new VinculoPacienteEnMemoria());
    }

    // Crear el servidor con el servicio de autenticacion y los vinculos
    // usuario-paciente indicados (pruebas)
    public static HttpServer crearServidor(
            int puerto,
            IAutenticacionService autenticacion,
            IVinculoPaciente vinculos) throws IOException {

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress("localhost", puerto), 0);

        // -----------------------------------------
        // CONSULTAR MIS CITAS
        // -----------------------------------------

        servidor.createContext("/miscitas/consultar", exchange -> {

            if (!exchange.getRequestMethod().equals("GET")) {
                responder(exchange, 405, "Metodo no permitido");
                return;
            }

            try {
                HashMap<String, String> datos = leerParametros(exchange);

                Integer idPaciente = autorizar(exchange, datos,
                        autenticacion, vinculos, true);

                if (idPaciente == null) {
                    return;
                }

                responder(exchange, 200,
                        servicio.consultarMisCitas(idPaciente));

            } catch (Exception e) {
                responderError(exchange, e);
            }
        });

        // -----------------------------------------
        // CONFIRMAR CITA
        // -----------------------------------------

        servidor.createContext("/miscitas/confirmar", exchange -> {

            if (!exchange.getRequestMethod().equals("POST")) {
                responder(exchange, 405, "Metodo no permitido");
                return;
            }

            try {
                HashMap<String, String> datos = leerParametros(exchange);

                Integer idPaciente = autorizar(exchange, datos,
                        autenticacion, vinculos, false);

                if (idPaciente == null) {
                    return;
                }

                int idCita = Integer.parseInt(datos.get("idCita"));

                ResultadoOperacion resultado = servicio.confirmarCita(
                        idCita, idPaciente);

                responder(exchange,
                        resultado.isCorrecto() ? 200 : 400,
                        resultado.getMensaje());

            } catch (Exception e) {
                responderError(exchange, e);
            }
        });

        // -----------------------------------------
        // SOLICITAR CAMBIO DE CITA
        // -----------------------------------------

        servidor.createContext("/miscitas/cambio", exchange -> {

            if (!exchange.getRequestMethod().equals("POST")) {
                responder(exchange, 405, "Metodo no permitido");
                return;
            }

            try {
                HashMap<String, String> datos = leerParametros(exchange);

                Integer idPaciente = autorizar(exchange, datos,
                        autenticacion, vinculos, false);

                if (idPaciente == null) {
                    return;
                }

                int idCita = Integer.parseInt(datos.get("idCita"));
                String motivo = datos.get("motivo");

                ResultadoOperacion resultado =
                        servicio.solicitarCambioCita(
                                idCita, idPaciente, motivo);

                responder(exchange,
                        resultado.isCorrecto() ? 200 : 400,
                        resultado.getMensaje());

            } catch (Exception e) {
                responderError(exchange, e);
            }
        });

        // -----------------------------------------
        // CANCELAR CITA
        // -----------------------------------------

        servidor.createContext("/miscitas/cancelar", exchange -> {

            if (!exchange.getRequestMethod().equals("POST")) {
                responder(exchange, 405, "Metodo no permitido");
                return;
            }

            try {
                HashMap<String, String> datos = leerParametros(exchange);

                Integer idPaciente = autorizar(exchange, datos,
                        autenticacion, vinculos, false);

                if (idPaciente == null) {
                    return;
                }

                int idCita = Integer.parseInt(datos.get("idCita"));

                ResultadoOperacion resultado = servicio.cancelarCita(
                        idCita, idPaciente);

                responder(exchange,
                        resultado.isCorrecto() ? 200 : 400,
                        resultado.getMensaje());

            } catch (Exception e) {
                responderError(exchange, e);
            }
        });

        // Devolver el servidor sin arrancarlo
        return servidor;
    }

    // -----------------------------------------
    // EJECUTAR EL SERVIDOR
    // -----------------------------------------

    public static void main(String[] args) throws IOException {

        // Puerto 8082 para la aplicacion normal
        // Durante las pruebas se puede configurar otro puerto
        int puerto = Integer.getInteger("miscitas.puerto", 8082);

        servidorPrincipal = crearServidor(puerto);

        servidorPrincipal.start();

        System.out.println(
                "Servidor de mis citas iniciado en http://localhost:"
                + servidorPrincipal.getAddress().getPort());
    }

    // -----------------------------------------
    // AUTENTICACION Y AUTORIZACION
    // -----------------------------------------

    // Comprueba las credenciales y devuelve el paciente sobre el que se
    // puede operar. Si no se puede continuar, responde 401 o 403 y
    // devuelve null. Un idPaciente ausente o no numerico lanza una
    // excepcion (400 datos incorrectos).
    private static Integer autorizar(
            HttpExchange exchange,
            HashMap<String, String> datos,
            IAutenticacionService autenticacion,
            IVinculoPaciente vinculos,
            boolean permiteMedico) throws IOException {

        Sesion sesion = autenticar(exchange, autenticacion).orElse(null);

        if (sesion == null) {
            exchange.getResponseHeaders().set("WWW-Authenticate",
                    "Basic realm=\"miscitas\", charset=\"UTF-8\"");
            responder(exchange, 401, "Credenciales incorrectas.");
            return null;
        }

        int solicitado = Integer.parseInt(datos.get("idPaciente").trim());

        if (sesion.rol() == Rol.PACIENTE) {

            Optional<String> propio =
                    vinculos.idPacienteDe(sesion.identificador());

            if (propio.isEmpty()) {
                responder(exchange, 403,
                        "Tu usuario no tiene un paciente asociado.");
                return null;
            }

            if (Integer.parseInt(propio.get()) != solicitado) {
                responder(exchange, 403,
                        "Solo puedes acceder a tus propias citas.");
                return null;
            }

            return solicitado;
        }

        if (permiteMedico && sesion.rol() == Rol.MEDICO) {
            return solicitado;
        }

        responder(exchange, 403,
                "Tu rol no puede realizar esta operacion.");
        return null;
    }

    // Lee la cabecera Authorization (Basic usuario:clave) y la valida
    private static Optional<Sesion> autenticar(
            HttpExchange exchange,
            IAutenticacionService autenticacion) {

        String cabecera = exchange.getRequestHeaders()
                .getFirst("Authorization");

        if (cabecera == null
                || !cabecera.regionMatches(true, 0, "Basic ", 0, 6)) {
            return Optional.empty();
        }

        byte[] contenido;

        try {
            contenido = Base64.getDecoder()
                    .decode(cabecera.substring(6).trim());
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }

        char[] clave = null;

        try {
            String texto = new String(contenido, StandardCharsets.UTF_8);
            int separador = texto.indexOf(':');

            if (separador <= 0) {
                return Optional.empty();
            }

            clave = texto.substring(separador + 1).toCharArray();

            return autenticacion.iniciarSesion(
                    texto.substring(0, separador), clave);

        } finally {
            Arrays.fill(contenido, (byte) 0);

            if (clave != null) {
                Arrays.fill(clave, '\0');
            }
        }
    }

    // -----------------------------------------
    // LEER PARAMETROS GET O POST
    // -----------------------------------------

    private static HashMap<String, String> leerParametros(
            HttpExchange exchange) throws IOException {

        String texto;

        if (exchange.getRequestMethod().equals("GET")) {

            texto = exchange.getRequestURI().getRawQuery();

        } else {

            texto = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8);
        }

        HashMap<String, String> datos = new HashMap<>();

        if (texto == null || texto.isEmpty()) {
            return datos;
        }

        for (String parametro : texto.split("&")) {

            String[] partes = parametro.split("=", 2);

            if (partes.length == 2) {

                String clave = URLDecoder.decode(
                        partes[0], StandardCharsets.UTF_8);

                String valor = URLDecoder.decode(
                        partes[1], StandardCharsets.UTF_8);

                datos.put(clave, valor);
            }
        }

        return datos;
    }

    // -----------------------------------------
    // RESPONDER A UN ERROR
    // -----------------------------------------

    // 503 si falla la conexion con el servidor de citas,
    // 400 si los datos recibidos no son correctos
    private static void responderError(HttpExchange exchange,
                                       Exception e)
            throws IOException {

        if (e instanceof IllegalStateException) {
            responder(exchange, 503, e.getMessage());
        } else {
            responder(exchange, 400, "Datos incorrectos");
        }
    }

    // -----------------------------------------
    // ENVIAR RESPUESTA HTTP
    // -----------------------------------------

    private static void responder(HttpExchange exchange,
                                  int codigo, String mensaje)
            throws IOException {

        byte[] respuesta = mensaje.getBytes(
                StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type", "text/plain; charset=UTF-8");

        exchange.sendResponseHeaders(codigo, respuesta.length);

        try (OutputStream salida = exchange.getResponseBody()) {
            salida.write(respuesta);
        }
    }
}
