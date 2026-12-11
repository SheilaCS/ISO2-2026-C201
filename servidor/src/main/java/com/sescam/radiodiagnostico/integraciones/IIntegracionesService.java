package com.sescam.radiodiagnostico.integraciones;

import java.util.List;
import java.util.Optional;

/**
 * Operaciones de configuración de integraciones (CDU22, RF20).
 */
public interface IIntegracionesService {

    ConfiguracionIntegracion guardar(
            SistemaExterno sistema,
            String url,
            boolean activa);

    Optional<ConfiguracionIntegracion> consultar(
            SistemaExterno sistema);

    List<ConfiguracionIntegracion> listar();

    ConfiguracionIntegracion cambiarEstado(
            SistemaExterno sistema,
            boolean activa);
}