package com.sescam.radiodiagnostico.autenticacion;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * CUENTA DE SERVICIO PARA LAS LLAMADAS ENTRE SERVIDORES.
 *
 * Los servidores de citas y agendas exigen credenciales. Cuando otro
 * servidor necesita consultarlos o modificarlos por su cuenta (por
 * ejemplo, la lista de espera al asignar una cita), envia la cabecera
 * Authorization de esta cuenta.
 *
 * Por defecto es el usuario administrativo de demostracion. Se puede
 * cambiar con las propiedades del sistema servicio.usuario y
 * servicio.clave.
 */
public final class CredencialesServicio {

    private static final String USUARIO_POR_DEFECTO = "administrativo.demo";
    private static final String CLAVE_POR_DEFECTO = "demo";

    private CredencialesServicio() {
    }

    // Valor de la cabecera Authorization de la cuenta de servicio
    public static String cabecera() {
        return cabecera(
                System.getProperty("servicio.usuario", USUARIO_POR_DEFECTO),
                System.getProperty("servicio.clave", CLAVE_POR_DEFECTO));
    }

    // Valor de la cabecera Authorization de un usuario y una clave
    public static String cabecera(String usuario, String clave) {
        return "Basic " + Base64.getEncoder().encodeToString(
                (usuario + ":" + clave).getBytes(StandardCharsets.UTF_8));
    }
}
