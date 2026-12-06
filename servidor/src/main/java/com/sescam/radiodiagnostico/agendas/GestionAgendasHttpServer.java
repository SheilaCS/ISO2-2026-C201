
package com.sescam.radiodiagnostico.agendas;

import com.sescam.radiodiagnostico.autenticacion.AutenticacionBasic;
import com.sescam.radiodiagnostico.autenticacion.AutenticacionServiceImpl;
import com.sescam.radiodiagnostico.autenticacion.IAutenticacionService;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;

/**
 * SERVIDOR HTTP DE AGENDAS.
 * Iteracion 6 - RF14.
 *
 * Todas las operaciones exigen credenciales Basic: 401 sin credenciales
 * validas y 403 si el rol no tiene acceso. Los administrativos pueden
 * consultar y modificar; los medicos solo consultar (GET). Los demas
 * servidores usan la cuenta de servicio (CredencialesServicio).
 */
public class GestionAgendasHttpServer {

    private static GestionAgendasServiceImpl servicio =
            new GestionAgendasServiceImpl();

    // Guardar la referencia al servidor principal
    static HttpServer servidorPrincipal;

    // Crear el servidor utilizando el puerto indicado
    // El puerto 0 permite utilizar uno libre para las pruebas
    public static HttpServer crearServidor(int puerto) throws IOException {
        return crearServidor(puerto, new AutenticacionServiceImpl());
    }

    // Crear el servidor con la autenticacion indicada (pruebas)
    public static HttpServer crearServidor(
            int puerto,
            IAutenticacionService autenticacion) throws IOException {

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress("localhost", puerto), 0);

        // -----------------------------------------
        // CREAR HORARIO
        // -----------------------------------------

        servidor.createContext("/agendas/crear", exchange -> {

            if (!exchange.getRequestMethod().equals("POST")) {
                responder(exchange, 405, "Metodo no permitido");
                return;
            }

            if (!acceso(exchange, autenticacion)) {
                return;
            }

            try {
                HashMap<String, String> datos = leerParametros(exchange);

                int idMedico = Integer.parseInt(datos.get("idMedico"));
                LocalDate fecha = LocalDate.parse(datos.get("fecha"));
                LocalTime inicio = LocalTime.parse(datos.get("inicio"));
                LocalTime fin = LocalTime.parse(datos.get("fin"));

                boolean correcto = servicio.crearHorario(
                        idMedico, fecha, inicio, fin);

                responder(exchange, correcto ? 200 : 400,
                        correcto ? "Horario creado correctamente"
                                 : "No se pudo crear el horario");

            } catch (Exception e) {
                responder(exchange, 400, "Datos incorrectos");
            }
        });

        // -----------------------------------------
        // CONSULTAR AGENDA
        // -----------------------------------------

        servidor.createContext("/agendas/consultar", exchange -> {

            if (!exchange.getRequestMethod().equals("GET")) {
                responder(exchange, 405, "Metodo no permitido");
                return;
            }

            if (!acceso(exchange, autenticacion)) {
                return;
            }

            try {
                HashMap<String, String> datos = leerParametros(exchange);

                int idMedico = Integer.parseInt(datos.get("idMedico"));

                responder(exchange, 200,
                        servicio.consultarAgenda(idMedico));

            } catch (Exception e) {
                responder(exchange, 400, "Datos incorrectos");
            }
        });

        // -----------------------------------------
        // MODIFICAR HORARIO
        // -----------------------------------------

        servidor.createContext("/agendas/modificar", exchange -> {

            if (!exchange.getRequestMethod().equals("POST")) {
                responder(exchange, 405, "Metodo no permitido");
                return;
            }

            if (!acceso(exchange, autenticacion)) {
                return;
            }

            try {
                HashMap<String, String> datos = leerParametros(exchange);

                int idHorario = Integer.parseInt(datos.get("idHorario"));
                LocalDate fecha = LocalDate.parse(datos.get("fecha"));
                LocalTime inicio = LocalTime.parse(datos.get("inicio"));
                LocalTime fin = LocalTime.parse(datos.get("fin"));

                boolean correcto = servicio.modificarHorario(
                        idHorario, fecha, inicio, fin);

                responder(exchange, correcto ? 200 : 400,
                        correcto ? "Horario modificado correctamente"
                                 : "No se pudo modificar el horario");

            } catch (Exception e) {
                responder(exchange, 400, "Datos incorrectos");
            }
        });

        // -----------------------------------------
        // ELIMINAR HORARIO
        // -----------------------------------------

        servidor.createContext("/agendas/eliminar", exchange -> {

            if (!exchange.getRequestMethod().equals("POST")) {
                responder(exchange, 405, "Metodo no permitido");
                return;
            }

            if (!acceso(exchange, autenticacion)) {
                return;
            }

            try {
                HashMap<String, String> datos = leerParametros(exchange);

                int idHorario = Integer.parseInt(datos.get("idHorario"));

                boolean correcto = servicio.eliminarHorario(idHorario);

                responder(exchange, correcto ? 200 : 400,
                        correcto ? "Horario eliminado correctamente"
                                 : "No se pudo eliminar el horario");

            } catch (Exception e) {
                responder(exchange, 400, "Datos incorrectos");
            }
        });

        // Devolver el servidor sin arrancarlo
        return servidor;
    }

    // -----------------------------------------
    // EJECUTAR EL SERVIDOR
    // -----------------------------------------

    public static void main(String[] args) throws IOException {

        // Puerto 8081 para la aplicacion normal
        // Durante las pruebas se puede configurar otro puerto
        int puerto = Integer.getInteger("agendas.puerto", 8081);

        servidorPrincipal = crearServidor(puerto);

        servidorPrincipal.start();

        System.out.println(
                "Servidor de agendas iniciado en http://localhost:"
                + servidorPrincipal.getAddress().getPort());
    }

    // -----------------------------------------
    // AUTENTICACION Y AUTORIZACION
    // -----------------------------------------

    // Comprueba las credenciales. Si no hay acceso, responde 401 o 403
    // y devuelve false.
    private static boolean acceso(
            HttpExchange exchange,
            IAutenticacionService autenticacion) throws IOException {

        AutenticacionBasic.Acceso acceso =
                AutenticacionBasic.comprobarPersonal(
                        exchange, autenticacion, "agendas",
                        exchange.getRequestMethod().equals("GET"));

        if (acceso == AutenticacionBasic.Acceso.NO_AUTENTICADO) {
            responder(exchange, 401, "Credenciales incorrectas.");
            return false;
        }

        if (acceso == AutenticacionBasic.Acceso.PROHIBIDO) {
            responder(exchange, 403,
                    "Tu rol no puede realizar esta operacion.");
            return false;
        }

        return true;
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
