package com.sescam.radiodiagnostico.autenticacion;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

/**
 * Servidor HTTP del inicio de sesión (CDU1, RF01).
 *
 * POST /autenticacion/login -> comprobar las credenciales (HTTP Basic)
 *
 * Responde 200 con "identificador=...\nrol=..." si son correctas y
 * 401 si no lo son. El cliente ya no usa las clases del servidor:
 * solo habla con él por HTTP.
 */
public class AutenticacionHttpHandler implements HttpHandler {

    public static final String RUTA_LOGIN = "/autenticacion/login";

    private final IAutenticacionService autenticacion;

    public AutenticacionHttpHandler(IAutenticacionService autenticacion) {
        this.autenticacion = autenticacion;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            String ruta = exchange.getRequestURI().getPath();

            if (!RUTA_LOGIN.equals(ruta)) {
                enviarRespuesta(exchange, 404, "No encontrado");
                return;
            }

            if (!"POST".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", "POST");
                enviarRespuesta(exchange, 405, "Método no permitido");
                return;
            }

            Optional<Sesion> sesion =
                    AutenticacionBasic.autenticar(exchange, autenticacion);

            if (sesion.isEmpty()) {
                exchange.getResponseHeaders().set("WWW-Authenticate",
                        "Basic realm=\"login\", charset=\"UTF-8\"");
                enviarRespuesta(exchange, 401, "Credenciales incorrectas");
                return;
            }

            enviarRespuesta(exchange, 200,
                    "identificador=" + sesion.get().identificador()
                            + "\nrol=" + sesion.get().rol().name());
        } catch (RuntimeException e) {
            enviarRespuesta(exchange, 500, "Error interno del servidor");
        } finally {
            exchange.close();
        }
    }

    private void enviarRespuesta(HttpExchange exchange, int codigo, String mensaje)
            throws IOException {
        byte[] respuesta = mensaje.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(codigo, respuesta.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(respuesta);
        }
    }

    public static HttpServer crearServidor(int puerto) throws IOException {
        return crearServidor(puerto, new AutenticacionServiceImpl());
    }

    public static HttpServer crearServidor(int puerto, IAutenticacionService autenticacion)
            throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", puerto), 0);
        server.createContext("/autenticacion", new AutenticacionHttpHandler(autenticacion));
        return server;
    }

    public static void main(String[] args) throws Exception {
        HttpServer server = crearServidor(Integer.getInteger("autenticacion.puerto", 8101));
        server.start();
        System.out.println("Autenticación: http://127.0.0.1:"
                + server.getAddress().getPort() + RUTA_LOGIN);
    }
}
