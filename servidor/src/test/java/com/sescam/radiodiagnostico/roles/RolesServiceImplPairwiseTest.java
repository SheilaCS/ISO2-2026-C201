package com.sescam.radiodiagnostico.roles;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.sescam.radiodiagnostico.autenticacion.Rol;

/**
 * Casos de prueba del CDU10 diseñados con clases de equivalencia y pairwise.
 * Los valores válidos se combinan por pairwise y cada valor no válido se
 * prueba por separado. La tabla de casos está en la wiki, página "Iteración 10".
 */
@DisplayName("CDU10 · Servidor · RolesServiceImpl (pairwise)")
class RolesServiceImplPairwiseTest {

    private RolesServiceImpl servicio;

    @BeforeEach
    void setUp() {
        servicio = new RolesServiceImpl(new RepositorioRolesEnMemoria());
    }

    // ---------- cambiarRol(administrador, usuario, nuevoRol) ----------

    @ParameterizedTest(name = "CR{0}. {2} cambia «{1}» a {3}")
    @CsvSource(delimiter = ';', value = {
        "1; medico.demo;         admin.demo;          PACIENTE",
        "2; '  paciente.demo  '; administrativo.demo; PACIENTE",
        "3; medico.demo;         administrativo.demo; MEDICO",
        "4; '  paciente.demo  '; admin.demo;          MEDICO",
        "5; medico.demo;         admin.demo;          ADMINISTRATIVO",
        "6; '  paciente.demo  '; administrativo.demo; ADMINISTRATIVO",
        "7; medico.demo;         administrativo.demo; ADMINISTRADOR",
        "8; '  paciente.demo  '; admin.demo;          ADMINISTRADOR"
    })
    @DisplayName("CR1-CR8. Combinaciones válidas de cambio de rol (pairwise)")
    void cambiarRolPairwiseValido(int caso, String usuario, String administrador, Rol nuevoRol) {
        Rol resultado = servicio.cambiarRol(administrador, usuario, nuevoRol);

        assertAll(
                () -> assertEquals(nuevoRol, resultado),
                () -> assertEquals(nuevoRol, servicio.consultarRol(usuario.strip())));
    }

    @ParameterizedTest(name = "CR{0}. usuario «{1}» → {3}")
    @CsvSource(delimiter = ';', nullValues = "NULO", value = {
        "9;  '   ';      admin.demo; MEDICO; DATOS_INVALIDOS",
        "10; NULO;       admin.demo; MEDICO; DATOS_INVALIDOS",
        "11; nadie.demo; admin.demo; MEDICO; USUARIO_NO_ENCONTRADO",
        "12; medico.demo; admin.demo; NULO;  DATOS_INVALIDOS"
    })
    @DisplayName("CR9-CR12. Un dato no válido cada vez: se rechaza y no cambia nada")
    void cambiarRolConUnDatoNoValido(int caso, String usuario, String administrador,
                                     Rol nuevoRol, RolesException.Codigo esperado) {
        RolesException error = assertThrows(RolesException.class,
                () -> servicio.cambiarRol(administrador, usuario, nuevoRol));

        assertAll(
                () -> assertEquals(esperado, error.getCodigo()),
                () -> assertEquals(Rol.MEDICO, servicio.consultarRol("medico.demo")),
                () -> assertEquals(4, servicio.listarUsuarios().size()));
    }

    @Test
    @DisplayName("CR13. Un administrador no puede cambiar su propio rol")
    void cambiarRolPropio() {
        RolesException error = assertThrows(RolesException.class,
                () -> servicio.cambiarRol("admin.demo", "admin.demo", Rol.MEDICO));

        assertAll(
                () -> assertEquals(RolesException.Codigo.OPERACION_NO_PERMITIDA, error.getCodigo()),
                () -> assertEquals(Rol.ADMINISTRADOR, servicio.consultarRol("admin.demo")));
    }

    @Test
    @DisplayName("CR14. El último administrador no puede dejar de serlo")
    void cambiarRolUltimoAdministrador() {
        RolesException error = assertThrows(RolesException.class,
                () -> servicio.cambiarRol("medico.demo", "admin.demo", Rol.MEDICO));

        assertAll(
                () -> assertEquals(RolesException.Codigo.OPERACION_NO_PERMITIDA, error.getCodigo()),
                () -> assertEquals(Rol.ADMINISTRADOR, servicio.consultarRol("admin.demo")));
    }

    // ---------- concederPermiso / retirarPermiso(rol, permiso) ----------

    @ParameterizedTest(name = "PE{0}. {1} {3} a {2} (lo tenía: {4})")
    @CsvSource(delimiter = ';', value = {
        "1; CONCEDER; PACIENTE;       CONSULTAR_HISTORIAL;   true",
        "2; RETIRAR;  PACIENTE;       GESTIONAR_CITAS;       false",
        "3; CONCEDER; MEDICO;         GESTIONAR_AGENDAS;     false",
        "4; RETIRAR;  MEDICO;         REGISTRAR_REALIZACION; true",
        "5; CONCEDER; ADMINISTRATIVO; CONSULTAR_AUDITORIA;   false",
        "6; RETIRAR;  ADMINISTRATIVO; GESTIONAR_PACIENTES;   true",
        "7; CONCEDER; ADMINISTRADOR;  CONFIGURAR_PARAMETROS; true",
        "8; RETIRAR;  ADMINISTRADOR;  SOLICITAR_PRUEBAS;     false"
    })
    @DisplayName("PE1-PE8. Combinaciones válidas de conceder y retirar permisos (pairwise)")
    void permisosPairwiseValido(int caso, String operacion, Rol rol, Permiso permiso, boolean loTenia) {
        Set<Permiso> antes = servicio.consultarPermisos(rol);
        assertEquals(loTenia, antes.contains(permiso), "Estado inicial del caso");

        Set<Permiso> despues = operacion.equals("CONCEDER")
                ? servicio.concederPermiso(rol, permiso)
                : servicio.retirarPermiso(rol, permiso);

        boolean debeTenerlo = operacion.equals("CONCEDER");
        antes.remove(permiso);
        despues.remove(permiso);

        assertAll(
                () -> assertEquals(debeTenerlo, servicio.consultarPermisos(rol).contains(permiso)),
                () -> assertEquals(antes, despues, "Los demás permisos del rol no cambian"));
    }

    @ParameterizedTest(name = "PE{0}. {1} {3} a {2} → rechazado")
    @CsvSource(delimiter = ';', nullValues = "NULO", value = {
        "9;  CONCEDER; NULO;          GESTIONAR_CITAS; DATOS_INVALIDOS",
        "10; RETIRAR;  MEDICO;        NULO;            DATOS_INVALIDOS",
        "11; RETIRAR;  ADMINISTRADOR; GESTIONAR_ROLES; OPERACION_NO_PERMITIDA"
    })
    @DisplayName("PE9-PE11. Un dato no válido cada vez: se rechaza y no cambia nada")
    void permisosConUnDatoNoValido(int caso, String operacion, Rol rol, Permiso permiso,
                                   RolesException.Codigo esperado) {
        Set<Permiso> medicoAntes = servicio.consultarPermisos(Rol.MEDICO);
        Set<Permiso> administradorAntes = servicio.consultarPermisos(Rol.ADMINISTRADOR);

        RolesException error = assertThrows(RolesException.class,
                () -> {
                    if (operacion.equals("CONCEDER")) {
                        servicio.concederPermiso(rol, permiso);
                    } else {
                        servicio.retirarPermiso(rol, permiso);
                    }
                });

        assertAll(
                () -> assertEquals(esperado, error.getCodigo()),
                () -> assertEquals(medicoAntes, servicio.consultarPermisos(Rol.MEDICO)),
                () -> assertEquals(administradorAntes, servicio.consultarPermisos(Rol.ADMINISTRADOR)));
    }
}