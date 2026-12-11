# DECISIONS.md — Registro de decisiones del proyecto

> Registro de decisiones de requisitos, análisis, diseño y arquitectura del proyecto
> Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica — SESCAM.
> Cada decisión se enlaza al acta donde se acordó.


## D-001 • Estructura inicial del repositorio

**Fecha:** 11/10/2026 · **Iteración:** 0 · **Acta:** 11/10

**Contexto:** el enunciado exige una arquitectura cliente-servidor con múltiples clientes (escritorio, web, móvil) y Maven multimódulo.

**Decisión:** usar un único repositorio con la estructura Maven.

**Ampliación (09/12/2026):** la estructura pasó a tener tres módulos (`comun`, `servidor` y `cliente`). Ver «Revisión de la profesora: módulo común y separación cliente-servidor».

### Uso de Copilot en el repositorio.
Se han llevado a cabo dos commits con la colaboración de Copilot en la rama feature/estructura-maven al implementar el pom.xml padre. Está rama se desarrollo durante una sesión de prácticas y se utilizó la ayuda del agente de Copilot para generar una propuesta válida del mensaje del propio commit. El resto de la implementación de la rama mencionada se hizo manualmente por los miembros del equipo de desarrollo. 

## Iteración 1 — CDU1: Inicio de sesión (RF01)

### Autenticación de demostración

**Decisión:** utilizar un servicio de autenticación local con usuarios ficticios mientras no esté disponible la integración con el SSO corporativo.

**Justificación:** desarrollar y verificar el inicio de sesión sin depender de un sistema externo. La integración real corresponde a RF20.

Se utilizan cuatro roles predefinidos: `PACIENTE`, `MEDICO`, `ADMINISTRATIVO` y `ADMINISTRADOR`. La gestión configurable de roles y permisos corresponde a RF18.

### Separación entre cliente y servidor

**Decisión:** mantener la pantalla Swing en el módulo `cliente` y la comprobación de credenciales en el módulo `servidor`.

El servidor ofrece `IAutenticacionService`, implementada por `AutenticacionServiceImpl`. La pantalla depende de `ServicioAutenticacion` y utiliza el adaptador `ServicioAutenticacionServidor`.

**Justificación:** separar la presentación de la autenticación y permitir probar el adaptador mediante una implementación falsa del servicio.

**Cambio posterior (09/12/2026):** la conexión HTTP pasó a implementarse. `LoginGUI` usa ahora `ServicioAutenticacionHttp`, que consulta al servidor de autenticación (`AutenticacionHttpHandler`, puerto 8101) en lugar de llamar a `AutenticacionServiceImpl` dentro del mismo proceso ([PR #128](https://github.com/SheilaCS/ISO2-2026-C201/pull/128)). El adaptador `ServicioAutenticacionServidor` se conserva con sus pruebas.

### Respuesta de autenticación

**Decisión:** devolver `Optional<Sesion>` desde el servidor.

- Acceso correcto: sesión con identificador y rol.
- Acceso rechazado o datos nulos: `Optional.empty()`.

El adaptador transforma la respuesta en `SesionUsuario`, o devuelve `null` cuando se rechaza el acceso. Convierte el rol del servidor, de tipo `Rol`, a `String` mediante `name()`.

### Validación y limpieza de contraseña

**Decisión:** comprobar los campos vacíos en el cliente y validar las credenciales en el servidor.

La pantalla elimina los espacios alrededor del usuario antes de enviarlo al servicio. El servidor comprueba la coincidencia exacta del usuario y la contraseña, distinguiendo mayúsculas y minúsculas.

Las credenciales incorrectas se tratan como un resultado de rechazo. El cliente limpia el array utilizado y vacía el campo de contraseña. El servidor limpia su array de contraseña esperado, sin modificar el recibido.

**Justificación:** mostrar respuestas controladas y reducir el tiempo durante el que se conservan las contraseñas utilizadas en memoria.

### Organización de las pruebas

**Decisión:** mantener las pruebas en `src/test/java` de cada módulo, en el mismo paquete que la clase probada.

Se utilizan:

- `@DisplayName` en español.
- Estructura preparar, ejecutar y comprobar.
- `assertAll` para comprobaciones relacionadas.
- Casos representativos del comportamiento, evitando pruebas independientes de getters y setters triviales.
- Clases de equivalencia y conjetura de errores para seleccionar los datos.
- Una tabla de combinaciones válidas y casos no válidos con correspondencia a los métodos de prueba.

La tabla de casos está en la wiki, página «Iteración 1», apartado «Pruebas».

Las contraseñas `dem` y `demo1` comprueban alteraciones de la contraseña fija `demo`. No representan límites de una política de longitud mínima o máxima.

### Eliminación del simulador del cliente

**Decisión implementada en la PR #37:** eliminar `ServicioAutenticacionSimulado` y `ServicioAutenticacionSimuladoTest`, porque la pantalla ya utiliza `ServicioAutenticacionServidor`.

Se conserva `AutenticacionServiceImpl`, que proporciona la autenticación de demostración del servidor.

**Resultado de ese cambio:** 18 pruebas, correspondientes a 14 del servicio del servidor y 4 del adaptador del cliente. La ejecución documentada de `mvn clean verify` termina sin fallos, errores ni pruebas omitidas.

### Pruebas de la pantalla de inicio de sesión

**Decisión implementada en la PR #50:** añadir `LoginGUITest` para probar la pantalla con un servicio de autenticación falso.

Las pruebas comprueban el acceso correcto, la clave incorrecta, los campos vacíos sin llamar al servicio, los espacios alrededor del usuario, el vaciado del campo de contraseña, el título de la ventana y el método `main`.

**Resultado de ese cambio:** la cobertura documentada de `LoginGUI` pasa del 0 % al 100 %. El CDU1 queda entonces con 26 pruebas: 14 del servicio del servidor, 4 del adaptador y 8 de la pantalla.

### Ampliación de las pruebas con pairwise

**Decisión:** añadir `AutenticacionServiceImplPairwiseTest` para relacionar explícitamente las combinaciones válidas de la tabla de pruebas con sus ejecuciones.

Se consideran dos factores: usuario y contraseña. Combinamos los cuatro usuarios válidos con la única contraseña válida del servicio de demostración:

| Usuario | Contraseña | Rol esperado |
|---|---|---|
| `paciente.demo` | `demo` | `PACIENTE` |
| `medico.demo` | `demo` | `MEDICO` |
| `administrativo.demo` | `demo` | `ADMINISTRATIVO` |
| `admin.demo` | `demo` | `ADMINISTRADOR` |

Al haber dos factores, cubrir todos los pares de los valores válidos seleccionados equivale al producto completo: 4 × 1 = 4 combinaciones. No se reduce el número de casos.

Las combinaciones se ejecutan mediante `@ParameterizedTest` y `@CsvSource`. Cada ejecución comprueba la presencia de la sesión, el identificador, el rol y que el array de contraseña recibido no se modifica.

Las entradas no válidas se mantienen en `AutenticacionServiceImplTest`. Cada una se prueba con la otra entrada válida para evitar que un error oculte otro.

**Justificación:** dejar explícita la relación entre las clases de equivalencia, las combinaciones seleccionadas y los tests. Las combinaciones válidas ya estaban comprobadas en las pruebas anteriores; la ampliación las organiza en una prueba parametrizada.

**Rama:** `hotfix/tests-pairwise-cdu01`.

**Alcance:** no se modifica el código de producción.

**Validación realizada:**

`mvn -pl servidor "-Dtest=AutenticacionServiceImplTest,AutenticacionServiceImplPairwiseTest" test`

**Resultado:** 18 pruebas del servidor superadas, sin fallos, errores ni omisiones: 14 de la clase original y 4 ejecuciones parametrizadas.

El conjunto del CDU1 contiene 30 ejecuciones de prueba: 18 del servidor y 12 del cliente. Las pruebas del cliente no se han modificado en esta ampliación y conservan su ejecución documentada anterior.

La ampliación está integrada en `develop` mediante la [PR #107](https://github.com/SheilaCS/ISO2-2026-C201/pull/107).

### Pruebas de acceso no autorizado

**Decisión:** comprobar que las credenciales incorrectas no generan una sesión y que cada usuario válido obtiene su propio rol.

Se utilizan las pruebas de `AutenticacionServiceImplTest`, las combinaciones válidas parametrizadas y una comprobación de rechazo en la pantalla de inicio de sesión.

El control de las acciones reservadas a cada rol se prueba en los casos de uso que las implementan, como el CDU4.

**Justificación:** evaluar la autenticación y la asignación de roles como parte de RNF-SEG-02 y RNF-SEG-04. Los resultados y las capturas están en la wiki, apartado «Pruebas de acceso no autorizado».

### Uso de IA en la ampliación

Hemos utilizado IA como apoyo para preparar la prueba parametrizada. Mateo ha incorporado la clase y ejecutado las pruebas del servidor para comprobar el resultado.

### Trazabilidad

- [Issue #9 — Entregar Iteración 1](https://github.com/SheilaCS/ISO2-2026-C201/issues/9).
- [PR #35 — Integración de CDU1](https://github.com/SheilaCS/ISO2-2026-C201/pull/35).
- [PR #37 — Revisión de tests y eliminación del simulador](https://github.com/SheilaCS/ISO2-2026-C201/pull/37).
- [PR #40 — Ampliación de casos de prueba](https://github.com/SheilaCS/ISO2-2026-C201/pull/40).
- [PR #50 — Pruebas de la pantalla de inicio de sesión](https://github.com/SheilaCS/ISO2-2026-C201/pull/50).
- [PR #107 — Ampliación de las pruebas pairwise del CDU1](https://github.com/SheilaCS/ISO2-2026-C201/pull/107).
- [Documentación de la iteración 1](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-01).

La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.


## Iteración 2 — CDU2: Solicitar pruebas diagnósticas (RF06)

### Corrección de la iteración

**Fecha:** 28/11/2026

**Decisión:** corregir el CDU2 para que cumpla el RF06: la solicitud incluye la indicación clínica y la justificación, se guarda y se puede consultar, el servidor valida el paciente y responde con códigos HTTP de error, y solo pueden solicitar pruebas los usuarios con el permiso `SOLICITAR_PRUEBAS` del CDU10.

**Justificación:** el enunciado pide la solicitud "con indicación clínica, justificación y nivel de prioridad". La primera versión, integrada en `develop` el 24/11 (PR #57), no recogía la indicación ni la justificación, no guardaba las solicitudes (la consulta devolvía un texto fijo), aceptaba un paciente vacío y respondía 200 ante datos incorrectos.

### Rama de la corrección: por qué no se usó un hotfix

**Decisión:** corregir el CDU2 en su propia rama de caso de uso, `feature/cdu02-solicitudes`, actualizada antes con `develop`, e integrarlo de nuevo en `develop` mediante una pull request revisada (PR #82). No se creó una rama `hotfix`.

**Justificación:**

- Según el plan de gestión de la configuración (trabajo teórico 1, Tabla 31 y apartado 4.3.3), una rama `hotfix/X.Y.Z+1` se crea **desde la etiqueta de una versión ya publicada en `main`** y corrige un defecto grave de esa versión. El 28/11 todavía no se había publicado ninguna versión: `main` no tenía etiquetas y la v1.0.0 se publicó el 30/11. No existía, por tanto, ninguna versión de la que partir.
- El plan indica que los defectos de lo que todavía no se ha publicado se corrigen en `develop` y salen con la siguiente versión. La corrección se hizo en la rama del propio caso de uso, que es la unidad de trabajo del plan ("una rama por caso de uso"). Así, la corrección queda asociada en el historial al CDU2, se revisa en su pull request y se integra con commit de fusión, como cualquier caso de uso.
- No se esperó a la rama `release/1.0.0` porque todavía no existía y porque la corrección cambiaba el comportamiento del caso de uso. En una rama de liberación solo se admiten correcciones menores detectadas en las pruebas de preproducción.

**Resultado:** el código corregido (commit `fix(cdu2)`) y las pruebas ampliadas, a cargo de Miriam, se integraron en `develop` el 28/11 mediante la PR #82 y forman parte de la v1.0.0. Excepcionalmente, la rama no se borró tras la PR #57, para poder reutilizarla en la corrección.

### Servicio y almacenamiento

**Decisión:** definir el contrato en `ISolicitudService`, implementado por `SolicitudServiceImpl`, que guarda las solicitudes en memoria. Cada solicitud se representa con el record `Solicitud` (identificador, paciente, médico, tipo de prueba, indicación clínica, justificación, prioridad y fecha) y la prioridad con el enum `Prioridad`.

**Justificación:** seguir la misma estructura que el resto de casos de uso y mantener los datos en memoria sin incorporar una base de datos.

### Reglas de negocio

**Decisión:** aplicar las siguientes reglas:

- El ID de paciente debe ser un entero mayor que 0.
- El tipo de prueba, la indicación clínica y la justificación son obligatorios.
- La prioridad debe ser `URGENTE`, `PREFERENTE` u `ORDINARIO`, sin distinguir mayúsculas.
- El médico de la solicitud es siempre el usuario autenticado, nunca un dato enviado por el cliente.
- El sistema asigna el identificador y la fecha de la solicitud.

**Justificación:** evitar solicitudes sin información clínica útil y garantizar la trazabilidad de quién solicita cada prueba.

### Comunicación y permisos

**Decisión:** comunicar `SolicitudHttpClient` con `SolicitudHttpHandler` mediante HTTP, en `127.0.0.1`, puerto 8083, con formularios codificados en UTF-8. Las operaciones son `GET /solicitudes`, `POST /solicitudes/crear` y `GET /solicitudes/consultar?id=`. El servidor autentica con HTTP Basic mediante el servicio del CDU1 y comprueba el permiso `SOLICITAR_PRUEBAS` del CDU10: responde 400 ante datos incorrectos, 401 ante credenciales inválidas, 403 sin el permiso y 404 si la solicitud no existe.

**Justificación:** comprobar el permiso, y no un rol fijo, mantiene la misma pauta que el CDU10 y el CDU11.

### Interfaz del cliente

**Decisión:** construir `SolicitudGUI` con los campos `Usuario`, `Contraseña`, `ID Paciente`, `Tipo de prueba`, `Indicación clínica`, `Justificación`, `Prioridad` (lista desplegable) e `ID Solicitud`, y los botones `Crear Solicitud` y `Consultar Solicitud`. `ValidacionesSolicitudes` comprueba los datos antes de enviarlos. `mostrarError(String)` es `protected` y `SolicitudGUI(SolicitudHttpClient)` permite inyectar un cliente simulado.

**Justificación:** mantener la misma pauta visual que el resto de pantallas Swing y evitar errores de escritura en la prioridad.

### Alcance

**Decisión:** no se comprueba que el paciente exista en el CDU4 ni que el tipo de prueba esté en el catálogo del CDU5.

**Justificación:** conectar los servidores entre sí afectaría a casos de uso ya integrados. Se abordará en una iteración posterior.

### Pruebas

**Decisión:** mantener las pruebas en `src/test/java`, con clases de equivalencia, valores límite y conjetura de errores. Las tablas de casos de uso y de clases de equivalencia están en la wiki, página "Iteración 2", apartado "Pruebas".

**Resultado:** 69 pruebas superadas: 30 del servidor y 39 del cliente.

### Ampliación en la Iteración 19

**Fecha:** 03/12/2026

**Decisión:** se añade la operación `GET /solicitudes/mias` y el método `listarPorMedico` de `ISolicitudService`, que devuelven las solicitudes del médico autenticado. Las operaciones existentes no cambian.

**Justificación:** el CDU19 (RF11) necesita todas las solicitudes del médico para calcular sus estadísticas. El detalle está en la sección «Iteración 19».

### Uso de la inteligencia artificial

**Decisión:** la propuesta del código corregido del servidor y del cliente se generó con un asistente de IA (Claude) a partir del enunciado, la página "Requisitos y casos de uso" y las interfaces del CDU1 y del CDU10. Yasmine revisó el código, lo ejecutó contra el servidor real y comprobó los casos de error antes de integrarlo. Las pruebas también fueron generadas con Ia, pero Miriam comrpobó que estaban bien implementadas y que el código pasaba los test según las clases de equivalencia y los valores seleccionados.

**Justificación:** el profesorado pidió indicar qué partes se han hecho con IA y cuáles ha revisado el equipo.

### Trazabilidad

- [Issue #10 — Entregar Iteración 2 (RF06)](https://github.com/SheilaCS/ISO2-2026-C201/issues/10).
- [PR #57 — Integración de CDU2](https://github.com/SheilaCS/ISO2-2026-C201/pull/57).
- [PR #82 — Corrección del CDU2 (RF06)](https://github.com/SheilaCS/ISO2-2026-C201/pull/82).
- [PR #103 — Ampliación del CDU2 para el CDU19](https://github.com/SheilaCS/ISO2-2026-C201/pull/103).
- [Documentación de la iteración 2](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-02).

La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.


## Iteración 3 — CDU3: Gestionar citas (RF13)

### Comunicación entre cliente y servidor

**Decisión:** comunicar el cliente y el servidor mediante HTTP. El cliente utiliza `CitasHttpClient` y el servidor `GestionCitasHttpServer`, que escucha en `127.0.0.1`, puerto 8080, configurable con la propiedad `citas.puerto`.

**Justificación:** seguir la arquitectura cliente-servidor definida para el proyecto y poder probar cada parte con un servidor o un cliente simulado.

### Servicio y almacenamiento en memoria

**Decisión:** definir el contrato en `IGestionCitasService` e implementarlo en `GestionCitasServiceImpl`, que guarda las citas en memoria mediante un `HashMap` con identificador autoincremental.

**Justificación:** el proyecto no utiliza base de datos en esta fase.

### Reglas de negocio

**Decisión:** aplicar las siguientes reglas.

- No puede haber dos citas `PROGRAMADA` en la misma fecha y hora.
- Una cita cancelada libera su horario y no se puede reprogramar ni cancelar de nuevo.
- Reprogramar puede mantener el propio horario, pero no moverse a uno ocupado.
- Los ID de solicitud, paciente y cita deben ser enteros mayores que 0.
- La fecha y la hora deben ser válidas y posteriores al momento actual.

**Justificación:** evitar citas duplicadas y estados incoherentes.

### Validación en cliente y servidor

**Decisión:** comprobar los datos en el cliente con `ValidacionesCitas`, antes de enviar la petición, y repetir las comprobaciones en el servidor.

**Justificación:** mostrar respuestas rápidas al usuario sin depender únicamente de la validación del cliente.

### Organización de las pruebas

**Decisión:** mantener las pruebas en `src/test/java` de cada módulo, en el mismo paquete que la clase probada.

- El servicio se prueba con casos válidos y todos los rechazos de las reglas de negocio.
- El servidor HTTP se prueba arrancándolo en un puerto libre y haciendo peticiones reales.
- El cliente HTTP y la interfaz se prueban con un servidor simulado.
- Los casos están diseñados con clases de equivalencia, valores límite y conjetura de errores. La tabla de casos está en la wiki, página "Iteración 3", apartado "Testing".

**Resultado:** 117 pruebas: 54 del servidor y 63 del cliente. La ejecución de `mvn clean verify` termina correctamente, sin fallos, errores ni pruebas omitidas.

### Uso de la inteligencia artificial

**Decisión:**  se utilizó como apoyo para preparar las propuestas del código del servidor y del cliente del CDU3 y de sus pruebas. Sheila y Celia revisaron el código, ejecutaron `mvn clean verify` y comprobaron el funcionamiento antes de integrarlo.



### Trazabilidad

- [PR #45 — Integración de CDU3](https://github.com/SheilaCS/ISO2-2026-C201/pull/45).
- [Documentación de la iteración 3](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-03).
La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.


## Iteración 4 — CDU4: Gestión de pacientes (RF12)

### Servicio y almacenamiento

**Decisión:** definir el contrato en `IPacientesService`, implementado por `PacientesServiceImpl`, y separar el almacenamiento mediante `RepositorioPacientes` y `RepositorioPacientesEnMemoria`.

Los pacientes se representan mediante un record inmutable y se identifican con un UUID generado por el servidor.

**Justificación:** separar responsabilidades, facilitar las pruebas y mantener los datos en memoria sin incorporar una base de datos.

### Reglas de negocio

**Decisión:** aplicar las siguientes reglas:

- CIP obligatorio, único e inmutable, normalizado a mayúsculas y sin espacios exteriores.
- Nombre y apellidos obligatorios y fecha de nacimiento no futura.
- Modificación únicamente de nombre, apellidos y fecha de nacimiento de pacientes activos.
- Baja lógica, conservando los datos y sin permitir reutilizar el CIP.
- Rechazo de modificaciones y nuevas bajas de pacientes inactivos.
- Ninguna operación rechazada guarda cambios parciales.

**Justificación:** evitar duplicados y conservar la coherencia de los pacientes y sus referencias.

La baja lógica es definitiva: no se ofrece una operación para reactivar a un paciente inactivo. Si fuera necesaria, se incorporaría como un requisito nuevo en una versión posterior.

### Comunicación y permisos

**Decisión:** comunicar `PacientesHttpClient` con `GestionPacientesHttpServer` mediante HTTP, en el puerto predeterminado 8092, utilizando formularios codificados en UTF-8. El puerto se cambió primero de 8084 a 8087 (PR #66), por coincidir con el de parámetros, y después a 8092, por coincidir con el de seguridad.

El servidor reutiliza la autenticación de demostración mediante HTTP Basic y permite las operaciones solo al rol `ADMINISTRATIVO`: responde 401 ante credenciales inválidas y 403 ante un rol no autorizado.

**Justificación:** seguir el mecanismo HTTP del proyecto sin añadir dependencias. La autenticación básica se limita al entorno local; fuera de él requiere HTTPS.

### Integración

**Decisión:** no crear una rama de integración independiente. El servidor se incorporó a `develop` en la PR #51, y la rama del cliente incorporó `develop` antes de integrarse mediante la PR #53.

**Justificación:** la rama del cliente ya reunía ambas partes, por lo que una tercera rama no aportaba nada. Antes de fusionar se comprobó el flujo completo contra el servidor real: alta, consulta, modificación y baja.

### Correcciones del cliente

**Decisión:** utilizar UUID también en el cliente, cargar las respuestas en la tabla y decodificar cada campo por separado.

La baja solo se refleja si el servidor la acepta. El botón `Nuevo/Limpiar` desbloquea el CIP para gestionar otro paciente, conservando la tabla y las credenciales.

**Justificación:** asegurar la compatibilidad con el servidor y evitar estados incorrectos en la pantalla.

### Pruebas de acceso no autorizado

**Decisión implementada en la PR #62:** comprobar que los roles distintos de `ADMINISTRATIVO` (`MEDICO`, `PACIENTE` y `ADMINISTRADOR`) no pueden dar de alta, modificar ni dar de baja pacientes, y que los datos no cambian tras el rechazo.

Se añade una prueba parametrizada a `GestionPacientesHttpServerTest` con 9 casos (3 roles × 3 operaciones). Cada caso comprueba la respuesta `403`, que el paciente conserva sus datos y sigue activo, y que no se crea ningún paciente nuevo. Hasta entonces, el rechazo solo se comprobaba en la consulta.

**Justificación:** el CDU4 maneja datos clínicos y tiene acciones de modificación, por lo que debe evaluar la confidencialidad (RNF-SEG-02 y RNF-SEG-04) y la integridad (RNF-SEG-05). La prueba falla si se elimina la comprobación del rol en el servidor. La comprobación manual y las capturas están en la wiki, página "Iteración 4".

### Diagramas

**Decisión:** realizar los diagramas en Visual Paradigm con el mismo formato que el resto de iteraciones. Las clases de diseño se obtienen mediante ingeniería inversa del código; la clase `Paciente`, al ser un record, se completa manualmente. Los diagramas de secuencia representan el alta de un paciente, la operación principal, en el servidor y en el cliente.

**Justificación:** mantener la correspondencia entre los diagramas y el código, y la coherencia con la documentación de las demás iteraciones.

### Pruebas y revisión

**Decisión:** mantener los tests en `src/test/java`, con `@DisplayName` en español y casos representativos de validaciones, operaciones y permisos.

**Resultado:** 61 pruebas del servidor (incluidas las 9 de acceso no autorizado) y 21 del cliente superadas. El paquete de pacientes del servidor alcanza un 96,93 % de cobertura de líneas y un 100 % de ramas, y el del cliente un 96,34 % de líneas y un 83,55 % de ramas.

Mateo implementó el servidor y sus pruebas, y Tomás el cliente. Juan Manuel y Mateo corrigieron el cliente tras la revisión. La revisión independiente y la comprobación contra el servidor real quedaron registradas en la PR #53.

### Documentación de las pruebas de acceso no autorizado

**Decisión:** cada iteración con datos clínicos incluye en su página de la wiki un apartado "Pruebas de acceso no autorizado" con una tabla de intentos por rol, la captura de la prueba unitaria y la captura de la comprobación manual, y una fila en su resumen.

**Justificación:** dejar evidencia homogénea de RNF-SEG-02, RNF-SEG-04 y, en las acciones de modificación, RNF-SEG-05. Aplicado en las iteraciones 1 y 4; la plantilla de la iteración 7 ya lo incluye.

### Casos de prueba con clases de equivalencia y pairwise

**Decisión:** ampliamos las pruebas de `altaPaciente` y `modificarPaciente` combinando por pares los valores válidos seleccionados. Mantenemos en `PacientesServiceImplTest` las comprobaciones de datos inválidos, CIP duplicado y operaciones sobre pacientes inactivos.

| Operación | Factores combinados | Combinaciones completas | Casos pairwise |
|---|---|---:|---:|
| `altaPaciente` | CIP, nombre, apellidos y fecha de nacimiento | 16 | 5 |
| `modificarPaciente` | Nombre, apellidos y fecha de nacimiento | 8 | 4 |

**Justificación:** cubrimos todos los pares de valores seleccionados y comprobamos que los datos devueltos también se recuperan del repositorio. En el alta verificamos la normalización del CIP y el estado activo. En la modificación comprobamos que se conservan el UUID y el CIP originales.

**Resultado:** ejecutamos los 9 casos de `PacientesServiceImplPairwiseTest` y todos se superaron. La ampliación se preparó en `bugfix/tests-pairwise-cdu04`. Las clases de equivalencia y las matrices de casos están en la wiki, en el apartado «Pruebas» de la iteración 4.

### Uso de la inteligencia artificial

**Decisión:** dejamos constancia del apoyo de IA en la implementación inicial del servidor, que ya se recoge en la wiki. Para la ampliación, utilizamos ChatGPT y Claude como ayuda para revisar las validaciones del servicio, proponer la matriz pairwise y redactar la clase parametrizada.

**Comprobación:** incorporamos la clase en nuestra rama, ejecutamos los nueve casos y comprobamos el resultado. Contrastamos las tablas con las combinaciones de la clase y con los resultados esperados del servicio.

**Justificación:** dejamos constancia de las aportaciones del asistente y de las comprobaciones que realizamos como equipo.

### Trazabilidad

- [Issue #13 — Iteración 4](https://github.com/SheilaCS/ISO2-2026-C201/issues/13).
- [PR #51 — Servidor y pruebas](https://github.com/SheilaCS/ISO2-2026-C201/pull/51).
- [PR #53 — Cliente y correcciones](https://github.com/SheilaCS/ISO2-2026-C201/pull/53).
- [Documentación de la iteración 4](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-04).
- [PR #59 — Decisiones de la iteración 4](https://github.com/SheilaCS/ISO2-2026-C201/pull/59).
- [PR #62 — Pruebas de acceso no autorizado](https://github.com/SheilaCS/ISO2-2026-C201/pull/62).
- [PR #133 — Pruebas pairwise de gestión de pacientes](https://github.com/SheilaCS/ISO2-2026-C201/pull/133).

La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.

## Iteración 5 — CDU5: Configurar parámetros del sistema (RF17)

### Corrección de la iteración

**Fecha:** 28/11/2026

**Decisión:** corregir el CDU5 para que los parámetros se organicen por las categorías del RF17, el servidor responda con códigos HTTP de error y solo puedan modificar la configuración los usuarios con el permiso `CONFIGURAR_PARAMETROS` del CDU10.

**Justificación:** en la primera versión, integrada en `develop` el 24/11 (PR #60), cualquier usuario podía modificar la configuración, el servidor respondía "guardado correctamente" aunque no guardara nada, aceptaba claves vacías y respondía 200 al consultar un parámetro inexistente. La dependencia con el RF18 ya se podía cumplir porque el CDU10 estaba integrado.

### Rama de la corrección: por qué no se usó un hotfix

**Decisión:** corregir el CDU5 en su propia rama de caso de uso, `feature/cdu05-parametros`, actualizada antes con `develop`, e integrarlo de nuevo en `develop` mediante una pull request revisada (PR #83). No se creó una rama `hotfix`.

**Justificación:**

- Según el plan de gestión de la configuración (trabajo teórico 1, Tabla 31 y apartado 4.3.3), una rama `hotfix/X.Y.Z+1` se crea **desde la etiqueta de una versión ya publicada en `main`** y corrige un defecto grave de esa versión. La corrección se hizo el 28 y el 29/11, antes de publicar la v1.0.0 (30/11): `main` no tenía todavía ninguna etiqueta de la que partir.
- El plan indica que los defectos de lo que todavía no se ha publicado se corrigen en `develop` y salen con la siguiente versión. Se usó la rama del propio caso de uso para que la corrección quede asociada al CDU5 en el historial y se revise en su pull request, como cualquier caso de uso.
- La rama `release/1.0.0` todavía no existía y, además, en ella solo se admiten correcciones menores detectadas en preproducción, no un cambio del comportamiento del caso de uso como este.

**Resultado:** el código corregido (commit `fix(cdu5)`) y las pruebas ampliadas, a cargo de Miriam, se integraron en `develop` el 29/11 mediante la PR #83 y forman parte de la v1.0.0. Excepcionalmente, la rama no se borró tras la PR #60, para poder reutilizarla en la corrección.

### Servicio y almacenamiento

**Decisión:** definir el contrato en `IParametroService`, implementado por `ParametroServiceImpl`, que guarda los parámetros en memoria agrupados por categoría. Las categorías se representan con el enum `CategoriaParametro`: `TIPO_PRUEBA`, `PROTOCOLO`, `HORARIO`, `POLITICA_CITACION` y `PRIORIDAD`.

**Justificación:** el RF17 enumera estos tipos de parámetros. Agruparlos por categoría evita mezclar configuraciones distintas sin necesidad de modelar cada parámetro con su propia clase, lo que sería sobreingeniería en esta fase.

### Reglas de negocio

**Decisión:** aplicar las siguientes reglas:

- La categoría debe ser una de las cinco definidas.
- La clave y el valor del parámetro son obligatorios y no pueden estar vacíos.
- Guardar un parámetro existente actualiza su valor.
- Solo los usuarios con el permiso `CONFIGURAR_PARAMETROS` pueden guardar parámetros. Cualquier usuario autenticado puede consultarlos.

**Justificación:** evitar configuraciones incompletas y que un usuario sin permiso cambie el comportamiento del sistema, permitiendo que el resto de usuarios conozca la configuración vigente.

### Comunicación y permisos

**Decisión:** comunicar `ParametrosHttpClient` con `ParametroHttpHandler` mediante HTTP, en `127.0.0.1`, puerto 8084, con formularios codificados en UTF-8. Las operaciones son `GET /parametros`, `POST /parametros/guardar`, `GET /parametros/consultar?categoria=&clave=` y `GET /parametros/listar?categoria=`. El servidor autentica con HTTP Basic mediante el servicio del CDU1: responde 400 ante datos incorrectos, 401 ante credenciales inválidas, 403 al guardar sin el permiso y 404 si el parámetro no existe.

**Justificación:** mantener la misma pauta que el CDU10 y el CDU11.

### Interfaz del cliente

**Decisión:** construir `ParametroGUI` con los campos `Usuario`, `Contraseña`, `Categoría` (lista desplegable), `Clave del parámetro` y `Valor`, y los botones `Guardar`, `Consultar` y `Listar categoría`. `ValidacionesParametros` comprueba los textos y la categoría antes de enviarlos. Se elimina `validarNumeroPositivo`, que no se usaba.

**Justificación:** mantener la misma pauta visual que el resto de pantallas Swing y evitar categorías mal escritas.

### Alcance

**Decisión:** los demás casos de uso todavía no leen sus parámetros de este servidor.

**Justificación:** conectar los servidores entre sí afectaría a casos de uso ya integrados. Se abordará en una iteración posterior.

### Pruebas

**Decisión:** mantener las pruebas en `src/test/java`, con clases de equivalencia, valores límite y conjetura de errores. Las tablas de casos de uso y de clases de equivalencia están en la wiki, página "Iteración 5", apartado "Pruebas".

**Resultado:** 65 pruebas superadas: 23 del servidor y 42 del cliente.

### Uso de la inteligencia artificial

**Decisión:** la propuesta del código corregido del servidor y del cliente se generó con un asistente de IA (Claude) a partir del enunciado, la página "Requisitos y casos de uso" y las interfaces del CDU1 y del CDU10. Yasmine revisó el código, lo ejecutó contra el servidor real y comprobó los casos de error antes de integrarlo. El código de los test también se generó con IA, pero Miriam comprobó que estaban bien, que compilaban y cumplían con los requisitos, clases de equivalencia y valores seleccionados previamente.

**Justificación:** el profesorado pidió indicar qué partes se han hecho con IA y cuáles ha revisado el equipo.

### Trazabilidad

- [Issue #14 — Entregar Iteración 5 (RF17)](https://github.com/SheilaCS/ISO2-2026-C201/issues/14).
- [PR #60 — Integración de CDU5](https://github.com/SheilaCS/ISO2-2026-C201/pull/60).
- [PR #69 — Cambios en el handler de parámetros](https://github.com/SheilaCS/ISO2-2026-C201/pull/69).
- [PR #83 — Corrección del CDU5 (RF17)](https://github.com/SheilaCS/ISO2-2026-C201/pull/83).
- [Documentación de la iteración 5](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-05).

La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.


## Iteración 6 — CDU6: Gestionar agendas (RF14)

### Servicio y comunicación

**Decisión:** definir el contrato en `IGestionAgendasService`, implementado por `GestionAgendasServiceImpl`, y exponerlo por HTTP con `GestionAgendasHttpServer` en `127.0.0.1`, puerto 8081, configurable con la propiedad `agendas.puerto`. El cliente `GestionAgendasGUI` valida los datos con `ValidacionesAgendas` y se comunica con el servidor mediante `AgendasHttpClient`.

**Justificación:** mantener la misma estructura que el módulo de citas y evitar que los puertos choquen.

Los horarios se guardan en memoria.

### Médico como identificador

**Decisión:** recibir el médico como un identificador, sin comprobar que exista en el sistema.

**Justificación:** el CDU6 da soporte a la gestión de citas y a otros casos de uso que aún no están integrados. Cuando lo estén, el identificador se sustituirá por sus interfaces.

### Reglas de negocio

**Decisión:** aplicar las siguientes reglas.

- El ID de médico debe ser un entero mayor que 0.
- La fecha no puede ser anterior a hoy, y el día actual es válido.
- La hora de inicio debe ser anterior a la de fin.
- Un médico no puede tener dos horarios solapados el mismo día.
- Los horarios consecutivos sí se permiten, y dos médicos pueden coincidir en el mismo horario.
- Al modificar, el horario no choca consigo mismo.

**Justificación:** evitar agendas incoherentes sin impedir horarios legítimos.

### Organización de las pruebas

**Decisión:** mantener las pruebas en `src/test/java` de cada módulo, diseñadas con clases de equivalencia, valores límite y conjetura de errores. La tabla de casos está en la wiki, página "Iteración 6", apartado "Pruebas".

**Resultado:** La ejecución de `mvn clean verify` termina correctamente, sin fallos, errores ni pruebas omitidas.

### Uso de la inteligencia artificial

**Decisión:**  se utilizó como apoyo para preparar las propuestas del código y de las pruebas del CDU6 (gestión de agendas). Sheila y Celia revisaron el código, ejecutaron `mvn clean verify` y comprobaron el funcionamiento antes de integrarlo.

### Trazabilidad

- [PR #46 — Integración de CDU6](https://github.com/SheilaCS/ISO2-2026-C201/pull/46).
- [Documentación de la iteración 6](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-06).
La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.

## Iteración 7 — CDU7: Registrar realización e incidencias (RF10)

### Servicio y almacenamiento

**Decisión:** separar la comunicación HTTP (`RealizacionHttpServer`), la lógica de negocio (`RealizacionServiceImpl`) y la consulta de citas (`ProveedorRealizacionHttp`), utilizando sus interfaces correspondientes.

Las realizaciones se representan mediante el record `RealizacionPrueba` y se almacenan en memoria, identificadas por UUID y asociadas a una cita y una solicitud.

**Justificación:** mantener las responsabilidades separadas y facilitar las pruebas sin añadir una base de datos.

### Reglas de negocio

**Decisión:** exigir identificadores positivos, fecha no futura y al menos observaciones o una incidencia. Comprobar que la cita existe, corresponde a la solicitud, no está cancelada y no tiene otra realización registrada.

El estado será `REALIZADA` o `REALIZADA_CON_INCIDENCIA`, según exista una incidencia.

### Comunicación y acceso

**Decisión:** utilizar formularios HTTP codificados en UTF-8 y el puerto predeterminado 8086, configurable mediante `realizacion.puerto`.

La autenticación utiliza HTTP Basic y el servicio del CDU1. El acceso queda reservado al rol `MEDICO`, con respuestas 401 ante credenciales inválidas y 403 ante roles no autorizados.

El proveedor consulta `/citas/consultar?id=...` en el servidor de citas, cuyo puerto predeterminado es 8080.

### Cliente

**Decisión:** separar la pantalla Swing, las validaciones y las peticiones HTTP. Ejecutar las peticiones mediante `SwingWorker` para mantener la ventana disponible.

### Pruebas y revisión

**Decisión:** utilizar JUnit Jupiter, `@DisplayName` y pruebas de servicio, comunicación HTTP, validaciones y pantalla.

**Resultados documentados:** 14 pruebas del servidor y 6 del cliente superadas. Cobertura de líneas del 88,73 % en el servidor y del 92,19 % en el cliente.

**Observación de revisión:** se detectó que una cita cancelada podía registrarse como realizada. Está resuelta con la corrección del 10/12/2026.

### Corrección de las citas canceladas y de la apertura de la pantalla

**Fecha:** 10/12/2026

**Decisión:** el proveedor HTTP lee el estado de la cita en la respuesta del servidor de citas, y el servicio rechaza el registro si la cita está `CANCELADA`. El servidor responde 409 y no guarda ningún dato. Además, añadimos el método `main` a `RealizacionGUI`, que no lo tenía y no podía abrirse como el resto de pantallas.

**Justificación:** lo detectamos al probar el sistema completo antes de la liberación. Al registrar la realización de una cita cancelada, el servidor la guardaba. Lo comprueban `RealizacionServiceImplTest` (cita cancelada rechazada sin guardar datos), `ProveedorRealizacionHttpTest` (lectura del estado de la cita) y `RealizacionGUITest` (el método `main` abre la pantalla). La corrección se preparó en la rama `bugfix/cdu07-cita-cancelada`.

### Casos de prueba con clases de equivalencia y pairwise

**Decisión:** ampliamos las pruebas de `registrarRealizacion` combinando por pares la fecha de realización (hoy o ayer), la presencia de observaciones y la presencia de una incidencia. Utilizamos identificadores fijos y un servicio sin registros previos en cada caso. Probamos el rechazo de los dos textos vacíos en `RealizacionServiceImplTest`.

| Operación | Factores combinados | Combinaciones válidas completas | Casos pairwise |
|---|---|---:|---:|
| `registrarRealizacion` | Fecha, observaciones e incidencia | 6 | 5 |

**Justificación:** los cinco casos cubren todos los pares compatibles con la regla que exige al menos uno de los dos textos. En cada caso comprobamos la generación del UUID, la conservación de los identificadores y la fecha, el recorte de espacios y el estado esperado. También verificamos que el registro se recupera mediante la consulta por cita y el listado.

**Resultado:** ejecutamos los 5 casos de `RealizacionServiceImplPairwiseTest` y todos se superaron. La ampliación se preparó en `bugfix/tests-pairwise-cdu07`. Las clases de equivalencia y la matriz de casos están en la wiki, en el apartado «Pruebas» de la iteración 7.

### Uso de la inteligencia artificial

**Decisión:** utilizamos ChatGPT y Claude como ayuda para revisar las validaciones de `RealizacionServiceImpl`, identificar las combinaciones permitidas, redactar la prueba parametrizada y preparar las tablas de la wiki.

**Comprobación:** incorporamos la clase en nuestra rama, ejecutamos los cinco casos y comprobamos el resultado. Contrastamos los estados esperados y la regla que exige observaciones o incidencia con el comportamiento del servicio.

**Justificación:** dejamos constancia del apoyo recibido en el diseño y la documentación de las pruebas, así como de la verificación que realizamos como equipo.

**Corrección del 10/12/2026:** Claude ayudó a localizar el fallo de las citas canceladas durante la prueba completa del sistema y proporcionó el código del cambio y de sus pruebas. Juan Manuel lo incorporó, corrigió un fallo en una de las pruebas y ejecutó todas las pruebas.

### Trazabilidad

- [Issue #16 — Iteración 7](https://github.com/SheilaCS/ISO2-2026-C201/issues/16).
- [PR #67](https://github.com/SheilaCS/ISO2-2026-C201/pull/67).
- [Wiki de la iteración 7](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteraci%C3%B3n-07).
- [PR #134 — Pruebas pairwise de realización e incidencias](https://github.com/SheilaCS/ISO2-2026-C201/pull/134).
- Rama `bugfix/cdu07-cita-cancelada`: rechazo de citas canceladas y método `main` de la pantalla.

## Iteración 8 — CDU8: Crear y consultar informes e imágenes (RF09)

### Corrección del caso de uso

**Fecha:** 28/11/2026

**Decisión:** rehacer el CDU8 para que implemente el RF09 (crear y consultar informes e imágenes de pacientes, actor médico). Se elimina la versión anterior de informes de mantenimiento de equipos. La nueva versión utiliza los servicios del CDU1 y del CDU10 para identificar al médico y comprobar su permiso.

**Justificación:** la primera versión, integrada en `develop` el 24/11 (PR #61), implementaba informes de mantenimiento de equipos, que no corresponden a ningún requisito funcional del enunciado. Solo admitía los roles `TECNICO` y `ADMIN`, que no existen en el sistema, y dejaba fuera al médico, que es el actor del RF09. Además, el rol lo enviaba el cliente, por lo que cualquier usuario podía acceder indicando `ADMIN`.

### Rama de la corrección: por qué no se usó un hotfix

**Decisión:** rehacer el CDU8 en su propia rama de caso de uso, `feature/cdu08-informes-mantenimiento`, actualizada antes con `develop`, e integrarlo de nuevo en `develop` mediante pull requests revisadas: la PR #84 con el código rehecho y sus pruebas, y la PR #87 con la mejora de la cobertura de las pruebas de la pantalla. No se creó una rama `hotfix`.

**Justificación:**

- Según el plan de gestión de la configuración (trabajo teórico 1, Tabla 31 y apartado 4.3.3), una rama `hotfix/X.Y.Z+1` se crea **desde la etiqueta de una versión ya publicada en `main`** y corrige un defecto grave de esa versión. La corrección se hizo entre el 28 y el 30/11, antes de publicar la v1.0.0 (30/11 por la tarde): `main` no tenía todavía ninguna etiqueta de la que partir.
- No se trataba de un defecto puntual, sino de rehacer el caso de uso para que correspondiera a su requisito. Ese trabajo pertenece al propio CDU8, por lo que se hizo en su rama, que es la unidad de trabajo del plan ("una rama por caso de uso"). Así, la nueva versión queda asociada al CDU8 en el historial y se revisa en sus pull requests.
- Se mantuvo el nombre original de la rama (`informes-mantenimiento`) en lugar de crear otra, para conservar la trazabilidad con la primera versión y con la PR #61. La rama `release/1.0.0` todavía no existía y no admite cambios de este tamaño.
- Durante la PR #84 hubo que adaptar `InformeGUITest` para que se ejecutara en GitHub Actions. Esos cambios solo afectan a las pruebas, no al código de la aplicación.

**Resultado:** el CDU8 rehecho se integró en `develop` el 29/11 (PR #84), con la cobertura mejorada el 30/11 (PR #87), y forma parte de la v1.0.0. Excepcionalmente, la rama no se borró tras la PR #61, para poder reutilizarla en la corrección.

### Servicio y almacenamiento

**Decisión:** definir el contrato en `IInformeService`, implementado por `InformeServiceImpl`, que guarda los informes en memoria. Cada informe se representa con el record `Informe`: identificador, paciente, prueba realizada, médico, tipo de prueba, contenido, imágenes y fecha.

**Justificación:** seguir la misma estructura que el resto de casos de uso y mantener los datos en memoria sin incorporar una base de datos.

### Imágenes

**Decisión:** las imágenes se guardan como referencias de texto (por ejemplo, identificadores DICOM), separadas por comas. Son opcionales.

**Justificación:** almacenar y visualizar imágenes reales requiere la integración con RIS/PACS, que corresponde al RF20. Guardar la referencia permite asociar las imágenes al informe sin adelantar esa integración.

### Reglas de negocio

**Decisión:** aplicar las siguientes reglas:

- El ID de paciente y el de la prueba realizada deben ser enteros mayores que 0.
- El tipo de prueba y el contenido del informe son obligatorios.
- Si se indican imágenes, ninguna referencia puede estar vacía.
- El médico del informe es siempre el usuario autenticado, nunca un dato enviado por el cliente.
- El sistema asigna el identificador y la fecha del informe.

**Justificación:** garantizar que cada informe está asociado a un paciente y a una prueba, y saber qué médico lo ha firmado.

### Comunicación y permisos

**Decisión:** comunicar `InformesHttpClient` con `InformeHttpHandler` mediante HTTP, en `127.0.0.1`, puerto 8085, con formularios codificados en UTF-8. Las operaciones son `GET /informes`, `POST /informes/crear`, `GET /informes/consultar?id=` y `GET /informes/paciente?idPaciente=`. El servidor autentica con HTTP Basic mediante el servicio del CDU1 y comprueba el permiso `REGISTRAR_REALIZACION` del CDU10: responde 400 ante datos incorrectos, 401 ante credenciales inválidas, 403 sin el permiso y 404 si el informe no existe.

**Justificación:** se reutiliza el permiso `REGISTRAR_REALIZACION`, que por defecto solo tiene el médico, para no modificar el CDU10, ya integrado. Crear un permiso específico para los informes queda como mejora para una iteración posterior.

### Interfaz del cliente

**Decisión:** construir `InformeGUI` con los campos `Usuario`, `Contraseña`, `ID Paciente`, `ID Prueba realizada`, `Tipo de prueba`, `Informe`, `Imágenes` e `ID Informe`, y los botones `Crear Informe`, `Consultar Informe` e `Informes del Paciente`. `ValidacionesInformes` comprueba los datos antes de enviarlos. `mostrarError(String)` es `protected` e `InformeGUI(InformesHttpClient)` permite inyectar un cliente simulado.

**Justificación:** mantener la misma pauta visual que el resto de pantallas Swing.

### Alcance

**Decisión:** no se comprueba que la prueba exista en el CDU7 ni que el paciente exista en el CDU4, y el médico puede consultar los informes de cualquier paciente.

**Justificación:** el sistema todavía no relaciona médicos con sus pacientes, y conectar los servidores entre sí afectaría a casos de uso ya integrados. Se abordará en una iteración posterior.

### Pruebas

**Decisión:** mantener las pruebas en `src/test/java`, con clases de equivalencia, valores límite y conjetura de errores. Las tablas de casos de uso y las clases de equivalencia están en la wiki, página "Iteración 8", apartado "Pruebas".

**Resultado:** 73 pruebas superadas: 26 del servidor y 47 del cliente.

### Uso de la inteligencia artificial

**Decisión:** la propuesta del código rehecho del servidor y del cliente se generó con un asistente de IA (Claude) a partir del enunciado, la página "Requisitos y casos de uso" y las interfaces del CDU1 y del CDU10. Yasmine revisó el código, lo ejecutó contra el servidor real y comprobó los casos de error antes de integrarlo. El código de las pruebas también se generó con IA, pero Miriam comprobó que estaban bien implementadas y verificó que todas funcionaban bien, cumplían los requisitos, clases de equivalencia y valores seleccionados.

**Justificación:** el profesorado pidió indicar qué partes se han hecho con IA y cuáles ha revisado el equipo.

### Trazabilidad

- [Issue #17 — Entregar Iteración 8 (RF09)](https://github.com/SheilaCS/ISO2-2026-C201/issues/17).
- [PR #61 — Integración de CDU8](https://github.com/SheilaCS/ISO2-2026-C201/pull/61).
- [PR #84 — Corrección del CDU8 (RF09)](https://github.com/SheilaCS/ISO2-2026-C201/pull/84).
- [PR #87 — Mejora de cobertura de las pruebas de informes](https://github.com/SheilaCS/ISO2-2026-C201/pull/87).
- [Documentación de la iteración 8](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-08).

La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.


## Iteración 9 — CDU9: Gestionar mis citas (RF02)

### Acceso a las citas mediante una interfaz

**Decisión:** el servidor de Mis citas no accede directamente a la lógica del módulo de citas. Utiliza la interfaz `ICitasPacienteProveedor` y su implementación `ProveedorCitasHttp`, que se comunica por HTTP con el servidor de citas, en el puerto 8080.

**Justificación:** reducir las dependencias entre casos de uso y poder probar `GestionMisCitasServiceImpl` con un proveedor simulado. Cumple el criterio de integración por interfaz del plan de calidad.

### Servidor y comunicación

**Decisión:** definir el contrato en `IGestionMisCitasService`, implementado por `GestionMisCitasServiceImpl`, y exponerlo por HTTP con `GestionMisCitasHttpServer` en `127.0.0.1`, puerto 8082. El cliente `GestionMisCitasGUI` valida con `ValidacionesMisCitas` y se comunica mediante `MisCitasHttpClient`.

Para funcionar, necesita que el servidor de citas esté disponible en el puerto 8080. Los datos se mantienen en memoria.

**Justificación:** seguir la misma estructura que los módulos anteriores.

### Ampliación compatible del módulo de citas

**Decisión:** ampliar el módulo `citas` con métodos nuevos, sin modificar el comportamiento de los existentes. 

**Justificación:** cumplir RNF-MAN-07 (nuevos casos de uso sin modificar los existentes).

### Pruebas independientes del idioma

**Decisión implementada en la PR #52:** en `GestionCitasGUITest`, obtener el título del aviso con `UIManager.getString("OptionPane.messageDialogTitle")` en lugar de escribir "Message".

**Justificación:** el título por defecto de `JOptionPane` depende del idioma del sistema, y la prueba fallaba con idioma español. El fallo estaba en la prueba, no en la aplicación.

### Organización de las pruebas

**Decisión:** mantener las pruebas en `src/test/java` de cada módulo, con clases de equivalencia, valores límite y conjetura de errores. La tabla de casos está en la wiki, página "Iteración 9", apartado "Pruebas".

**Resultado:** La ejecución de `mvn clean verify` termina correctamente, sin fallos, errores ni pruebas omitidas.

### Uso de la Inteligencia Artificial
**Decisión:** la propuesta del código rehecho del servidor y del cliente se generó con un asistente de IA (Claude). Ayudó a la generación de las pruebas, todo ello controlado por Sheila y Celia, comprobando su correcto funcionamiento. 


### Trazabilidad

- [PR #52 — Integración de CDU9](https://github.com/SheilaCS/ISO2-2026-C201/pull/52).
- [Documentación de la iteración 9](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-09).
La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.

## Iteración 10 — CDU10: Gestionar roles y permisos (RF18)

### Servicio y almacenamiento

**Decisión:** definir el contrato en `IRolesService`, implementado por `RolesServiceImpl`, y separar el almacenamiento mediante `RepositorioRoles` y `RepositorioRolesEnMemoria`. Las acciones del sistema se representan con el enum `Permiso` y se reutiliza el enum `Rol` del CDU1.

El repositorio empieza con los cuatro usuarios de demostración y con los permisos que el sistema ya aplica (por ejemplo, `GESTIONAR_PACIENTES` para el administrativo y `REGISTRAR_REALIZACION` para el médico).

**Justificación:** seguir la misma estructura que el resto de casos de uso y mantener los datos en memoria sin incorporar una base de datos.

### Reglas de negocio

**Decisión:** aplicar las siguientes reglas:

- Solo se puede consultar o cambiar el rol de usuarios existentes.
- Un administrador no puede cambiar su propio rol.
- El sistema debe conservar al menos un administrador.
- No se puede retirar al rol `ADMINISTRADOR` el permiso `GESTIONAR_ROLES`.
- La comprobación y el cambio se realizan como una sola operación.

**Justificación:** evitar que el sistema quede sin nadie capaz de gestionar roles y permisos.

### Comunicación y permisos

**Decisión:** comunicar `RolesHttpClient` con `GestionRolesHttpServer` mediante HTTP, en el puerto 8091, con formularios codificados en UTF-8. El servidor autentica con HTTP Basic mediante el servicio del CDU1 y solo atiende a los usuarios con el permiso `GESTIONAR_ROLES`: responde 401 ante credenciales inválidas y 403 sin ese permiso.

**Justificación:** comprobar el permiso, y no un rol fijo, hace que el propio CDU10 sea configurable. Los puertos 8080 a 8090 ya están en uso.

### Alcance

**Decisión:** en esta iteración, el inicio de sesión y los demás servidores siguen utilizando los roles predefinidos. Su conexión con la gestión de roles se abordará en una iteración posterior.

**Justificación:** modificar el CDU1 y el control de acceso del resto de servidores afectaría a todos los casos de uso ya integrados.

### Pruebas

**Decisión:** mantener las pruebas en `src/test/java`, con `@DisplayName` en español y la estructura preparar, ejecutar y comprobar. Las pruebas del cliente utilizan el servidor real en un puerto libre.

Las pruebas de acceso no autorizado comprueban que `MEDICO`, `PACIENTE` y `ADMINISTRATIVO` reciben 403 en las cuatro operaciones (12 casos) y que los roles y permisos no cambian tras el rechazo. También se comprueba que, al conceder `GESTIONAR_ROLES` a otro rol, este obtiene acceso.

**Resultado:** 52 pruebas superadas: 34 del servidor y 18 del cliente.

### Casos de prueba con clases de equivalencia y pairwise

**Fecha:** 01/12/2026

**Decisión:** aplicar a las operaciones `cambiarRol` y `concederPermiso`/`retirarPermiso` el criterio de pairwise fijado en la sección «Pruebas — Combinación de valores de prueba»: los valores válidos se combinan por pairwise y cada valor no válido se prueba por separado.

| Operación | Combinaciones válidas | Casos pairwise | Casos de error | Total |
|---|---:|---:|---:|---:|
| `cambiarRol` | 16 | 8 | 6 | 14 |
| `concederPermiso` / `retirarPermiso` | 16 | 8 | 3 | 11 |

Las pruebas existentes cubrían los casos de error, pero no las combinaciones válidas. Se corrige en la rama `bugfix/tests-pairwise-cdu10`, que **solo añade pruebas** (`RolesServiceImplPairwiseTest`, 25 casos parametrizados) y no modifica el código de producción.

**Resultado:** 25 pruebas nuevas superadas. Las tablas de clases de equivalencia y de casos están en la wiki, página «Iteración 10».

### Uso de la inteligencia artificial

**Fecha:** 09/12/2026

**Decisión:** dejar constancia de qué partes de la Iteración 10 se han hecho con un asistente de IA (Claude):

- **Documentación:** los diagramas de análisis, diseño y secuencia se generaron en PlantUML con IA a partir del código del CDU10, y la wiki «Iteración 10» se redactó con su ayuda siguiendo el modelo de la Iteración 9. El integrante del equipo revisó los diagramas contra el código, hizo el análisis textual en Visual Paradigm, ejecutó las pruebas y comprobó los resultados.
- **Código y pruebas:** el código de producción y las pruebas del CDU10 (servidor, cliente y las pruebas pairwise de la rama `bugfix/tests-pairwise-cdu10`) se generaron con IA a partir de las interfaces y las convenciones del CDU1 y del resto de iteraciones. El autor del código, Juan Manuel Ferrero, definió el alcance y las reglas de negocio (no cambiar el propio rol, conservar al menos un administrador y no retirar `GESTIONAR_ROLES` al administrador), revisó cada clase, ejecutó las pruebas y `mvn clean verify` y registró las decisiones de la iteración.

**Justificación:** el profesorado pidió indicar en cada iteración qué partes se han hecho con IA y cuáles ha realizado o supervisado el equipo.

### Trazabilidad

- [Issue #19 — Entregar Iteración 10 (RF18)](https://github.com/SheilaCS/ISO2-2026-C201/issues/19).
- [Documentación de la iteración 10](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteraci%C3%B3n-10).

La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.


## Iteración 11 — CDU11: Auditoría de actividades y accesos (RF19)

### Corrección del requisito

**Fecha:** 28/11/2026

**Decisión:** asociar el CDU11 al RF19 (Auditoría de actividades y accesos a datos clínicos) y no al RF18. Se elimina del CDU11 la gestión propia de roles y permisos (`verificarPermiso` y sus reglas fijas), y se utilizan los roles y permisos del CDU10.

**Justificación:** el RF18 (Gestionar roles y permisos) corresponde al CDU10 de la Iteración 10. La primera versión del CDU11, integrada en `develop` el 26/11 (PR #72), mantenía reglas de permisos propias que duplicaban esa funcionalidad y podían dar resultados distintos. Según la página "Requisitos y casos de uso", el RF19 depende del RF18 porque necesita saber quién accede y con qué rol.

### Rama de la corrección: por qué no se usó un hotfix

**Decisión:** corregir el CDU11 en su propia rama de caso de uso, `feature/cdu11-calidad-seguridad`, actualizada antes con `develop` para incorporar el CDU10, e integrarlo de nuevo en `develop` mediante una pull request revisada (PR #81). No se creó una rama `hotfix`.

**Justificación:**

- Según el plan de gestión de la configuración (trabajo teórico 1, Tabla 31 y apartado 4.3.3), una rama `hotfix/X.Y.Z+1` se crea **desde la etiqueta de una versión ya publicada en `main`** y corrige un defecto grave de esa versión. El 28/11 no se había publicado ninguna versión: `main` no tenía etiquetas y la v1.0.0 se publicó el 30/11.
- El error no era un defecto puntual, sino que el caso de uso estaba asociado a un requisito equivocado. La corrección pertenece al propio CDU11, por lo que se hizo en su rama, que es la unidad de trabajo del plan ("una rama por caso de uso"). Antes de corregir fue necesario actualizar la rama con `develop`, porque la nueva versión utiliza las clases del CDU10, que se habían integrado después.
- Se mantuvo el nombre original de la rama (`calidad-seguridad`) para conservar la trazabilidad con la primera versión y con la PR #72.

**Resultado:** el código corregido (commit `fix(cdu11)`) y las pruebas ampliadas, a cargo de Miriam, se integraron en `develop` el 28/11 mediante la PR #81 y forman parte de la v1.0.0. Excepcionalmente, la rama no se borró tras la PR #72, para poder reutilizarla en la corrección.

### Servicio y almacenamiento

**Decisión:** definir el contrato en `ISeguridadService`, implementado por `SeguridadServiceImpl`. El servicio recibe un `IRolesService` (CDU10) en su constructor y almacena los registros de auditoría en memoria. Cada registro incluye la fecha y hora, el usuario, su rol, la acción y los detalles.

**Justificación:** seguir la misma estructura que el resto de casos de uso y mantener los datos en memoria sin incorporar una base de datos. Recibir el servicio de roles por el constructor permite probar el servicio con un servicio de roles simulado.

### Reglas de negocio

**Decisión:** aplicar las siguientes reglas:

- El usuario de cada registro es siempre el usuario autenticado, nunca un dato enviado por el cliente.
- El rol de cada registro se obtiene del servicio de roles del CDU10. Si el usuario no tiene rol, se registra como `DESCONOCIDO`.
- Solo los usuarios con el permiso `CONSULTAR_AUDITORIA` pueden consultar la auditoría.
- Las consultas a la auditoría, tanto permitidas como denegadas, también quedan registradas.
- No se puede registrar una acción vacía.

**Justificación:** garantizar la trazabilidad de los accesos y evitar que un cliente manipulado pueda registrar acciones en nombre de otro usuario o consultar la auditoría indicando un rol falso.

### Comunicación y permisos

**Decisión:** comunicar `SeguridadHttpClient` con `SeguridadHttpHandler` mediante HTTP, en `127.0.0.1`, puerto 8087, con formularios codificados en UTF-8. Las operaciones son `GET /seguridad`, `POST /seguridad/registrar` y `GET /seguridad/logs`. El servidor autentica con HTTP Basic mediante el servicio del CDU1: responde 401 ante credenciales inválidas y 403 sin el permiso `CONSULTAR_AUDITORIA`.

**Justificación:** comprobar el permiso, y no un rol fijo, mantiene la misma pauta que el CDU10. En la primera versión, el rol se recibía como parámetro del cliente, por lo que cualquier usuario podía consultar la auditoría indicando `ADMINISTRADOR`.

### Interfaz del cliente

**Decisión:** construir `SeguridadGUI` con `JFrame` y `DISPOSE_ON_CLOSE`, formulario `GridLayout(4, 2)` con los campos `Usuario`, `Contraseña`, `Acción a registrar` y `Detalles`, y dos botones `Registrar acción` y `Ver auditoría`. El resultado se muestra en un `JTextArea` no editable. `SeguridadGUI(SeguridadHttpClient)` permite inyectar un cliente simulado para las pruebas.

**Justificación:** mantener la misma pauta visual y de inyección de dependencias que el resto de pantallas Swing del proyecto.

### Alcance

**Decisión:** en esta iteración, el servidor de auditoría utiliza su propia instancia en memoria del servicio de roles. Los cambios realizados desde la pantalla de Gestión de roles (CDU10) no se reflejan en él. Los demás servidores tampoco registran todavía sus accesos en la auditoría.

**Justificación:** igual que en el CDU10, conectar los servidores con la gestión de roles y con la auditoría afectaría a todos los casos de uso ya integrados. Se abordará en una iteración posterior.

### Pruebas

**Decisión:** mantener las pruebas en `src/test/java`, con `@DisplayName` en español y la estructura preparar, ejecutar y comprobar. Los casos se diseñan con clases de equivalencia, valores límite y conjetura de errores. Las tablas están en la wiki, página "Iteración 11", apartado "Pruebas".

Las pruebas de acceso no autorizado comprueban que `MEDICO`, `PACIENTE` y `ADMINISTRATIVO` reciben 403 al consultar la auditoría y que el intento queda registrado. También se comprueba que, al conceder `CONSULTAR_AUDITORIA` a otro rol, este obtiene acceso.

**Resultado:** 55 pruebas superadas: 30 del servidor y 25 del cliente.

### Uso de la inteligencia artificial

**Decisión:** la propuesta del código corregido del servidor y del cliente se generó con un asistente de IA (Claude) a partir del enunciado, la página "Requisitos y casos de uso" y las interfaces del CDU1 y del CDU10. Yasmine revisó el código, lo ejecutó contra el servidor real y comprobó los casos de error antes de integrarlo. También se generó el código de as pruebas, Miriam se encargó de verificar que estaban bien implementadas, que coincidían con las clases de equivalencia y valores seleccionados.  

**Justificación:** el profesorado pidió indicar qué partes se han hecho con IA y cuáles ha revisado el equipo.

### Trazabilidad

- [Issue #20 — Entregar Iteración 11 (RF19)](https://github.com/SheilaCS/ISO2-2026-C201/issues/20).
- [PR #72 — Integración de CDU11](https://github.com/SheilaCS/ISO2-2026-C201/pull/72).
- [PR #81 — Corrección del CDU11 (RF19)](https://github.com/SheilaCS/ISO2-2026-C201/pull/81).
- [Documentación de la iteración 11](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-11).

La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.


## Iteración 12 — CDU12: Historial de pruebas (RF04)

### Acceso a las pruebas realizadas mediante una interfaz

**Decisión:** el servicio de historial no accede directamente a la lógica de otros módulos. Utiliza la interfaz `IHistorialPruebasProveedor` y su implementación `ProveedorHistorialRealizacion`, que consulta por HTTP, en cada petición, al servidor de realizaciones de la iteración 7 (puerto 8086) y al servidor de citas (puerto 8080). El historial no guarda datos propios.

**Justificación:** reducir las dependencias entre casos de uso y poder probar `HistorialServiceImpl` con un proveedor simulado. Cumple el criterio de integración por interfaz del plan de calidad.

### Servidor y comunicación

**Decisión:** definir el contrato en `IHistorialService`, implementado por `HistorialServiceImpl`, y exponerlo por HTTP con `GestionHistorialHttpServer` en `127.0.0.1`, puerto 8088, mediante `GET /historial?paciente=ID`. El cliente `GestionHistorialGUI` valida con `ValidacionesHistorial` y se comunica mediante `HistorialHttpClient`.

Para funcionar, necesita que estén disponibles los servidores de realizaciones y de citas. Si no lo están, responde 503.

**Justificación:** seguir la misma estructura que los módulos anteriores. Se usa el puerto 8088 porque el 8085 lo utiliza el servidor de informes (CDU8).

### Control de acceso y cuenta de servicio

**Decisión:** el servidor identifica al usuario con HTTP Basic. El médico puede consultar el historial de cualquier paciente, y el paciente solo el del número vinculado a su usuario mediante `IVinculoPaciente`. El resto de roles recibe 403, y sin credenciales válidas, 401. Cada consulta queda anotada en `RegistroConsultas`.

Como el servidor de realizaciones solo admite al rol `MEDICO`, `ProveedorHistorialRealizacion` lo consulta con una cuenta de servicio, configurable con `historial.servicio.usuario` y `historial.servicio.clave` (por defecto, la de la demostración).

**Justificación:** el servidor no se fía del identificador que envía el cliente, sino del usuario autenticado. Reenviar las credenciales del paciente haría que recibiera 403 de realizaciones. Cumple las pruebas de acceso no autorizado que el plan de calidad exige en los casos de uso clínicos.

### Limitaciones conocidas

**Decisión:** aceptar dos limitaciones.

- El tipo de prueba se muestra como «Prueba de la solicitud N», porque el módulo de solicitudes no lo almacena.
- Los vínculos usuario-paciente están en memoria (`VinculoPacienteEnMemoria`): por defecto solo existe `paciente.demo` → paciente 1, y se amplían con la propiedad `historial.vinculos`. El CDU4 no relaciona hoy usuarios con pacientes.

**Justificación:** no cargar datos que ningún módulo guarda. Al acceder por interfaz, bastará con sustituir esas implementaciones cuando existan los datos reales.

### Organización de las pruebas

**Decisión:** mantener las pruebas en `src/test/java` de cada módulo, con clases de equivalencia, valores límite y conjetura de errores, mediante `@ParameterizedTest` y `assertThrows`. Incluyen pruebas de acceso no autorizado y una prueba de extremo a extremo con servidores falsos de realizaciones y citas. La tabla de casos está en la wiki, página "Iteración 12", apartado "Pruebas".

**Resultado:** `mvn clean verify` termina correctamente, sin fallos, errores ni pruebas omitidas. La cobertura del paquete `historial` supera el 90 % de líneas.

### Uso de la inteligencia artificial

**Decisión:** Claude se utilizó como apoyo para preparar las propuestas del código y de las pruebas del CDU12 (historial de pruebas), incluidas las de acceso no autorizado. Sheila revisó el código, ejecutó `mvn clean verify` y comprobó el funcionamiento antes de integrarlo.

### Trazabilidad

- [PR #70 — Integración de CDU12](https://github.com/SheilaCS/ISO2-2026-C201/pull/70).
- [Documentación de la iteración 12](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-12).
La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.


## Iteración 13 — CDU13: Recibir notificaciones y recordatorios (RF03)

### Generación de los avisos al consultar la bandeja
**Decisión:** los avisos no los envían los otros módulos. Los genera `IntegracionNotificaciones` cada vez que el usuario consulta su bandeja, preguntando por HTTP a citas (8080), solicitudes (8083), parámetros (8084) e informes (8085). Hay cuatro tipos de aviso: `CITA`, `RECORDATORIO`, `PREPARACION` e `INFORME`. La preparación se obtiene del protocolo `preparacion.<tipo de prueba>` configurado en el CDU5.
**Justificación:** los módulos ya integrados no publican eventos, y así no hay que modificarlos. Los avisos están siempre al día con los datos de origen.

### Avisos sin duplicar y retirada de recordatorios
**Decisión:** cada aviso tiene una clave de evento formada por la cita, su fecha y su estado (por ejemplo, `recordatorio:<id>:<fecha>:<estado>`). Una misma clave no genera dos avisos. Si la cita se reprograma o se cancela, la clave cambia y se retira el recordatorio anterior. Las citas canceladas o ya pasadas no generan recordatorio.
**Justificación:** consultar la bandeja varias veces no debe repetir avisos, y un recordatorio de una cita que ya no es válida confundiría al paciente.

### Antelación del recordatorio
**Decisión:** el recordatorio aparece 24 horas antes de la cita. Se puede cambiar con la propiedad `notificaciones.recordatorio.horas`, entre 1 y 720 horas.
**Justificación:** RF03 no fija la antelación. Se elige un valor habitual y se deja configurable sin tocar el código.

### Servidor y comunicación
**Decisión:** el servicio guarda las notificaciones en memoria y se expone por HTTP con `NotificacionesHttpServer` en el puerto 8094, con `GET /notificaciones` y `POST /notificaciones/{id}/leida`. Las notificaciones solo se muestran dentro de la aplicación, sin correo ni SMS.
**Justificación:** seguir la estructura de los demás módulos. El envío por correo o SMS necesitaría sistemas externos que quedan fuera del alcance.

### Control de acceso
**Decisión:** autenticación HTTP Basic con el CDU1. Solo pueden usarlo los roles `PACIENTE` y `MEDICO`; el resto recibe `403`. El destinatario siempre es el usuario autenticado, y el servidor no admite parámetros de consulta. Si alguien intenta marcar un aviso de otro usuario, recibe `404` y el aviso no cambia. El paciente solo ve los avisos de su paciente vinculado (propiedad `historial.vinculos`, la misma del CDU12). El médico solo ve las citas de los pacientes vinculados en las que es el médico asignado.
**Justificación:** el servidor no se fía de lo que envía el cliente (RNF-SEG-02 y RNF-SEG-04). Con `404` no se revela si existe el aviso de otro usuario, y marcar como leída no puede modificar datos ajenos (RNF-SEG-05).

### Consulta a los módulos de origen
**Decisión:** el servidor consulta los otros módulos con una cuenta de servicio configurable (`notificaciones.origen.usuario` y `notificaciones.origen.clave`). Si un módulo de origen no responde o devuelve datos de otro paciente, responde `503` y conserva los avisos anteriores. La sincronización se aplica entera o no se aplica, sin cambios parciales.
**Justificación:** un fallo de otro módulo no debe borrar ni dejar a medias la bandeja del usuario.

### Cliente
**Decisión:** `NotificacionesHttpClient` consulta los avisos y los marca como leídos. `NotificacionesGUI` muestra las credenciales, la tabla de avisos y los botones «Actualizar» y «Marcar como leída», y hace las peticiones en segundo plano.
**Justificación:** la pantalla no se bloquea mientras se espera a los módulos de origen.

### Limitaciones conocidas
**Decisión:** se aceptan tres limitaciones:
- el acceso se comprueba con el rol y no con los permisos del CDU10;
- las notificaciones se pierden al reiniciar el servidor, porque se guardan en memoria;
- un paciente sin vínculo recibe `503` en lugar de un error propio.
**Justificación:** son coherentes con el resto del MVP, que tampoco tiene persistencia. Se pueden corregir sin cambiar el contrato HTTP.

### Versión del módulo
**Decisión:** la PR #89 no cambió las versiones Maven. Los módulos quedaron en `1.12.0`, la versión del CDU13 en el plan de versiones, al preparar la v1.0.0.
**Justificación:** la numeración se acordó en grupo durante la liberación.

### Organización de las pruebas
**Decisión:** mantener las pruebas en `src/test/java` de cada módulo, con clases de equivalencia, valores límite y conjetura de errores.
**Resultado:** `mvn clean verify` termina correctamente.
- Servidor: 29 pruebas (`NotificacionesServiceTest` 10, `NotificacionesHttpServerTest` 12 e `IntegracionNotificacionesTest` 7). Cobertura del paquete `notificaciones`: 349 de 370 líneas (94,32 %) y 89,08 % de ramas.
- Cliente: 17 pruebas (`NotificacionesHttpClientTest` 10 y `NotificacionesGUITest` 7). Cobertura de `cliente.notificaciones`: 152 de 163 líneas (93,25 %) y 95,24 % de ramas.
- Las pruebas de acceso no autorizado comprueban `401`, `403` para administrativo y administrador, y que el médico no ve ni marca avisos ajenos.
- Ampliación con clases de equivalencia y pairwise (10/12/2026): `NotificacionesServicePairwiseTest` combina por pares el tipo de aviso (4 valores), la disponibilidad (pasada, el instante actual como límite y futura) y los textos con o sin espacios exteriores. Son 12 casos frente a las 24 combinaciones completas, y en cada uno se comprueba el aviso guardado, si aparece en la bandeja y si se puede marcar como leído. Las clases no válidas se siguen probando por separado en `NotificacionesServiceTest`. Las tablas están en la wiki de la iteración 13. Se preparó en la rama `bugfix/tests-pairwise-cdu13`; Claude propuso la matriz y proporcionó el código de la prueba, y Juan Manuel lo incorporó y ejecutó todas las pruebas.

**Corrección de la estructura (06/12/2026):** la implementación inicial no tenía interfaz y el servidor HTTP dependía de la clase concreta `NotificacionesService`. Se añade `INotificacionesService` y la clase pasa a llamarse `NotificacionesServiceImpl`. No cambia la lógica ni el resultado de las pruebas.

### Uso de la inteligencia artificial

**Fecha:** 09/12/2026

**Decisión:** dejar constancia de qué partes de la Iteración 13 se han hecho con ayuda de un asistente de IA:

- **Código y pruebas:** el código del servidor y del cliente y sus pruebas (PR #89) se generaron con ayuda de un asistente de IA. Mateo Bretaño revisó la organización de las clases, el contrato HTTP y las comprobaciones de acceso, los incorporó al proyecto, ejecutó `mvn clean verify` y comprobó la cobertura con JaCoCo. Sheila revisó y aprobó la PR.
- **Corrección de la estructura (PR #118):** en la revisión del proyecto se detectó que el servidor HTTP dependía de la clase concreta. Juan Manuel Ferrero decidió separar `INotificacionesService` de `NotificacionesServiceImpl` y usó un asistente de IA (Claude) para localizar todos los usos de la clase. Él aplicó los cambios en el código y las pruebas, ejecutó `mvn clean verify` y comprobó que el número de pruebas y la cobertura no cambiaban.
- **Diagramas y wiki:** Juan Manuel hizo el análisis textual y los diagramas en Visual Paradigm. Los de diseño y secuencia se obtuvieron por ingeniería inversa de una copia simplificada del código, preparada con ayuda de la IA, y él los revisó contra el código. Tras la PR #118, el diagrama de clases de diseño del servidor se actualizó con ayuda de la IA y él actualizó el de secuencia. La página de la wiki se redactó con ayuda de la IA siguiendo el modelo de las demás iteraciones del trío.

**Justificación:** el profesorado pidió indicar en cada iteración qué partes se han hecho con IA y cuáles ha realizado o supervisado el equipo.

### Trazabilidad
- [Issue #22 — Entregar Iteración 13](https://github.com/SheilaCS/ISO2-2026-C201/issues/22)
- [PR #89](https://github.com/SheilaCS/ISO2-2026-C201/pull/89): implementación, revisada y aprobada por Sheila el 30/11.
- [PR #118](https://github.com/SheilaCS/ISO2-2026-C201/pull/118): corrección de la interfaz del servicio.
- [Wiki: Iteración 13](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteraci%C3%B3n-13)


## Iteración 14 — CDU14: Consultar el estado de solicitudes y agendas (RF08)

### Servicio y origen de los datos

**Decisión:** definir el contrato en `IEstadoSolicitudesService`, implementado por `EstadoSolicitudesServiceImpl`, que no guarda datos propios. Los datos se obtienen a través de la interfaz `IFuentesEstado`, cuya implementación real, `FuentesEstadoHttp`, consulta en directo los servidores de los que depende el RF08:

- Solicitudes (CDU2, RF06): `GET /solicitudes/consultar?id=`.
- Citas (CDU3, RF13): `GET /citas/paciente?paciente=` y `GET /citas/consultar?id=`.
- Realizaciones (CDU7, RF10): `GET /realizaciones?idCita=`.
- Agendas (CDU6, RF14): `GET /agendas/consultar?idMedico=`.

**Justificación:** el RF08 consulta solicitudes, citas y agendas que gestionan otros casos de uso. Consultarlos por HTTP, con la misma pauta que el CDU12, evita duplicar datos y no obliga a modificar ningún módulo ya integrado. La interfaz `IFuentesEstado` permite sustituir los servidores reales por un doble en las pruebas.

### Cálculo del estado

**Decisión:** el estado de una solicitud se representa con el enum `EstadoSolicitud` y se calcula así:

- `PENDIENTE_DE_CITA`: la solicitud existe en el CDU2 y no tiene ninguna cita activa.
- `CITADA`: la solicitud tiene una cita activa en el CDU3 y no consta su realización.
- `REALIZADA`: el CDU7 tiene registrada la realización de esa cita.

Las citas canceladas no cuentan como activas. Si una solicitud tiene varias citas activas, se toma la más reciente. El resultado (`ResultadoEstado`) incluye los datos de la solicitud, de la cita y de la realización que justifican el estado.

**Justificación:** el servidor de citas no permite buscar por solicitud, pero sí listar las citas de un paciente, y cada cita indica su solicitud. Como la solicitud contiene el paciente, el estado se puede obtener sin añadir operaciones al CDU3.

### Comunicación y permisos

**Decisión:** comunicar `EstadoSolicitudesHttpClient` con `EstadoSolicitudesHttpServer` mediante HTTP, en `127.0.0.1`, puerto 8093, configurable con la propiedad `estadosolicitudes.puerto`. Las operaciones son `GET /estado-solicitudes`, `GET /estado-solicitudes/solicitud?id=` y `GET /estado-solicitudes/agenda?idMedico=`. El servidor autentica con HTTP Basic mediante el servicio del CDU1 y comprueba el permiso `SOLICITAR_PRUEBAS` del CDU10. Responde 400 ante identificadores no válidos, 401 ante credenciales inválidas, 403 sin el permiso, 404 si la solicitud no existe y 503 si alguno de los servidores de los que depende no está disponible.

**Justificación:** el actor del RF08 es el médico, que es quien tiene por defecto el permiso `SOLICITAR_PRUEBAS`. Las credenciales del médico se reenvían a los servidores de solicitudes y realizaciones, que también las exigen, de modo que cada servidor aplica su propio control de acceso y no se necesita una cuenta de servicio.

### Interfaz del cliente

**Decisión:** construir `EstadoSolicitudesGUI` con `JFrame` y `DISPOSE_ON_CLOSE`, con los campos `Usuario`, `Contraseña`, `ID Solicitud` e `ID Médico`, y los botones `Consultar estado` y `Consultar agenda`. El resultado se muestra en un `JTextArea` no editable. `ValidacionesEstadoSolicitudes` comprueba los datos antes de enviarlos. `mostrarError(String)` es `protected` y `EstadoSolicitudesGUI(EstadoSolicitudesHttpClient)` permite inyectar un cliente simulado para las pruebas.

**Justificación:** mantener la misma pauta visual y de inyección de dependencias que el resto de pantallas Swing del proyecto.

### Alcance

**Decisión:** el médico consulta las solicitudes de una en una por su identificador y la agenda de un médico por su identificador numérico. No se ofrece un listado de las solicitudes de cada médico.

**Justificación:** el CDU2 solo permite consultar las solicitudes por su identificador, y el CDU6 identifica a los médicos con un número y no con su usuario. Añadir esas operaciones obligaría a modificar módulos ya integrados; se deja como mejora para una iteración posterior.

### Integración en dos pull requests: por qué no se usó un hotfix

**Fecha:** 30/11/2026

**Decisión:** el CDU14 se desarrolló en una rama nueva, `feature/cdu14-estado-solicitudes`, creada desde `develop`, y se integró en dos pull requests desde esa misma rama: la PR #85, con el código del servidor y del cliente, y la PR #88, con las pruebas. Las pruebas no se añadieron en una rama `hotfix`.

**Justificación:**

- No hubo ninguna corrección: el CDU14 se hizo desde el principio para su requisito (RF08), siguiendo la página "Requisitos y casos de uso". Por eso no tiene una sección de corrección como las iteraciones 2, 5, 8 y 11.
- El código se integró primero (PR #85) y las pruebas después (PR #88) porque en el equipo quien implementa no prueba: Yasmine implementó el caso de uso y Miriam escribió las pruebas en la misma rama. Las pruebas pertenecen al propio CDU14, por lo que se mantuvieron en su rama de caso de uso.
- Una rama `hotfix/X.Y.Z+1` se crea desde la etiqueta de una versión ya publicada en `main` y corrige un defecto grave de esa versión (trabajo teórico 1, Tabla 31 y apartado 4.3.3). Las dos pull requests se integraron el 30/11, antes de publicar la v1.0.0 esa misma tarde, de modo que no existía ninguna versión publicada que corregir.

**Resultado:** el código y las pruebas del CDU14 se integraron en `develop` el 30/11 y forman parte de la v1.0.0, aunque estaba previsto para la v1.1.0.

### Pruebas

**Decisión:** mantener las pruebas en `src/test/java`, con clases de equivalencia, valores límite y conjetura de errores. El servicio se prueba con un doble de `IFuentesEstado`, y `FuentesEstadoHttp` con servidores falsos. La tabla de casos está en la wiki, página "Iteración 14", apartado "Pruebas".

**Resultado:** 81 pruebas superadas: 47 del servidor y 34 del cliente.

### Uso de la inteligencia artificial

**Decisión:** la propuesta del código del servidor y del cliente se generó con un asistente de IA (Claude) a partir del enunciado, la página "Requisitos y casos de uso" y las interfaces de los casos de uso de los que depende (CDU1, CDU2, CDU3, CDU6, CDU7 y CDU10). Yasmine revisó el código y lo probó de extremo a extremo contra los servidores reales de solicitudes, citas, realizaciones y agendas antes de integrarlo. Las pruebas fueron revisadas e implementadas por Miriam, se probaron y se redactaron las wikis correspondientes.

**Justificación:** el profesorado pidió indicar qué partes se han hecho con IA y cuáles ha revisado el equipo.

### Trazabilidad

- [Issue #23 — CDU14: Entregar Iteración 14 (RF08)](https://github.com/SheilaCS/ISO2-2026-C201/issues/23).
- [PR #85 — CDU14: Consultar el estado de solicitudes y agendas (RF08)](https://github.com/SheilaCS/ISO2-2026-C201/pull/85).
- [PR #88 — Pruebas del CDU14](https://github.com/SheilaCS/ISO2-2026-C201/pull/88).
- [Documentación de la iteración 14](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-14).

La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.


## Iteración 15 — CDU15: Listas de espera y huecos (RF15)

### Acceso a los datos mediante interfaces

**Decisión:** el servicio de lista de espera no accede directamente a la lógica de otros módulos. Utiliza tres interfaces: `ISolicitudesPendientesProveedor` (solicitudes en espera), `IHuecosProveedor` (huecos libres) e `IAsignadorCitas` (asignación de la cita). Esta última tiene una implementación real, `AsignadorCitasHttp`, que llama por HTTP a `POST /citas/asignar` del servidor de citas (puerto 8080).

**Justificación:** reducir las dependencias entre casos de uso y poder probar `ListaEsperaServiceImpl`. Cumple el criterio de integración por interfaz del plan de calidad.

### Servidor y comunicación

**Decisión:** definir el contrato en `IListaEsperaService`, implementado por `ListaEsperaServiceImpl`, y exponerlo por HTTP con `GestionListaEsperaHttpServer` en `127.0.0.1`, puerto 8089, configurable con la propiedad `listaespera.puerto`. El cliente `GestionListaEsperaGUI` valida con `ValidacionesListaEspera` y se comunica mediante `ListaEsperaHttpClient`.

**Justificación:** seguir la misma estructura que los módulos anteriores. Se usa el puerto 8089 porque el 8086 lo utiliza el servidor de realizaciones (CDU7) y el 8088 el de historial (CDU12).

### Control de acceso

**Decisión:** todas las operaciones exigen autenticación Basic de un usuario `ADMINISTRATIVO`. Responde 401 sin credenciales válidas y 403 con otro rol. Las operaciones rechazadas por las reglas de negocio responden 409 con un mensaje.

**Justificación:** la lista de espera maneja datos clínicos de pacientes y solo debe gestionarla personal administrativo.

### Limitaciones conocidas

**Decisión:** aceptar que la lista de espera y los huecos libres se obtengan de un proveedor simulado en memoria (`ProveedorListaEsperaEnMemoria`), porque los módulos de origen no exponen todavía los datos necesarios:

- Solicitudes pendientes: el módulo de solicitudes (CDU2) solo valida y no almacena las solicitudes.
- Huecos libres: el módulo de agendas (CDU6) solo permite consultar la agenda de un médico concreto, y el módulo de citas (CDU3) no ofrece un listado general ni guarda qué médico atiende cada cita.

**Justificación:** mantener el alcance del MVP sin modificar módulos de otros casos de uso (RNF-MAN-07). Al acceder por interfaz, bastará con sustituir el proveedor cuando esos módulos expongan los datos. La asignación de la cita sí es real.

### Organización de las pruebas

**Decisión:** mantener las pruebas en `src/test/java` de cada módulo, con clases de equivalencia, valores límite y conjetura de errores, mediante `@ParameterizedTest` y `assertThrows`. Incluyen pruebas de acceso no autorizado y pruebas del asignador contra un servidor de citas falso. La tabla de casos está en la wiki, página "Iteración 15", apartado "Pruebas".

**Resultado:** `mvn clean verify` termina correctamente, sin fallos, errores ni pruebas omitidas. 

### Uso de la inteligencia artificial

**Decisión:** Claude se utilizó como apoyo para preparar las propuestas del código y de las pruebas del CDU15 (listas de espera y huecos). Celia y Sheila revisaron el código, ejecutaron `mvn clean verify` y comprobaron el funcionamiento antes de integrarlo.

### Trazabilidad

- [PR #74 — Integración de CDU15](https://github.com/SheilaCS/ISO2-2026-C201/pull/74).
- [Documentación de la iteración 15](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-15).
La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.


## Seguridad — Control de acceso por rol en el MVP

### Control de acceso limitado a los casos de uso clínicos

**Decisión:** en la versión 1.0.0, el servidor comprueba la sesión y el rol únicamente en los casos de uso clínicos: CDU1, CDU4, CDU7 y CDU8, y CDU12 en la versión 1.1.0. Responde 401 si no hay sesión y 403 si el rol no corresponde, como ya hace el servidor de pacientes. En los demás casos de uso no se aplica por ahora.

**Justificación:** el plan de calidad exige pruebas de acceso no autorizado en los casos de uso que manejan datos clínicos. Aplicar el control al resto queda fuera del alcance del MVP.

### Limitación conocida

**Decisión:** aceptar que los servidores de Mis citas, citas, agendas, solicitudes y parámetros no comprueben sesión ni rol (hallazgos H-01 y H-02 de la página "Evaluación de calidad").

En Mis citas, el servidor confía en el ID de paciente que recibe en la petición. No hay datos clínicos expuestos, pero sí información de citas.

**Justificación:** mantener el alcance del MVP. La corrección se abordará con la gestión de roles y permisos (RF18), en una versión posterior.

### Trazabilidad

- [Evaluación de calidad](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Evaluaci%C3%B3n-de-calidad) 
La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.



## Iteración 16 — CDU16: Prescribir seguimientos periódicos (RF07)

### Necesidad de nuevas citas

**Decisión:** al prescribir un seguimiento, el sistema calcula la fecha prevista de cada revisión y crea en el CDU2 una solicitud por revisión. Esas solicitudes son la "necesidad de nuevas citas" del RF07: aparecen como pendientes de cita (CDU14) y el personal administrativo las cita con el CDU3, como cualquier otra solicitud. La justificación de cada solicitud indica el seguimiento, el número de revisión y su fecha prevista, por ejemplo: "Seguimiento 1: revisión 2 de 4, prevista para 2027-07-15".

**Justificación:** el RF07 depende del RF06 y del RF13. Reutilizar la solicitud del CDU2 permite que las revisiones sigan el mismo circuito de citación que el resto de pruebas, sin añadir operaciones al CDU2 ni al CDU3. Crear directamente las citas obligaría a elegir hora y sala en nombre del personal administrativo.

### Acceso a las solicitudes mediante una interfaz

**Decisión:** el servicio no accede directamente a la lógica del CDU2. Utiliza la interfaz `IGeneradorSolicitudes` y su implementación `GeneradorSolicitudesHttp`, que llama a `POST /solicitudes/crear` del servidor de solicitudes (puerto 8083, propiedad `solicitudes.puerto`). Reenvía las credenciales del médico, de modo que el CDU2 aplica su propio control de acceso y registra al médico como autor de la solicitud.

**Justificación:** cumple el criterio de integración por interfaz del plan de calidad, con la misma pauta que el CDU14, y permite probar `SeguimientosServiceImpl` con un generador falso.

### Servicio y almacenamiento

**Decisión:** definir el contrato en `ISeguimientosService`, implementado por `SeguimientosServiceImpl`. Cada seguimiento se representa con el record `Seguimiento` y cada revisión con el record `Revision` (número, fecha prevista y solicitud generada). Los seguimientos se guardan en memoria mediante `RepositorioSeguimientos` y `RepositorioSeguimientosEnMemoria`. Los errores se comunican con `SeguimientosException`, cuyos códigos son `DATOS_INVALIDOS`, `NO_ENCONTRADO`, `OPERACION_NO_PERMITIDA` y `SERVICIO_NO_DISPONIBLE`. La prioridad reutiliza el enum `Prioridad` del CDU2. El servicio recibe un `Clock` para que las pruebas usen una fecha fija.

**Justificación:** seguir la misma estructura que el resto de casos de uso y mantener los datos en memoria sin incorporar una base de datos.

### Reglas de negocio

**Decisión:** aplicar las siguientes reglas:

- El ID de paciente debe ser un entero mayor que 0.
- El tipo de prueba (máximo 100 caracteres) y la indicación clínica (máximo 500) son obligatorios.
- La prioridad debe ser `URGENTE`, `PREFERENTE` u `ORDINARIO`, sin distinguir mayúsculas.
- Los meses entre revisiones deben estar entre 1 y 24, y el número de revisiones entre 1 y 12.
- La primera revisión debe tener el formato AAAA-MM-DD, no puede ser anterior a hoy ni posterior a dentro de 365 días.
- Las fechas se calculan sumando meses a la primera revisión, de modo que el ajuste de fin de mes no se arrastra (31 de enero, 28 de febrero, 31 de marzo).
- Un paciente no puede tener dos seguimientos activos del mismo tipo de prueba. Un seguimiento está activo mientras su última revisión no haya pasado.
- El médico del seguimiento es siempre el usuario autenticado.
- Solo el médico que prescribió el seguimiento puede generar sus solicitudes pendientes.

**Justificación:** evitar seguimientos sin información clínica útil o con periodicidades sin sentido, impedir duplicados y garantizar la trazabilidad de quién prescribe cada seguimiento.

### Fallos del servidor de solicitudes

**Decisión:** si el CDU2 no responde o rechaza una solicitud, el seguimiento se guarda igualmente y las revisiones sin solicitud quedan "pendientes de generar". La generación se detiene en el primer fallo. El médico puede reintentarlo con `POST /seguimientos/{id}/generar`, que responde 503 si el CDU2 sigue sin estar disponible. Las escrituras se serializan para no duplicar seguimientos ni solicitudes.

**Justificación:** no perder la prescripción del médico por una caída temporal de otro servidor, y no crear dos veces la misma solicitud.

### Comunicación y permisos

**Decisión:** comunicar `SeguimientosHttpClient` con `GestionSeguimientosHttpServer` mediante HTTP, en `127.0.0.1`, puerto 8095, configurable con la propiedad `seguimientos.puerto`. Las operaciones son `POST /seguimientos`, `GET /seguimientos?id=`, `GET /seguimientos?paciente=` y `POST /seguimientos/{id}/generar`. El servidor autentica con HTTP Basic mediante el servicio del CDU1 y comprueba el permiso `SOLICITAR_PRUEBAS` del CDU10. Responde 400 ante datos incorrectos, 401 ante credenciales inválidas, 403 sin el permiso, 404 si el seguimiento no existe, 409 si se incumple una regla de negocio y 503 si el servidor de solicitudes no está disponible.

**Justificación:** prescribir un seguimiento es prescribir pruebas, por lo que se usa el mismo permiso que el CDU2 y el CDU14 en lugar de añadir uno nuevo al CDU10. Se usa el puerto 8095 porque del 8080 al 8094 ya los usan otros módulos.

### Interfaz del cliente

**Decisión:** construir `GestionSeguimientosGUI` con `JFrame` y `DISPOSE_ON_CLOSE`, con los campos `Usuario`, `Contraseña`, `ID paciente`, `Tipo de prueba`, `Indicación clínica`, `Prioridad` (lista desplegable), `Primera revisión`, `Meses entre revisiones` y `Número de revisiones` (selectores numéricos) e `ID seguimiento`, y los botones `Prescribir seguimiento`, `Consultar seguimiento`, `Generar solicitudes pendientes` y `Seguimientos del paciente`. `ValidacionesSeguimientos` comprueba los datos antes de enviarlos. `GestionSeguimientosGUI(SeguimientosHttpClient)` permite inyectar el cliente en las pruebas.

**Justificación:** mantener la misma pauta visual y de inyección de dependencias que el resto de pantallas Swing. Los selectores numéricos evitan escribir periodicidades fuera de rango.

### Alcance

**Decisión:** no se comprueba que el paciente exista en el CDU4. Al no existir en el CDU2 una operación para anular solicitudes, no se ofrece cancelar un seguimiento: sus solicitudes ya creadas seguirían pendientes de cita.

**Justificación:** conectar con el CDU4 o añadir la anulación al CDU2 obligaría a modificar módulos ya integrados (RNF-MAN-07). Se deja como mejora para una iteración posterior. La consulta del seguimiento por parte del paciente corresponde al CDU17 (RF22), que podrá usar `GET /seguimientos?paciente=`.

### Pruebas

**Decisión:** mantener las pruebas en `src/test/java` de cada módulo, en el mismo paquete que la clase probada, con clases de equivalencia, valores límite y conjetura de errores, mediante `@ParameterizedTest` y `assertThrows`. El servicio se prueba con un generador falso y una fecha fija; el generador, con un servidor de solicitudes falso y con el servidor real del CDU2; el servidor HTTP, arrancándolo en un puerto libre, con pruebas de acceso no autorizado y una prueba de extremo a extremo con el servidor real del CDU2. La tabla de casos está en la wiki, página "Iteración 16", apartado "Pruebas".

**Resultado:** 145 pruebas: 108 del servidor y 37 del cliente.

### Casos de prueba con clases de equivalencia y pairwise

**Fecha:** 02/12/2026

**Decisión:** aplicar a las operaciones `prescribir` y `generarPendientes` el criterio de pairwise fijado en la sección «Pruebas — Combinación de valores de prueba»: los valores válidos se combinan por pairwise y cada valor no válido se prueba por separado.

| Operación | Producto cartesiano | Casos pairwise | Casos de error | Total |
|---|---:|---:|---:|---:|
| `prescribir` | 81 | 9 | 43 | 52 |
| `generarPendientes` | 8 | 4 | 6 | 10 |

En `prescribir` se combinan la prioridad, la fecha de la primera revisión, los meses entre revisiones y el número de revisiones, con tres valores válidos cada uno (los dos límites y uno intermedio), mediante la matriz ortogonal L9(3^4). En `generarPendientes` se combinan el médico (el que prescribió u otro), las revisiones pendientes (sí o no) y el servidor de solicitudes (disponible o caído) mediante la matriz L4(2^3). Los casos de error son los de las pruebas existentes de `SeguimientosServiceImplTest`, que prueban un valor no válido cada vez: `S3` a `S9`, `S11` y `S14` en `prescribir`, y `S19` y `S20` en `generarPendientes`.

Las pruebas existentes cubrían los casos de error y los valores límite, pero no todas las combinaciones válidas pairwise. La PR #98 del CDU16 ya estaba integrada en `develop`, así que se corrige en la rama `bugfix/tests-pairwise-cdu16`, que **solo añade pruebas** (`SeguimientosServiceImplPairwiseTest`, 13 casos parametrizados) y no modifica el código de producción.

**Resultado:** 13 pruebas nuevas superadas. El CDU16 pasa a tener 158 pruebas: 121 del servidor y 37 del cliente. Las tablas de clases de equivalencia y de casos pairwise están en la wiki, página «Iteración 16».

### Uso de la inteligencia artificial

**Fecha:** 02/12/2026

**Decisión:** el código de producción, las pruebas y los diagramas PlantUML del CDU16 se han generado con un asistente de IA (Claude) a partir de las interfaces y las convenciones de las iteraciones anteriores, en concreto las del CDU2, el CDU10 y el CDU14. El integrante del equipo definió el alcance, revisó el código y las reglas de negocio, lo integró en la rama, ejecutó `mvn clean verify` (BUILD SUCCESS, cobertura del paquete del 97 % de líneas) y redactó y revisó la documentación de la wiki.

**Justificación:** el profesorado pidió indicar qué partes se han hecho con IA, cuáles ha realizado o supervisado el equipo y cuánto tiempo se ha ahorrado. Se estima un ahorro de unas 10 horas de las 13 previstas para implementación y pruebas (Tabla 19 del trabajo teórico).

### Trazabilidad

- [Documentación de la iteración 16](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-16).

La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.


## Iteración 17 — CDU17: Consultar seguimiento (paciente) (RF22)

### Servicio y origen de los datos

**Decisión:** definir el contrato en `ISeguimientoPacienteService`, implementado por `SeguimientoPacienteServiceImpl`, que no guarda datos propios. Los seguimientos se obtienen a través de la interfaz `ISeguimientosProveedor`, cuya implementación real, `ProveedorSeguimientosHttp`, consulta en directo el servidor del CDU16 (`GET /seguimientos?paciente=N`, puerto 8095). `ProveedorSeguimientosEnMemoria` permite probar el servicio sin ese servidor. Cada seguimiento se representa con el record `SeguimientoPaciente` y cada revisión con `RevisionPaciente`.

**Justificación:** según la página "Requisitos y casos de uso", el RF22 depende del RF07: solo existe información si se ha prescrito un seguimiento. Consultar el CDU16 por HTTP evita duplicar sus datos y no obliga a modificarlo, con la misma pauta que el CDU12 y el CDU14 (RNF-MAN-07).

### Identificación del paciente

**Decisión:** el paciente se obtiene del usuario autenticado mediante el vínculo usuario-paciente del CDU12 (`IVinculoPaciente` y `VinculoPacienteEnMemoria`, propiedad `historial.vinculos`; por defecto, `paciente.demo` → paciente 1), que ya reutiliza el CDU18. El cliente nunca envía el identificador del paciente.

**Justificación:** el paciente solo debe ver sus propios seguimientos. Reutilizar el mismo vínculo que el CDU12 y el CDU18 mantiene una única forma de saber a qué paciente corresponde cada usuario.

### Cuenta de servicio

**Decisión:** `ProveedorSeguimientosHttp` consulta el servidor del CDU16 con una cuenta de servicio, configurable con las propiedades `seguimientopaciente.servicio.usuario` y `seguimientopaciente.servicio.clave` (por defecto, la de la demostración).

**Justificación:** el servidor del CDU16 solo atiende a usuarios con el permiso `SOLICITAR_PRUEBAS`, que el paciente no tiene. Reenviar las credenciales del paciente haría que recibiera 403. Es la misma solución que utiliza el CDU12 con el servidor de realizaciones.

### Reglas de negocio

**Decisión:** aplicar las siguientes reglas:

- El usuario debe estar vinculado a un paciente. Si no lo está, se responde 403.
- Solo se muestran los seguimientos del paciente vinculado. Si se pide un seguimiento de otro paciente, se responde como si no existiera (404), para no revelar su existencia.
- Un seguimiento está `ACTIVO` mientras su última revisión no haya pasado, y `FINALIZADO` después.
- La próxima revisión es la primera cuya fecha prevista es hoy o posterior.
- Cada revisión se muestra como "fecha pasada", "solicitud registrada" o "solicitud pendiente de registrar".

**Justificación:** mostrar al paciente la información útil de su seguimiento (qué prueba, cada cuánto y cuándo es la próxima revisión) sin exponer datos de otros pacientes.

### Comunicación y permisos

**Decisión:** comunicar `SeguimientoPacienteHttpClient` con `ConsultaSeguimientoHttpServer` mediante HTTP, en `127.0.0.1`, puerto 8096, configurable con la propiedad `seguimientopaciente.puerto`. Las operaciones son `GET /seguimiento-paciente`, `GET /seguimiento-paciente/mis-seguimientos` y `GET /seguimiento-paciente/seguimiento?id=`. El servidor autentica con HTTP Basic mediante el servicio del CDU1 y comprueba el permiso `CONSULTAR_HISTORIAL` del CDU10. Responde 400 ante identificadores no válidos, 401 ante credenciales inválidas, 403 sin el permiso o sin paciente vinculado, 404 si el seguimiento no existe o no es del paciente y 503 si el servidor del CDU16 no está disponible.

**Justificación:** el permiso `CONSULTAR_HISTORIAL` es el que tiene por defecto el paciente para consultar su información clínica. El médico también lo tiene, pero no está vinculado a ningún paciente, por lo que recibe 403; el médico consulta los seguimientos con el CDU16. El puerto 8096 es el siguiente libre: el 8094 lo usa el CDU13 y el 8095 el CDU16.

### Interfaz del cliente

**Decisión:** construir `SeguimientoPacienteGUI` con `JFrame` y `DISPOSE_ON_CLOSE`, con los campos `Usuario`, `Contraseña` e `ID Seguimiento` (opcional), y los botones `Ver mis seguimientos` y `Ver seguimiento`. El resultado se muestra en un `JTextArea` no editable. `ValidacionesSeguimientoPaciente` comprueba los datos antes de enviarlos. La contraseña se limpia de memoria tras utilizarla. `mostrarError(String)` es `protected` y `SeguimientoPacienteGUI(SeguimientoPacienteHttpClient)` permite inyectar un cliente simulado para las pruebas.

**Justificación:** mantener la misma pauta visual y de inyección de dependencias que el resto de pantallas Swing del proyecto.

### Versión del módulo

**Decisión:** los módulos `servidor` y `cliente` pasan a `1.16.0-SNAPSHOT`, la versión asignada al CDU17 en el plan de versiones de los módulos (trabajo teórico 1, apartado 4.5.3 y Tabla 32). El POM padre no cambia.

**Justificación:** cada caso de uso integrado sube una versión menor de los módulos, y el sufijo `-SNAPSHOT` se mantiene hasta la siguiente liberación.

### Alcance

**Decisión:** el CDU17 muestra si cada revisión tiene su solicitud registrada en el CDU2, pero no si ya está citada o realizada. Los vínculos usuario-paciente siguen en memoria.

**Justificación:** conocer la cita y la realización de cada revisión obligaría a consultar también el CDU3 y el CDU7, que no son dependencias del RF22. Se deja como mejora para una iteración posterior. Los vínculos se sustituirán cuando el CDU4 relacione usuarios y pacientes.

### Pruebas

**Decisión:** mantener las pruebas en `src/test/java`, con clases de equivalencia, valores límite, conjetura de errores y casos de acceso no autorizado. El servicio se prueba con `ProveedorSeguimientosEnMemoria` y un vínculo de prueba, y `ProveedorSeguimientosHttp` con un servidor falso del CDU16. La tabla de casos está en la wiki, página "Iteración 17", apartado "Pruebas".

**Resultado:** 118 pruebas superadas: 77 del servidor y 41 del cliente.

### Uso de la inteligencia artificial

**Decisión:** la propuesta del código del servidor y del cliente se generó con un asistente de IA (Claude) a partir del enunciado, la página "Requisitos y casos de uso" y las interfaces de los casos de uso de los que depende (CDU1, CDU16 y CDU10). Yasmine revisó el código y lo probó de extremo a extremo contra los servidores reales antes de integrarlo. Las pruebas son de Miriam.

### Uso de la inteligencia artificial

**Fecha:** 10/12/2026

**Decisión:** el código de producción y de las pruebas se han generado con un asistente de IA a partir de las interfaces y las convenciones de las iteraciones anteriores. El integrante del equipo definió el alcance, revisó el código y las reglas de negocio, lo integró en la rama, ejecutó `mvn clean verify` (BUILD SUCCESS) y redactó y revisó la documentación de la wiki.

**Justificación:** el profesorado pidió indicar qué partes se han hecho con IA, cuáles ha realizado o supervisado el equipo y cuánto tiempo se ha ahorrado.

### Trazabilidad

- [Issue #26 — CDU17: Entregar Iteración 17 (RF22)](https://github.com/SheilaCS/ISO2-2026-C201/issues/26).
- [PR #104 — CDU17: Consultar seguimiento (paciente) (RF22)](https://github.com/SheilaCS/ISO2-2026-C201/pull/104).
- [Documentación de la iteración 17](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-17).

La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.


## Iteración 18 — CDU18: Comunicar incidencias y responder encuestas de satisfacción (RF05)

### Acceso a los datos mediante una interfaz

**Decisión:** el servicio de encuestas no accede directamente a la lógica de otros módulos. Utiliza la interfaz `IEncuestasProveedor` y su implementación `ProveedorEncuestasHttp`, que consulta mediante HTTP al servidor de Mis citas de la iteración 9 (puerto 8082) y al servidor de realización de pruebas de la iteración 7 (puerto 8086).

**Justificación:** reducir las dependencias entre casos de uso y poder probar `GestionEncuestasServiceImpl` con un proveedor simulado. Cumple el criterio de integración por interfaz del plan de calidad.

### Servidor y comunicación

**Decisión:** definir el contrato en `IGestionEncuestasService`, implementado por `GestionEncuestasServiceImpl`, y exponerlo por HTTP con `GestionEncuestasHttpServer` en el puerto 8090. El cliente `GestionEncuestasGUI` valida con `ValidacionesEncuestas` y se comunica mediante `EncuestasHttpClient`.

Para funcionar, necesita que estén disponibles los servidores de Mis citas y realización de pruebas, y de forma indirecta el servidor de citas (puerto 8080).

**Justificación:** seguir la misma estructura que los módulos anteriores y evitar conflictos entre los puertos utilizados por los distintos servidores.

### Servicio y almacenamiento

**Decisión:** representar las incidencias mediante `IncidenciaPaciente` y las encuestas de satisfacción mediante `EncuestaSatisfaccion`. Los registros se almacenan en memoria en el servidor.

**Justificación:** mantener la estructura del proyecto sin incorporar una base de datos en esta fase y separar la lógica de negocio de la comunicación HTTP.

### Reglas de negocio

**Decisión:** aplicar las siguientes reglas.

- El ID de cita debe ser un entero mayor que 0.
- La cita debe pertenecer al paciente autenticado.
- La descripción de la incidencia es obligatoria y no puede superar los 500 caracteres.
- Solo se permite responder a una encuesta cuando la prueba se ha realizado.
- La puntuación debe estar comprendida entre 1 y 5.
- El comentario de la encuesta es opcional y no puede superar los 500 caracteres.
- Solo se permite una encuesta de satisfacción por cita.

**Justificación:** evitar registros incoherentes, impedir encuestas duplicadas y garantizar que el paciente únicamente pueda realizar operaciones sobre sus propias citas.

### Control de acceso

**Decisión:** reutilizar el servicio de autenticación de demostración del proyecto y restringir las operaciones al rol `PACIENTE`. El servidor comprueba las credenciales y la pertenencia de la cita al paciente autenticado.

**Justificación:** evitar accesos no autorizados y garantizar la confidencialidad de los datos asociados a los pacientes.

### Validación en cliente y servidor

**Decisión:** comprobar los datos en el cliente con `ValidacionesEncuestas` antes de enviar la petición y repetir las validaciones correspondientes en el servidor.

**Justificación:** mostrar respuestas rápidas al usuario sin depender únicamente de la validación del cliente.

### Interfaz del cliente

**Decisión:** construir `GestionEncuestasGUI` mediante Java Swing, con los campos `Usuario`, `Clave`, `ID de cita`, `Descripción de incidencia`, `Puntuación` y `Comentario opcional`, y dos botones: `Comunicar incidencia` y `Enviar encuesta`.

Las operaciones se ejecutan mediante `SwingWorker` para evitar bloquear la interfaz durante la comunicación con el servidor. El campo de contraseña se limpia después de cada operación.

**Justificación:** mantener la misma pauta visual que el resto de pantallas Swing, separar la lógica de presentación de la comunicación HTTP y proteger las credenciales del usuario.

### Integración

**Decisión:** desarrollar el cliente, el servidor y sus pruebas en la rama `feature/cdu18-encuestas`, sin modificar los módulos de otros casos de uso.

Antes de la integración se comprobó manualmente el funcionamiento contra los servidores reales de citas, Mis citas y realización de pruebas, registrando correctamente una incidencia y una encuesta de satisfacción.

**Justificación:** garantizar la compatibilidad con las funcionalidades desarrolladas en las iteraciones anteriores y comprobar el funcionamiento completo del CDU18.

### Limitaciones conocidas

**Decisión:** mantener el almacenamiento de incidencias y encuestas en memoria, por lo que los registros se pierden al reiniciar el servidor.

**Justificación:** mantener el alcance del proyecto en esta fase, sin incorporar mecanismos adicionales de persistencia.

### Organización de las pruebas

**Decisión:** mantener las pruebas en `src/test/java` de cada módulo, en el mismo paquete que la clase probada.

- El servicio se prueba mediante proveedores simulados, verificando las reglas de negocio.
- El servidor HTTP se prueba arrancándolo en un puerto libre y realizando peticiones reales.
- El proveedor HTTP se prueba mediante servidores simulados de los módulos dependientes.
- El cliente HTTP y la interfaz gráfica se prueban mediante componentes simulados.
- Se verifican tanto las operaciones correctas como los errores de validación, autenticación y comunicación.
- Los casos de prueba se diseñan mediante clases de equivalencia, valores límite y conjetura de errores.

**Resultado:** se ejecutaron correctamente **88 pruebas automatizadas**:

- **Servidor:** 48 pruebas.
- **Cliente:** 40 pruebas.

La ejecución de `mvn clean verify` termina correctamente, sin fallos, errores ni pruebas omitidas.

### Uso de la Inteligencia Artificial

**Decisión:** Celia y Sheila se apoyaron de Claude y ChatGPT para desarrollar el código del caso de uso 18, así como en la creación de las pruebas, sujetas a los casos de prueba propuestos en la wiki.

### Trazabilidad

- [Documentación de la iteración 18](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteraci%C3%B3n-18).
- [Rama de desarrollo de CDU18](https://github.com/SheilaCS/ISO2-2026-C201/tree/feature/cdu18-encuestas).

La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.

## Iteración 19 — CDU19: Estadísticas del médico (RF11)

### Nueva operación en el CDU2: solicitudes del médico identificado

**Fecha:** 03/12/2026

**Decisión:** añadir al servidor de solicitudes (CDU2) la operación `GET /solicitudes/mias`, que devuelve las solicitudes del médico autenticado con el mismo formato que `GET /solicitudes/consultar`, separadas por una línea en blanco. Se añade `listarPorMedico(String medico)` a `ISolicitudService` y a `SolicitudServiceImpl`. El médico se toma siempre de la sesión, nunca de un parámetro.

**Justificación:** el CDU2 solo permitía consultar una solicitud por su ID, y el RF11 necesita todas las del médico. El cambio solo añade una ruta y un método: no modifica las operaciones existentes ni su formato, por lo que los CDU que ya usan el CDU2 (CDU14 y CDU16) no se ven afectados (RNF-MAN-07). Tomar el médico de la sesión impide consultar las solicitudes de otro (RNF-SEG-02 y RNF-SEG-04). Se añaden 6 pruebas en `SolicitudServiceImplTest` y `SolicitudHttpHandlerTest`.

### Acceso a los datos mediante una interfaz

**Decisión:** el servicio no accede directamente a la lógica de otros módulos. Utiliza la interfaz `IFuentesEstadisticas` y su implementación `FuentesEstadisticasHttp`, que consulta sin modificar nada: `GET /solicitudes/mias` (CDU2, puerto 8083), `GET /citas/paciente?paciente=` y `GET /citas/consultar?id=` (CDU3, puerto 8080) y `GET /realizaciones` (CDU7, puerto 8086). Reenvía las credenciales del médico a los servidores que las exigen. Si un servidor no responde, responde 401/403 o devuelve datos mal formados, lanza `IllegalStateException`.

**Justificación:** cumple el criterio de integración por interfaz del plan de calidad, con la misma pauta que el CDU14 y el CDU16, y permite probar el servicio con unas fuentes falsas.

### Cálculo de las estadísticas

**Decisión:** `EstadisticasServiceImpl` calcula, para las solicitudes del médico dentro del periodo elegido, el resultado `EstadisticasMedico`:

- **Recursos:** total de solicitudes y número por tipo de prueba y por prioridad.
- **Tiempos:** media de días desde la solicitud hasta su primera cita no cancelada, y hasta su realización.
- **Adherencia:** porcentaje de pruebas realizadas sobre las solicitudes citadas. Una prueba realizada cuenta también como citada. Se informa además del número de citas canceladas y de pruebas realizadas con incidencia.

El periodo (`desde` y `hasta`, formato AAAA-MM-DD) es opcional e incluye los dos extremos; si `desde` es posterior a `hasta`, se rechaza. Las citas y realizaciones de solicitudes de otros médicos no se cuentan. Si no hay datos para una media o para la adherencia, se muestra "sin datos".

**Justificación:** el RF11 pide estadísticas de tiempos, recursos y adherencia. Son los datos que ya existen en los CDU2, CDU3 y CDU7, sin añadir almacenamiento nuevo.

### Comunicación y permisos

**Decisión:** comunicar `EstadisticasHttpClient` con `EstadisticasHttpServer` mediante HTTP, en `127.0.0.1`, puerto 8098, configurable con la propiedad `estadisticas.puerto`. La operación es `GET /estadisticas/medico[?desde=&hasta=]`. El servidor autentica con HTTP Basic mediante el servicio del CDU1 y comprueba el permiso `SOLICITAR_PRUEBAS` del CDU10. Responde 400 ante fechas incorrectas o un periodo invertido, 401 ante credenciales inválidas, 403 sin el permiso, 503 si un servidor de origen no está disponible y 500 ante un error interno, sin mostrar sus detalles.

**Justificación:** las estadísticas son las de las pruebas que el médico solicita, por lo que se usa el mismo permiso que el CDU2, el CDU14 y el CDU16, sin añadir uno nuevo al CDU10. No existe ningún parámetro para pedir las estadísticas de otro médico. Se usa el puerto 8098. El 8096 lo utiliza el CDU17 y el 8097 está reservado para el CDU20.

Corrección del puerto (05/12): el CDU19 se integró con el puerto 8096, que ya utilizaba el CDU17, por lo que los dos servidores no podían arrancar a la vez. Se cambia al 8098 en la rama hotfix/puerto-cdu19. Solo cambia el puerto predeterminado, que sigue siendo configurable con estadisticas.puerto.

### Interfaz del cliente

**Decisión:** construir `EstadisticasGUI` con `JFrame` y `DISPOSE_ON_CLOSE`, con los campos `Usuario`, `Contraseña`, `Desde` y `Hasta` (opcionales), el botón `Consultar` y un área de resultado no editable. `ValidacionesEstadisticas` comprueba las credenciales, el formato de las fechas y que el periodo no esté invertido antes de enviar la petición. `EstadisticasGUI(EstadisticasHttpClient)` permite inyectar el cliente en las pruebas.

**Justificación:** mantener la misma pauta visual y de inyección de dependencias que el resto de pantallas Swing, y evitar peticiones que el servidor rechazaría.

### Versión

**Decisión:** los módulos `servidor` y `cliente` pasan a `1.18.0-SNAPSHOT`, que es la versión prevista para la It19 en la Planificación, aunque el CDU17 (1.16.0) todavía no se haya integrado. El POM padre se mantiene en `1.1.0-SNAPSHOT`.

**Justificación:** seguir la regla de versionado del plan (una versión de módulo por caso de uso), igual que se hizo con el CDU18, adelantado con su número previsto.

### Pruebas

**Decisión:** pruebas con clases de equivalencia, valores límite y pairwise, mediante `@ParameterizedTest`. El servicio se prueba con unas fuentes falsas, incluido el pairwise de `desde` × `hasta` (9 casos) y el periodo invertido por separado. Las fuentes, con un servidor HTTP falso. El servidor, arrancándolo en un puerto libre con la autenticación y los roles reales, con pruebas de acceso no autorizado: 5 casos de credenciales no válidas (401) y los roles paciente, administrativo y administrador (403), comprobando que no se calcula nada. En el cliente, las validaciones (con pairwise del periodo), el cliente HTTP y la pantalla.

**Resultado:** 89 pruebas: 46 del servidor del CDU19, 6 nuevas del CDU2 y 37 del cliente. `mvn clean verify`: BUILD SUCCESS. Cobertura de líneas del 95,99 % en `estadisticas` y del 90,00 % en `cliente.estadisticas`.

### Uso de la inteligencia artificial

**Fecha:** 03/12/2026

**Decisión:** el código y las pruebas del CDU19 se han generado con un asistente de IA (Claude) a partir de las convenciones del CDU14 y el CDU16. El integrante del equipo definió el alcance, creó y revisó cada clase, ejecutó las pruebas paso a paso, hizo la prueba manual y redactó la documentación.

**Justificación:** el profesorado pidió indicar qué partes se han hecho con IA y cuáles ha realizado o supervisado el equipo.


### Trazabilidad

- [Documentación de la iteración 19](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-19).
- Issue #28 — Entregar Iteración 19 (RF11).


## Iteración 20 — CDU20: Generar informes operativos (RF16)

### Servicio y origen de los datos

**Decisión:** definir el contrato en `IInformesOperativosService`, implementado por `InformesOperativosServiceImpl`, que no guarda datos propios. Los datos se obtienen a través de la interfaz `IFuentesOperativas`, cuya implementación real, `FuentesOperativasHttp`, consulta en directo los servidores de los que depende el RF16:

- Citas (CDU3, RF13): `GET /citas/consultar?id=`.
- Agendas (CDU6, RF14): `GET /agendas/consultar?idMedico=`.
- Listas de espera (CDU15, RF15): `GET /listaespera`.

Cada informe se representa con un record: `InformeOcupacion` (con un `OcupacionMedico` por médico), `InformeEsperas` e `InformeCancelaciones`. El periodo se representa con `PeriodoInforme`.

**Justificación:** según la página "Requisitos y casos de uso", el RF16 depende del RF13, el RF14 y el RF15, porque agrega la ocupación, las esperas y las cancelaciones que gestionan esos casos de uso. Consultarlos por HTTP evita duplicar sus datos y no obliga a modificar ningún módulo ya integrado (RNF-MAN-07), con la misma pauta que el CDU14, el CDU17 y el CDU19. La interfaz `IFuentesOperativas` permite sustituir los servidores reales por un doble en las pruebas.

### Obtención de las citas

**Decisión:** como el servidor de citas no ofrece un listado completo, `FuentesOperativasHttp` consulta las citas una a una (`GET /citas/consultar?id=1`, `2`, `3`…) hasta encontrar la primera que no existe. El número máximo de consultas se limita con la propiedad `informesoperativos.maximoCitas` (por defecto, 10 000).

**Justificación:** el CDU3 asigna los identificadores de forma consecutiva desde 1 y nunca borra citas (las canceladas se conservan con el estado `CANCELADA`), por lo que la primera que no existe marca el final. Así se obtienen todas las citas sin añadir una operación de listado al CDU3. El límite evita un bucle demasiado largo si el servidor de citas respondiera de forma inesperada.

### Cálculo de los informes

**Decisión:** los informes se calculan así:

- **Ocupación de agendas:** para cada médico indicado, se cuentan los horarios de su agenda dentro del periodo y cuántos tienen al menos una cita no cancelada cuya fecha y hora caen dentro del horario. El informe muestra, por médico y en total, los horarios ocupados, los libres y el porcentaje de ocupación.
- **Tiempos de espera:** para las solicitudes que siguen en la lista de espera, se calculan los días transcurridos desde la fecha de la solicitud hasta hoy. El informe muestra el número de solicitudes por prioridad, la espera media y la espera máxima.
- **Cancelaciones:** para las citas del periodo, se cuentan las canceladas y su porcentaje, y las que tienen un cambio solicitado por el paciente.

**Justificación:** un horario sin cita es un hueco libre, con el mismo criterio que el CDU15. Las citas no guardan el médico, por lo que una cita se asocia al horario de la agenda en el que cae su fecha y hora. La espera se calcula con la lista de espera porque es el dato de espera que ofrece el RF15, del que depende el RF16.

### Reglas de negocio

**Decisión:** aplicar las siguientes reglas:

- El periodo es obligatorio en los informes de ocupación y de cancelaciones. Las fechas tienen el formato AAAA-MM-DD, la final no puede ser anterior a la inicial y el periodo no puede superar 366 días.
- El informe de ocupación necesita entre 1 y 20 identificadores de médico, enteros mayores que 0 y separados por comas. Los repetidos se cuentan una sola vez.
- El informe de tiempos de espera no necesita periodo: se calcula a fecha de hoy.
- El sistema no modifica ningún dato: los informes solo consultan.

**Justificación:** limitar el periodo y el número de médicos evita informes demasiado costosos de calcular, porque cada uno se genera con los datos actuales de tres servidores.

### Comunicación y permisos

**Decisión:** comunicar `InformesOperativosHttpClient` con `InformesOperativosHttpServer` mediante HTTP, en `127.0.0.1`, puerto 8097, configurable con la propiedad `informesoperativos.puerto`. Las operaciones son `GET /informes-operativos`, `GET /informes-operativos/ocupacion?desde=&hasta=&medicos=`, `GET /informes-operativos/esperas`, `GET /informes-operativos/cancelaciones?desde=&hasta=` y `GET /informes-operativos/completo?desde=&hasta=&medicos=`. El servidor autentica con HTTP Basic mediante el servicio del CDU1 y comprueba el permiso `GESTIONAR_AGENDAS` del CDU10. Responde 400 ante datos no válidos, 401 ante credenciales inválidas, 403 sin el permiso y 503 si alguno de los servidores de los que depende no está disponible o rechaza la petición.

**Justificación:** el actor del RF16 es el personal administrativo, que es quien tiene por defecto el permiso `GESTIONAR_AGENDAS`. Se reutiliza este permiso, igual que el CDU8 reutiliza `REGISTRAR_REALIZACION`, para no modificar el CDU10, ya integrado. Las credenciales del administrativo se reenvían al servidor de listas de espera, que también las exige, de modo que cada servidor aplica su propio control de acceso. El puerto 8097 es el siguiente libre: el 8096 lo usan el CDU17 y el CDU19, y el 8100 el CDU22.

### Interfaz del cliente

**Decisión:** construir `InformesOperativosGUI` con `JFrame` y `DISPOSE_ON_CLOSE`, con los campos `Usuario`, `Contraseña`, `Desde`, `Hasta` e `ID Médicos`, y los botones `Ocupación de agendas`, `Tiempos de espera`, `Cancelaciones` e `Informe completo`. El resultado se muestra en un `JTextArea` no editable con letra de ancho fijo. `ValidacionesInformesOperativos` comprueba los datos antes de enviarlos, con los mismos límites que el servidor. La contraseña se limpia de memoria tras utilizarla. `mostrarError(String)` es `protected` e `InformesOperativosGUI(InformesOperativosHttpClient)` permite inyectar un cliente simulado para las pruebas.

**Justificación:** mantener la misma pauta visual y de inyección de dependencias que el resto de pantallas Swing del proyecto. Cada botón solo exige los campos que necesita su informe.

### Versión del módulo

**Decisión:** los módulos `servidor` y `cliente` pasan a `1.19.0-SNAPSHOT`, la versión asignada al CDU20 en el plan de versiones de los módulos (trabajo teórico 1, apartado 4.5.3 y Tabla 32). El POM padre no cambia.

**Justificación:** cada caso de uso integrado sube una versión menor de los módulos, y el sufijo `-SNAPSHOT` se mantiene hasta la siguiente liberación.

### Alcance

**Decisión:** los informes se muestran en pantalla como texto y no se guardan ni se exportan. La ocupación se calcula para los médicos que indica el administrativo, y la espera solo con las solicitudes que siguen en la lista de espera.

**Justificación:** el CDU6 no ofrece un listado de médicos, y el CDU3 no guarda el médico de cada cita ni el CDU15 la fecha en que se citó cada solicitud. Añadir esas operaciones obligaría a modificar módulos ya integrados; se deja como mejora para una iteración posterior. El formato de texto de los informes podrá reutilizarse en el CDU21 (RF21, estadísticas globales), que depende del RF16.

### Pruebas

**Decisión:** mantener las pruebas en `src/test/java`, con clases de equivalencia, valores límite, conjetura de errores y casos de acceso no autorizado. El servicio se prueba con un doble de `IFuentesOperativas` y una fecha fija, y `FuentesOperativasHttp` con servidores falsos de citas, agendas y listas de espera. La tabla de casos está en la wiki, página "Iteración 20", apartado "Pruebas".

**Resultado:** 148 pruebas superadas: 74 del servidor y 74 del cliente.

### Uso de la inteligencia artificial

**Decisión:** la propuesta del código del servidor y del cliente se generó con un asistente de IA (Claude) a partir del enunciado, la página "Requisitos y casos de uso" y las interfaces de los casos de uso de los que depende (CDU1, CDU3, CDU6, CDU10 y CDU15). Yasmine revisó el código y lo probó de extremo a extremo contra los servidores reales de citas, agendas y listas de espera antes de integrarlo. Las pruebas son de Miriam.

**Justificación:** el profesorado pidió indicar qué partes se han hecho con IA y cuáles ha revisado el equipo.

### Trazabilidad

- [Issue #29 — CDU20: Entregar Iteración 20 (RF16)](https://github.com/SheilaCS/ISO2-2026-C201/issues/29).
- [PR #113 — CDU20: Generar informes operativos (RF16)](https://github.com/SheilaCS/ISO2-2026-C201/pull/113).
- [Documentación de la iteración 20](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-20).

La aprobación y la integración de cada cambio se acreditan mediante el historial de su pull request.


## Liberación v1.0.0 (MVP)

### Numeración de la primera versión liberada

**Fecha:** 30/11/2026 · **Acta:** 30/11

**Contexto:** lo habitual en un producto todavía en construcción sería numerar la primera versión como 0.x (por ejemplo, 0.1.0).

**Decisión:** numerar este MVP como **1.0.0**, tras consultarlo con el profesorado. No se crea la etiqueta v0.1.0: la primera versión liberada es la v1.0.0.

**Justificación:** la liberación recoge un conjunto funcional completo, supera la auditoría y es la primera línea base autorizada por el CCB.

**Resultado:** el POM padre se libera como 1.0.0 y los módulos `servidor` y `cliente` como 1.14.0, siguiendo la regla de versionado del plan. La etiqueta `v1.0.0` se crea sobre el commit de fusión de la PR #92, y la GitHub Release «Version 1.0.0 (MVP)» incluye `servidor-1.14.0.jar` y `cliente-1.14.0.jar`. Después de liberar, `main` se fusionó en `develop` (PR #95) y `develop` pasó a 1.1.0-SNAPSHOT (módulos 1.15.0-SNAPSHOT).

### Trazabilidad

- [Release v1.0.0](https://github.com/SheilaCS/ISO2-2026-C201/releases/tag/v1.0.0).
- [PR #92 — Liberación de la v1.0.0](https://github.com/SheilaCS/ISO2-2026-C201/pull/92) y [PR #95 — `main` en `develop`](https://github.com/SheilaCS/ISO2-2026-C201/pull/95).
- [Informe de auditoría de la v1.0.0](https://github.com/SheilaCS/ISO2-2026-C201/blob/2df59b9c042d51317206f5bc11cae7957c302ce7/Plantilla_Trabajo_Auditori%CC%81a_ISOii_v2_0-2.pdf).




## Pruebas — Combinación de valores de prueba (pairwise) y revisión de la cobertura de la v1.0.0

### Criterio de combinación de los valores de prueba

**Fecha:** 01/12/2026 · **Iteraciones:** 3, 6, 9, 12, 15 y 18

**Decisión:** usar **pairwise (todos los pares)** para las operaciones principales de las iteraciones 3, 6, 9, 12, 15 y 18 (`asignarCita`, `crearHorario`, `solicitarCambioCita`, `consultarHistorial`, `asignarHueco` y `responderEncuesta`).

**Motivos:**

- Probar todas las combinaciones (producto cartesiano) es inviable: en estas operaciones salen entre 48 y 240 casos por operación.
- El criterio «cada valor en al menos un caso» (*each use*) es demasiado débil, porque nunca prueba juntos valores de distintos parámetros.
- La mayoría de los fallos que dependen de la combinación de datos se deben a la interacción de solo dos parámetros, de modo que pairwise los detecta con muchos menos casos. Es el equilibrio entre mantenibilidad y capacidad de detección (*minimax*).
- Un criterio n-wise con n ≥ 3 no compensa el coste adicional en un sistema con reglas de negocio sencillas como este.

**Reglas aplicadas:**

- Se combinan por pairwise únicamente los valores válidos, incluidos los valores límite válidos.
- Cada valor no válido se prueba por separado, con el resto de valores válidos, para que un error no enmascare a otro (si hay dos datos incorrectos, el sistema solo informa del primero que comprueba).
- Cuando una combinación está prohibida por una regla de negocio (en la iteración 12, un paciente con el identificador de otro paciente), se excluye de los casos válidos y se prueba como caso de error.
- Los valores límite siguen la variante ligera: el valor del extremo de la clase y el adyacente de la clase vecina. Se incluye `this` (el estado del sistema) como parámetro cuando influye en el resultado.

**Resultado:**

| Iteración | Operación | Producto cartesiano | Casos pairwise | Casos de error | Total |
|---|---|---:|---:|---:|---:|
| 3 | `asignarCita` | 72 | 4 | 5 | 9 |
| 6 | `crearHorario` | 108 | 5 | 5 | 10 |
| 9 | `solicitarCambioCita` | 120 | 4 | 9 | 13 |
| 12 | `consultarHistorial` | 48 | 3 | 6 | 9 |
| 15 | `asignarHueco` | 216 | 4 | 6 | 10 |
| 18 | `responderEncuesta` | 240 | 9 | 7 | 16 |

Las tablas de clases de equivalencia, de valores límite y de casos pairwise están en la página de la wiki de cada iteración, y cada caso se relaciona allí con la prueba que lo implementa.

### Revisión de la cobertura tras la v1.0.0 y rama de corrección

**Contexto:** al contrastar las tablas pairwise con las pruebas de la v1.0.0 (cerrada el 30/11/2026) se comprobó que los casos con valores no válidos estaban cubiertos, pero **la v1.0.0 no cubría todas las combinaciones válidas pairwise** ni algunos valores límite.

**Decisión:** corregirlo después de la v1.0.0 en una rama aparte, `hotfix/tests-pairwise`, creada desde `develop`. La corrección **solo añade pruebas**: no modifica el código de producción ni la v1.0.0 ya liberada (etiqueta, GitHub Release y archivos `.jar`), que se mantienen sin cambios.

| Iteración | Qué no cubrían las pruebas de la v1.0.0 | Pruebas nuevas |
|---|---|---:|
| 3 | Las 4 combinaciones válidas pairwise y el límite «un minuto en el pasado» | 5 |
| 6 | Combinaciones válidas pairwise (médico 7, rango de 1 minuto, «hoy» con horario contiguo) y el solape de 1 minuto | 6 |
| 9 | Las combinaciones válidas con motivo de 1 carácter y con cita confirmada | 4 |
| 12 | Nada: los 9 casos ya estaban cubiertos | 0 |
| 15 | Las 4 combinaciones válidas pairwise (fechas, médicos y primer y último hueco) | 4 |
| 18 | 7 de las 9 combinaciones válidas pairwise | 9 |

**Resultado:** 28 pruebas nuevas en el servidor, implementadas como pruebas parametrizadas (`@ParameterizedTest`) con las combinaciones de las tablas. La ejecución de `mvn clean verify` termina correctamente, sin fallos, errores ni pruebas omitidas. El cambio se revisa mediante pull request con un revisor distinto de su autora.

### Trazabilidad

- Rama `hotfix/tests-pairwise`; la aprobación y la integración se acreditan mediante el historial de su pull request.
- Wikis: [Iteración 3](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-03), [6](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-06), [9](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-09), [12](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-12), [15](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteración-15) y [18](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteraci%C3%B3n-18).


## Iteración 21 — CDU21: Generar estadísticas globales y reportes de uso (RF21)

### Servicio y organización del código

**Decisión:** definir el contrato en `IEstadisticasGlobalesService`, implementado por `EstadisticasGlobalesServiceImpl`, y representar los resultados mediante el record `ReporteGlobal`.

El acceso a los datos de las demás iteraciones se realiza mediante la interfaz `IFuentesEstadisticasGlobales` y su implementación `FuentesEstadisticasGlobalesHttp`.

**Justificación:** separar las responsabilidades, reducir el acoplamiento entre casos de uso y facilitar las pruebas mediante proveedores simulados, manteniendo la arquitectura del proyecto.

### Integración con otras iteraciones

**Decisión:** obtener los datos mediante consultas HTTP a los servicios existentes, sin duplicar su almacenamiento ni sus cálculos.

El CDU21 utiliza las siguientes dependencias:

| Iteración | Información obtenida |
|---|---|
| IT10 — Roles y permisos | Comprobación del rol del usuario. |
| IT11 — Auditoría | Actividades registradas y accesos denegados. |
| IT19 — Estadísticas médicas | Solicitudes, pruebas realizadas e incidencias. |
| IT20 — Informes operativos | Ocupación, cancelaciones y tiempos de espera. |

**Justificación:** reutilizar las funcionalidades existentes y obtener información actualizada de los servicios responsables de cada conjunto de datos.

### Ampliación de las iteraciones existentes

**Decisión:** ampliar las interfaces y operaciones HTTP necesarias para permitir la consulta de información global por parte del administrador.

Las modificaciones realizadas son:

- **IT2:** incorporación del método `listarTodas()` y de la ruta `GET /solicitudes/globales`.
- **IT7:** incorporación de la ruta `GET /realizaciones/globales`.
- **IT15:** habilitación de la consulta de lectura de la lista de espera para el administrador.
- **IT19:** incorporación de consultas y cálculos de estadísticas médicas globales mediante `GET /estadisticas/globales`.
- **IT20:** incorporación de las rutas `/globales/ocupacion`, `/globales/cancelaciones` y `/globales/esperas`.

Se mantienen las operaciones originales y se adaptan las pruebas afectadas por las ampliaciones de las interfaces y los permisos.

**Justificación:** las operaciones disponibles inicialmente estaban orientadas a las consultas individuales de los médicos o a las funciones de otros roles. El CDU21 requiere reunir información global del sistema.

Las ampliaciones deberán revisarse con los responsables de las iteraciones afectadas antes de su integración en `develop`.

### Comunicación entre cliente y servidor

**Decisión:** comunicar `EstadisticasGlobalesHttpClient` con `EstadisticasGlobalesHttpServer` mediante HTTP, en `127.0.0.1`, utilizando el puerto predeterminado 8099, configurable mediante la propiedad `estadisticasglobales.puerto`.

Las operaciones disponibles son:

| Operación | Método y ruta |
|---|---|
| Comprobar disponibilidad | GET `/estadisticas-globales` |
| Generar informe | GET `/estadisticas-globales/reporte?desde=&hasta=` |

El servidor devuelve el informe en texto codificado en UTF-8 y utiliza los siguientes códigos HTTP:

- 200: consulta realizada correctamente.
- 400: fechas o parámetros incorrectos.
- 401: ausencia de credenciales.
- 403: acceso no autorizado.
- 404: ruta no encontrada.
- 405: método no permitido.
- 503: servicio dependiente no disponible.
- 500: error interno del servidor.

**Justificación:** mantener la misma estructura de comunicación que el resto de iteraciones y proporcionar respuestas controladas ante errores.

### Control de acceso y seguridad

**Decisión:** utilizar HTTP Basic y consultar el servicio de roles del CDU10 para comprobar que el usuario tiene el rol `ADMINISTRADOR`.

La generación de informes constituye una operación de lectura. Las nuevas consultas globales no permiten modificar solicitudes ni realizaciones.

El informe no incluye indicaciones clínicas, justificaciones, observaciones médicas ni descripciones de incidencias.

**Justificación:** restringir el acceso a la información global del sistema y evitar la exposición de información clínica innecesaria.

### Generación del informe global

**Decisión:** organizar el informe en cinco apartados:

- Estadísticas de pruebas.
- Estadísticas de citas.
- Ocupación de agendas.
- Tiempos de espera actuales.
- Auditoría y seguridad.

El administrador selecciona una fecha inicial y una fecha final. Ambas son obligatorias y la fecha inicial no puede ser posterior a la final.

El porcentaje de cancelaciones se calcula dividiendo el número de citas canceladas entre el total de citas y multiplicando el resultado por 100. Si no existen citas, se devuelve 0.

**Justificación:** presentar la información de forma organizada y facilitar la interpretación de los indicadores del sistema.

### Interfaz del cliente

**Decisión:** construir `EstadisticasGlobalesGUI` mediante Swing, con los campos `Usuario`, `Contraseña`, `Fecha desde` y `Fecha hasta`, y los botones `Generar informe` y `Limpiar`.

La clase `ValidacionesEstadisticasGlobales` comprueba las entradas antes de enviar la petición al servidor.

El informe se presenta en un `JTextArea` no editable. Las peticiones se realizan mediante `SwingWorker`, evitando bloquear la interfaz gráfica durante la consulta.

**Justificación:** mantener la coherencia con las interfaces de las demás iteraciones y facilitar el uso de la aplicación.

### Almacenamiento y limitaciones conocidas

**Decisión:** no incorporar un almacenamiento propio para las estadísticas. Los informes se generan consultando los servicios correspondientes en cada petición.

Se identifican las siguientes limitaciones:

- Los datos de los servicios dependientes se mantienen en memoria y se pierden al reiniciar sus procesos.
- La ocupación se calcula mediante coincidencia horaria para los médicos configurados mediante la propiedad `estadisticasglobales.medicos`. Por tanto, constituye una estimación y no garantiza la representación de todos los médicos del sistema.
- Los tiempos de espera corresponden a las solicitudes pendientes en la fecha de consulta, no a un histórico del periodo seleccionado.
- La auditoría refleja los registros disponibles en el CDU11 y no garantiza la contabilización de todas las actividades de los demás servidores.
- Las estadísticas médicas seleccionan las solicitudes según su fecha de creación.

**Justificación:** reutilizar la información disponible sin introducir datos ficticios ni presentar estimaciones como resultados exactos.

### Organización de las pruebas

**Decisión:** mantener las pruebas en `src/test/java` de cada módulo, dentro del mismo paquete que las clases probadas.

Se utilizan JUnit Jupiter, clases de equivalencia, valores límite y conjetura de errores para comprobar las validaciones, los cálculos, las comunicaciones HTTP y los permisos.

Las pruebas del servidor se organizan en:

- `ReporteGlobalTest`.
- `EstadisticasGlobalesServiceImplTest`.
- `FuentesEstadisticasGlobalesHttpTest`.
- `EstadisticasGlobalesHttpServerTest`.

Las pruebas del cliente se organizan en:

- `ValidacionesEstadisticasGlobalesTest`.
- `EstadisticasGlobalesHttpClientTest`.
- `EstadisticasGlobalesGUITest`.

Se utilizan proveedores y servidores HTTP simulados exclusivamente durante las pruebas, sin necesidad de arrancar manualmente los servicios dependientes.

### Resultados y verificación

**Resultado:** la ejecución de `mvn clean verify` finaliza correctamente con `BUILD SUCCESS`.

Se ha alcanzado el 100 % de cobertura en `EstadisticasGlobalesHttpServer`, incluyendo el método `main()` y la parada controlada del servidor.

También se ha comprobado manualmente:

- La generación del informe mediante peticiones HTTP.
- La recuperación de solicitudes registradas.
- La recuperación de actividades de auditoría.
- El rechazo del acceso de un médico mediante el código 403.
- El funcionamiento de la interfaz gráfica y su comunicación con el servidor.

Los porcentajes definitivos de cobertura de los paquetes del cliente y del servidor se documentarán en la wiki a partir de los informes de JaCoCo.

### Uso de la inteligencia artificial

**Decisión:** utilizar ChatGPT como herramienta de apoyo para la implementación de las clases del cliente y del servidor, la integración con las demás iteraciones, la preparación de las pruebas unitarias y la resolución de errores.

Celia ha incorporado el código al proyecto, ejecutado las pruebas, comprobado las peticiones HTTP, verificado el funcionamiento de la interfaz gráfica y revisado los informes de cobertura.

**Justificación:** dejar constancia del uso de herramientas de inteligencia artificial y de las comprobaciones realizadas durante el desarrollo, siguiendo las indicaciones del profesorado.

### Uso de la inteligencia artificial

**Decisión:** mediante el uso de Claude y ChatGPT, se ha generado el código relativo a la iteración 21 basándonos en los diagramas propuestos en la wiki así como el código de las pruebas, siguiendo los casos de uso obtenidos. 

### Trazabilidad

- Rama: `feature/cdu21-estadisticas-globales`.
- Caso de uso: CDU21.
- Requisito funcional: RF21.
- Documentación: https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteraci%C3%B3n-21

La aprobación y la integración de los cambios se acreditarán mediante el historial de la correspondiente pull request hacia `develop`.


## Iteración 22 — CDU22: Configurar integraciones (RF20)

### Alcance de la implementación

**Decisión:** desarrollar la gestión de la configuración de los cuatro sistemas externos previstos en RF20: `SSO`, `HCE`, `ADMISION` y `RIS_PACS`.

Permitimos guardar, consultar, listar y activar o desactivar configuraciones, comprobar su disponibilidad HTTP y consultar la auditoría de las operaciones.

**Justificación:** consideramos que estas operaciones cubren las necesidades del caso de uso de configuración dentro del alcance seleccionado para este proyecto académico.

La conexión con proveedores corporativos reales y la centralización de servicios entre procesos quedan fuera de ese alcance. Mantenemos la autenticación de demostración del CDU1 y las instancias locales de roles y auditoría.

Esta decisión ajusta la previsión inicial de sustituir la autenticación local por SSO en CDU22. La funcionalidad entregada comprende la configuración y su comprobación HTTP; no implementa autenticación corporativa ni intercambios funcionales HCE, admisión, DICOM, HL7 o FHIR.

Activar una configuración permite comprobarla, pero no inicia automáticamente una integración externa.

### Separación del contrato y la implementación

**Decisión:** organizar el módulo mediante las siguientes clases:

| Clase | Responsabilidad |
|---|---|
| `IIntegracionesService` | Contrato de las operaciones de configuración |
| `IntegracionesServiceImpl` | Gestión de las configuraciones en memoria |
| `ConfiguracionIntegracion` | Datos inmutables y validación de una configuración |
| `SistemaExterno` | Identificación de los cuatro sistemas admitidos |
| `ComprobadorConexionHttp` | Comprobación de disponibilidad HTTP |
| `IntegracionesHttpServer` | Atención de peticiones, acceso y auditoría |
| `IntegracionesHttpClient` | Comunicación HTTP del cliente |
| `IntegracionesGUI` | Presentación y operaciones de la pantalla |

Tras la revisión de la implementación inicial, añadimos `IIntegracionesService` y renombramos `IntegracionesService` a `IntegracionesServiceImpl`. Adaptamos el servidor y los tests sin cambiar las reglas de negocio.

**Justificación:** mantener la estructura utilizada en los demás módulos y hacer que el servidor dependa del contrato del servicio.

### Almacenamiento y validación

**Decisión:** guardar una configuración por sistema en un `EnumMap` en memoria.

Una configuración válida sustituye la anterior. La validación se realiza antes de modificar el mapa, por lo que un intento incorrecto conserva los datos existentes. Los métodos están sincronizados y el listado devuelve una copia inmutable.

Admitimos direcciones absolutas HTTP y HTTPS con un servidor válido. El puerto explícito debe estar entre 1 y 65535; también se permite omitirlo.

Rechazamos sistemas nulos, direcciones ausentes o incorrectas, credenciales en la URL, parámetros de consulta y fragmentos. Eliminamos los espacios exteriores.

**Justificación:** mantener configuraciones coherentes, evitar modificaciones indirectas y no almacenar credenciales en las direcciones.

**Consecuencias:** los datos se pierden al reiniciar el proceso y no se aplican automáticamente a otros módulos.

### Autenticación y autorización

**Decisión:** reutilizar `IAutenticacionService` y `AutenticacionServiceImpl` del CDU1 mediante HTTP Basic, junto con `IRolesService` del CDU10.

Las operaciones exigen el rol `ADMINISTRADOR` y el permiso `CONFIGURAR_PARAMETROS`. La consulta de auditoría exige además `CONSULTAR_AUDITORIA`.

- Credenciales ausentes o incorrectas: 401.
- Rol o permisos insuficientes: 403.

**Justificación:** reutilizar los servicios existentes y reservar la configuración de integraciones al administrador.

Conceder el permiso a otro rol no le permite acceder, porque también comprobamos el rol. Las instancias locales no reciben automáticamente los cambios realizados en otros procesos de roles.

El servidor escucha en `127.0.0.1`. Un despliegue remoto requeriría proteger el transporte mediante HTTPS.

### Auditoría

**Decisión:** reutilizar `ISeguridadService` y `SeguridadServiceImpl` del CDU11 para registrar el guardado, los cambios de estado y las comprobaciones de disponibilidad.

Los registros incluyen usuario, acción, sistema y estado o resultado de la comprobación. No incluyen contraseñas, cabeceras de autorización ni direcciones.

**Justificación:** conservar la trazabilidad de las operaciones sin registrar información sensible innecesaria.

La consulta se realiza mediante `GET /integraciones/auditoria`. Los registros pertenecen a la instancia del servidor de integraciones, se pierden al reiniciar y no se comparten automáticamente con el servidor independiente del CDU11.

### Comunicación HTTP

**Decisión:** utilizar formularios codificados en UTF-8 y el puerto predeterminado `8100`, configurable mediante `integraciones.puerto`.

| Operación | Método y ruta |
|---|---|
| Listar configuraciones | GET `/integraciones` |
| Consultar un sistema | GET `/integraciones?sistema=...` |
| Guardar configuración | POST `/integraciones` |
| Cambiar estado | POST `/integraciones/estado` |
| Comprobar disponibilidad | POST `/integraciones/comprobar` |
| Consultar auditoría | GET `/integraciones/auditoria` |

**Justificación:** seguir el estilo de comunicación del proyecto y permitir pruebas con servidores locales y puertos automáticos.

Además de los errores de acceso, devolvemos 400 ante datos incorrectos, 404 si no existe la ruta o configuración, 405 ante métodos no permitidos, 409 ante estados incompatibles, 413 ante cuerpos superiores a 16 384 bytes, 415 ante formatos incorrectos y 500 ante errores internos no previstos.

Rechazamos parámetros repetidos y añadimos `Cache-Control: no-store` a las respuestas.

### Comprobación de disponibilidad

**Decisión:** enviar una petición HEAD al endpoint de una configuración activa, sin seguir redirecciones ni reenviar las credenciales del administrador.

El tiempo máximo de conexión y petición es de cinco segundos.

| Resultado externo | Interpretación |
|---|---|
| 200–299 | Respuesta satisfactoria a HEAD |
| 401 o 403 | El endpoint responde, pero exige autorización |
| 405 | El endpoint no admite HEAD; no se confirma su disponibilidad mediante esta operación |
| Otros códigos | Comprobación no satisfactoria |
| Fallo de comunicación | Resultado controlado con código 0 |

Una configuración desactivada se rechaza antes de realizar la petición.

**Justificación:** comprobar la respuesta HTTP sin descargar información del sistema externo.

El código 200 de nuestra operación indica que se ha obtenido un resultado. La disponibilidad externa se comunica mediante `disponible`, `codigoHttp` y `mensaje`.

Esta comprobación no certifica compatibilidad de protocolos ni integración funcional con el proveedor.

### Pantalla y tratamiento de credenciales

**Decisión:** ejecutar las operaciones mediante `SwingWorker`, desactivando los controles durante la petición y recuperándolos al finalizar.

La pantalla comprueba los campos obligatorios y muestra las configuraciones en una tabla no editable. Seleccionar una fila rellena el formulario y Limpiar reinicia los campos y la tabla.

Limpiamos el array utilizado y el campo de contraseña. Al finalizar la operación, el cliente elimina la referencia a la autorización HTTP Basic.

El cliente espera cinco segundos en las operaciones normales y diez en la comprobación externa, dejando margen para recibir la respuesta del servidor.

**Justificación:** evitar bloqueos de la ventana, impedir operaciones simultáneas desde la pantalla y limitar la conservación de credenciales.

### Diseño de pruebas

**Decisión:** seleccionar los casos mediante clases de equivalencia, valores límite y conjetura de errores.

Comprobamos los cuatro sistemas, HTTP y HTTPS, ambos estados, datos ausentes, direcciones incorrectas, permisos, formularios, respuestas externas y fallos de comunicación.

Los puertos 1 y 65535 representan los límites válidos; 0 y 65536, los valores adyacentes no válidos. Cada dato incorrecto se prueba manteniendo válidos los demás.

La prueba `guardaCombinacionesPairwise`, de `IntegracionesServiceTest`, combina sistema, esquema y estado:

| Sistema | Esquema | Activa |
|---|---|---|
| SSO | HTTP | Sí |
| SSO | HTTPS | No |
| HCE | HTTP | No |
| HCE | HTTPS | Sí |
| ADMISION | HTTP | Sí |
| ADMISION | HTTPS | No |
| RIS_PACS | HTTP | No |
| RIS_PACS | HTTPS | Sí |

Las ocho ejecuciones cubren todos los pares entre los factores seleccionados, frente a las dieciséis combinaciones del producto completo.

**Justificación:** relacionar directamente las reglas, los datos seleccionados y los resultados esperados con sus pruebas.

Los tests HTTP utilizan servidores locales con puertos automáticos. La pantalla se prueba con un cliente falso. Las combinaciones pairwise verifican el almacenamiento de configuraciones; las conexiones se comprueban por separado.

### Resultados y cobertura

| Clase de pruebas | Ejecuciones |
|---|---:|
| `IntegracionesServiceTest` | 32 |
| `IntegracionesHttpServerTest` | 34 |
| `ComprobadorConexionHttpTest` | 14 |
| `IntegracionesHttpClientTest` | 42 |
| `IntegracionesGUITest` | 12 |
| **Total** | **134** |

Las pruebas realizadas terminan sin fallos, errores ni omisiones. Tras introducir la interfaz y renombrar la implementación, `mvn clean verify` vuelve a finalizar con `BUILD SUCCESS`.

| Paquete | Líneas cubiertas | Cobertura de líneas | Ramas cubiertas |
|---|---:|---:|---:|
| Servidor: `integraciones` | 234/260 | 90 % | 100/111 — 90,1 % |
| Cliente: `integraciones` | 329/373 | 88,2 % | 136/174 — 78,2 % |

Utilizamos la cobertura como comprobación complementaria del diseño de pruebas. Los resultados y las capturas se recogen en la wiki de la iteración 22.

### Trazabilidad

- **Rama de desarrollo:** `feature/cdu22-integraciones`.
- [PR #109 — Implementación inicial de configuración y pruebas](https://github.com/SheilaCS/ISO2-2026-C201/pull/109).
- [PR #111 — Separación de la interfaz y la implementación](https://github.com/SheilaCS/ISO2-2026-C201/pull/111).
- [Wiki de la iteración 22](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteraci%C3%B3n-22).

Ambas PR están integradas en `develop`. La corrección del servicio se incorporó mediante el commit `199b768`.

Las versiones de los módulos y la release de destino se mantienen en el seguimiento de la planificación y de la wiki.

### Uso de IA y comprobación realizada

Hemos utilizado IA para generar propuestas de las clases, los tests y la documentación, y como apoyo en la preparación de los diagramas.

Mateo ha incorporado el código y las correcciones, elaborado los diagramas, ejecutado las pruebas de servidor y cliente y comprobado la construcción completa y los informes JaCoCo.

La revisión y la integración del código quedan acreditadas mediante el historial de las PR.

## Revisión de la profesora: módulo común y separación cliente-servidor

**Fecha:** 09/12/2026 · **Versión:** v1.1.0

**Contexto:** en la revisión del proyecto, la profesora señaló que el cliente solo debe comunicarse con el servidor mediante HTTP y que hacía falta un módulo común con lo que comparten ambos. Hasta entonces el módulo `cliente` dependía del módulo `servidor` y `LoginGUI` llamaba al servicio de autenticación dentro del mismo proceso.

**Decisión:** crear el módulo Maven `comun` con las clases que comparten cliente y servidor (`Rol`, `Sesion`, `IAutenticacionService`, `Permiso` y `Prioridad`), moviéndolas con `git mv` y sin cambiar sus paquetes, de modo que no cambió ningún `import` de los casos de uso. El módulo `cliente` deja de depender de `servidor`, salvo en el ámbito de pruebas (`test`). Además, el inicio de sesión (CDU1) pasa a funcionar por HTTP: `AutenticacionHttpHandler` en el servidor (`POST /autenticacion/login`, HTTP Basic, puerto 8101) y `ServicioAutenticacionHttp` en el cliente, que usa `LoginGUI`.

**Alternativas descartadas:** mover todas las clases comunes de los 22 casos de uso al módulo `comun` (cambio demasiado grande para el tiempo disponible antes de la entrega) y dejar solo el diagrama de componentes sin tocar el código (no cumplía la separación pedida).

**Justificación:** cumplir la separación cliente-servidor con el cambio mínimo que la hace real y comprobable, sin reescribir los casos de uso ya entregados.

**Consecuencias:** al arrancar, el servidor necesita `servidor/target/classes` y `comun/target/classes`, y las pantallas necesitan `cliente/target/classes` y `comun/target/classes`. El puerto 8101 queda reservado para la autenticación (el siguiente libre es el 8102). La estructura del proyecto pasa a tener tres módulos y los jar de la v1.1.0 serán `comun`, `servidor` y `cliente`.

### Pruebas

Se añadieron 7 pruebas para `AutenticacionHttpHandler` y 5 para `ServicioAutenticacionHttp`. `mvn clean verify` termina con `BUILD SUCCESS`: 1489 pruebas en el servidor y 958 en el cliente, sin fallos.

### Uso de IA y comprobación realizada

Hemos utilizado IA para proponer la estructura del módulo, el código del endpoint y del cliente HTTP, y sus pruebas. Sheila ha aplicado los cambios, ejecutado la construcción y comprobado manualmente el inicio de sesión. La revisión y la integración quedan acreditadas mediante el historial de la PR.

### Trazabilidad

- **Rama:** `bugfix/modulo-comun`.
- [PR #128 — Crear módulo comun y login por HTTP](https://github.com/SheilaCS/ISO2-2026-C201/pull/128).
- [Wiki de la iteración 1](https://github.com/SheilaCS/ISO2-2026-C201/wiki/Iteraci%C3%B3n-01).


## Liberación v1.1.0

### Cierre del sistema en una sola versión

**Fecha:** 11/12/2026

**Contexto:** el plan inicial preveía tres versiones (1.0.0, 1.1.0 y 1.2.0), pero el proyecto se entrega el 15/12/2026 y no había margen para una tercera liberación.

**Decisión:** agrupar en la v1.1.0 todos los casos de uso que no estaban en la v1.0.0 (CDU16, CDU17 y CDU19 a CDU22), el módulo `comun` y las correcciones posteriores a la v1.0.0. La v1.2.0, prevista para el 24/12/2026, no se libera.

**Resultado:** el POM padre se libera como 1.1.0 y los módulos `comun`, `servidor` y `cliente` como 1.21.0. La etiqueta `v1.1.0` se crea sobre el commit de fusión de la PR #141, y la GitHub Release incluye `comun-1.21.0.jar`, `servidor-1.21.0.jar` y `cliente-1.21.0.jar`. Después de liberar, `main` se fusionó en `develop` (PR #142) y `develop` pasó a 1.1.1-SNAPSHOT (módulos 1.21.1-SNAPSHOT). `mvn clean verify` termina con `BUILD SUCCESS`: 1438 pruebas en el servidor y 958 en el cliente, sin fallos.

**Justificación:** cumplir el plazo de entrega con el sistema completo, siguiendo el mismo proceso que la v1.0.0.

### Trazabilidad

- [Release v1.1.0](https://github.com/SheilaCS/ISO2-2026-C201/releases/tag/v1.1.0).
- [PR #141 — Liberación de la v1.1.0](https://github.com/SheilaCS/ISO2-2026-C201/pull/141) y [PR #142 — `main` en `develop`](https://github.com/SheilaCS/ISO2-2026-C201/pull/142).
