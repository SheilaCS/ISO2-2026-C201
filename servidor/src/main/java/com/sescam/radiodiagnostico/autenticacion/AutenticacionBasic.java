package com.sescam.radiodiagnostico.autenticacion;

import com.sun.net.httpserver.HttpExchange;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Optional;

/**
 * LECTURA DE LA CABECERA "Authorization: Basic usuario:clave".
 *
 * Utilidad comun de los servidores HTTP que exigen credenciales.
 * Devuelve la sesion del usuario si las credenciales son validas y
 * un Optional vacio si falta la cabecera, esta mal formada o las
 * credenciales no son correctas.
 */
public final class AutenticacionBasic {

    // Resultado de comprobar el acceso a un servidor de personal
    public enum Acceso {
        PERMITIDO, NO_AUTENTICADO, PROHIBIDO
    }

    private AutenticacionBasic() {
    }

    /**
     * Comprueba el acceso a los servidores de citas y agendas.
     *
     * - ADMINISTRATIVO: puede consultar y modificar.
     * - MEDICO: solo puede consultar (peticiones de lectura).
     * - Cualquier otro rol: acceso prohibido.
     *
     * Si faltan las credenciales o no son validas, anade la cabecera
     * WWW-Authenticate con el realm indicado a la respuesta.
     */
    public static Acceso comprobarPersonal(
            HttpExchange peticion,
            IAutenticacionService autenticacion,
            String realm,
            boolean lectura) {

        Sesion sesion = autenticar(peticion, autenticacion).orElse(null);

        if (sesion == null) {
            peticion.getResponseHeaders().set("WWW-Authenticate",
                    "Basic realm=\"" + realm + "\", charset=\"UTF-8\"");
            return Acceso.NO_AUTENTICADO;
        }

        if (sesion.rol() == Rol.ADMINISTRATIVO
                || (lectura && sesion.rol() == Rol.MEDICO)) {
            return Acceso.PERMITIDO;
        }

        return Acceso.PROHIBIDO;
    }

    public static Optional<Sesion> autenticar(
            HttpExchange peticion,
            IAutenticacionService autenticacion) {

        String cabecera = peticion.getRequestHeaders()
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
}
