# Plan.md — Guía común de trabajo

> Guía para escribir el código, las pruebas y la documentación del proyecto de la misma manera, y para
> pedir ayuda a una herramienta de IA con un método común. Recoge las convenciones que ya seguimos en las
> iteraciones 1 a 22 y las normas que aplicamos a partir de ahora.
>
> **Versión:** 1.1 · **Fecha:** 09/12/2026 · **Equipo:** C201 · **Proyecto:** Sistema Integral de Gestión de
> Radiodiagnóstico e Imagen Médica (SESCAM).

## 1. Objetivo y alcance

Hasta ahora cada pareja ha seguido las convenciones de las iteraciones anteriores, pero no las teníamos
escritas en un único sitio. Este documento deja constancia de cómo trabajamos para que:

- el código de todas las iteraciones tenga la misma estructura y los mismos nombres;
- las pruebas se diseñen siempre con la misma técnica;
- cualquier persona del equipo, o una herramienta de IA, pueda continuar el trabajo de otra sin adivinar;
- el uso de la IA quede controlado, revisado y documentado.

Se aplica a todo el repositorio `ISO2-2026-C201`. Los repositorios de los trabajos teóricos siguen la misma
estrategia de ramas (apartado 6).

## 2. Estructura del proyecto

Maven multimódulo con Java 17.

```text
radiodiagnostico/            POM padre
├── comun/                   tipos compartidos entre cliente y servidor
├── servidor/                lógica, servidores HTTP y acceso a los datos de otros casos de uso
└── cliente/                 pantallas Swing, clientes HTTP y validaciones
```
El módulo `comun` contiene solo lo que comparten cliente y servidor (`Rol`, `Sesion`, `Permiso`, `Prioridad` e `IAutenticacionService`), en el mismo paquete que tenían. **El cliente no importa clases del servidor**: usa `comun` y habla con el servidor solo por HTTP. Si algo nuevo lo necesitan los dos, va en `comun`.

Cada caso de uso (CDU) tiene **un paquete propio** en cada módulo:

| Módulo | Paquete | Ejemplo (CDU21) |
|---|---|---|
| Servidor | `com.sescam.radiodiagnostico.<cdu>` | `...estadisticasglobales` |
| Cliente | `com.sescam.radiodiagnostico.cliente.<cdu>` | `...cliente.estadisticasglobales` |

El nombre del paquete es el nombre del caso de uso en minúsculas y sin guiones.

## 3. Convenciones de código

### 3.1 Clases de cada caso de uso

| Capa | Clase | Función |
|---|---|---|
| Servidor | `I<Nombre>Service` | Contrato del servicio. |
| Servidor | `<Nombre>ServiceImpl` | Lógica de negocio. Recibe sus dependencias por el constructor. |
| Servidor | `IFuentes<Nombre>` y `Fuentes<Nombre>Http` | Contrato y acceso por HTTP a los datos de otros casos de uso, sin duplicar su almacenamiento. |
| Servidor | `<Nombre>HttpServer` | Servidor HTTP: rutas, autenticación, códigos de respuesta y método `main`. |
| Servidor | Registros (`record`) o clases de datos | Resultados que intercambian las capas. |
| Cliente | `<Nombre>HttpClient` | Envía las peticiones y devuelve código y texto. |
| Cliente | `Validaciones<Nombre>` | Comprueba las entradas **antes** de llamar al servidor. |
| Cliente | `<Nombre>GUI` | Pantalla Swing. |

Reglas:

1. **Interfaz e implementación van siempre separadas** (`IXxxService` y `XxxServiceImpl`). En el CDU13 y en el
   CDU22 hubo que refactorizarlo después, y no hay que repetirlo.
2. Los nombres de clases, métodos y variables van en **español**, en `PascalCase` y `camelCase`.
3. Los comentarios van en español y explican el paso, no la sintaxis. Los pasos del servicio se numeran:
   `// 1. Validar el usuario.`, `// 2. Validar las fechas.`
4. Las modificaciones a iteraciones anteriores (por ejemplo, rutas `/globales/...`) **mantienen las
   operaciones originales** y se registran en `DECISIONS.md` y en la wiki, en la sección «Ampliación de
   iteraciones anteriores».
5. No se suben credenciales, datos clínicos reales ni archivos temporales. Los datos de demostración son
   ficticios y opcionales.

### 3.2 Servidor HTTP

- Escucha en `127.0.0.1` y el puerto se lee de una propiedad con el patrón `<modulo>.puerto`:
  `Integer.getInteger("estadisticasglobales.puerto", 8099)`.
- Respuestas en texto UTF-8.
- Cada servidor tiene una ruta base que responde `GET` con «… funcionando».
- **Códigos de respuesta** (siempre los mismos):

| Código | Cuándo | Excepción que lo origina |
|---|---|---|
| 200 | Consulta o acción correcta. | — |
| 400 | Parámetros o fechas incorrectos. | `IllegalArgumentException` |
| 401 | Faltan credenciales (con cabecera `WWW-Authenticate`). | — |
| 403 | El usuario no tiene el rol necesario. | `SecurityException` |
| 404 | Ruta inexistente. | — |
| 405 | Método no permitido (con cabecera `Allow`). | — |
| 503 | Un servidor del que depende no está disponible. | `IllegalStateException` u otra de dependencia |
| 500 | Error interno inesperado. | `RuntimeException` |

- Los servidores del personal usan **HTTP Basic**. La utilidad común es `AutenticacionBasic`, y el rol se
  consulta en el servicio de roles del CDU10.
- **Todo servidor nuevo comprueba sesión y rol desde el principio.** Los hallazgos H-01 y H-02 de la
  evaluación de calidad se debieron a que citas, agendas y Mis citas no lo hacían.
- Los servidores no devuelven datos clínicos que el caso de uso no necesite.

### 3.3 Puertos asignados

Antes de crear un servidor se mira esta tabla y se **reserva el siguiente puerto libre**. En el CDU19 y el
CDU17 coincidió el 8096 y hubo que cambiar uno.

| Puerto | Módulo | Puerto | Módulo |
|---|---|---|---|
| 8080 | `citas` | 8091 | `roles` |
| 8081 | `agendas` | 8092 | `pacientes` |
| 8082 | `miscitas` | 8093 | `estadosolicitudes` |
| 8083 | `solicitudes` | 8094 | `notificaciones` |
| 8084 | `parametros` | 8095 | `seguimientos` |
| 8085 | `informes` | 8096 | `seguimientopaciente` |
| 8086 | `realizacion` | 8097 | `informesoperativos` |
| 8087 | `seguridad` | 8098 | `estadisticas` |
| 8088 | `historial` | 8099 | `estadisticasglobales` |
| 8089 | `listaespera` | 8100 | `integraciones` |
| 8090 | `encuestas` | 8101 | `autenticacion` |
| 8102 | **siguiente libre** | | |

### 3.4 Cliente

- Las peticiones se hacen en segundo plano con `SwingWorker`, sin bloquear la ventana.
- La pantalla valida con `Validaciones<Nombre>` y no llama al servidor si los datos son incorrectos.
- Los errores se muestran en un diálogo con el mensaje del servidor.
- La contraseña se borra del campo tras cada consulta.
- Las fechas se escriben `AAAA-MM-DD`.
- No se importan clases del servidor (por ejemplo, `...autenticacion.AutenticacionServiceImpl`): el cliente se comunica por HTTP y solo comparte tipos mediante el módulo `comun`.

## 4. Pruebas

### 4.1 Herramientas y organización

- JUnit 5 (Jupiter). Las pruebas están en `src/test/java` de cada módulo, **en el mismo paquete** que la
  clase probada.
- Una clase de pruebas por clase de producción: `XxxServiceImplTest`, `XxxHttpServerTest`,
  `FuentesXxxHttpTest`, `XxxHttpClientTest`, `ValidacionesXxxTest`, `XxxGUITest`.
- Cada clase lleva `@DisplayName("CDUnn · Servidor · Descripción")` o `"CDUnn · Cliente · Descripción"`.
- Las dependencias se sustituyen por **fuentes simuladas** (`FuentesFalsas`) y servidores HTTP de prueba. Una
  prueba no necesita tener arrancado ningún otro servidor.
- Las pruebas de la GUI **no usan puertos fijos**: arrancan su servidor simulado en el puerto `0`. Con un
  puerto fijo da `BindException` cuando dos ejecuciones coinciden.
- Los diálogos de Swing no pueden bloquear la integración continua.

### 4.2 Diseño de los casos

Los casos de prueba se diseñan **antes de escribir el código de pruebas** y se documentan en la wiki de la
iteración. Siempre con esta técnica:

1. **Clases de equivalencia** de cada parámetro, y del estado del sistema (`this`) cuando influye.
2. **Valores límite** (variante ligera): el valor del extremo y el adyacente de la clase vecina.
3. **Conjetura de errores**: nulos, vacíos, espacios, formatos incorrectos, fechas inexistentes, caracteres
   especiales, servidor caído.
4. **Pairwise** para combinar los valores **válidos**. Cada valor **no válido** se prueba por separado, con
   el resto de valores válidos, para que un error no tape a otro.

El pairwise va en una clase propia (`XxxServiceImplPairwiseTest`). Se marca *(v. límite)* y *(conjetura)* en
las tablas de la wiki.

Sirve de referencia la Iteración 21, que lo tiene completo. En las iteraciones 3, 6, 9, 10, 15, 16 y 18 se
añadió después de la v1.0.0; **desde ahora se hace en la misma iteración**.

### 4.3 Qué debe cubrir cada caso de uso

- Servicio: caso correcto, cada error de entrada, cada rol sin permiso, fallo de una fuente.
- Servidor HTTP: los códigos 200, 400, 401, 403, 404, 405, 503 y 500, el formato y el arranque.
- Fuentes HTTP: respuesta correcta, código de error, cuerpo incorrecto, servidor caído, cabecera
  `Authorization` reenviada.
- Cliente: validaciones, petición bien formada, errores del servidor, servidor caído.
- GUI: datos incorrectos, informe correcto, errores del servidor, estado de los botones, limpiar y contraseña.
- Acceso no autorizado por rol (RNF-SEG-02 y RNF-SEG-04), con tabla y prueba manual.

### 4.4 Ejecución y criterios

```bash
mvn clean verify
```

- Debe terminar con `BUILD SUCCESS`, sin fallos, errores ni pruebas omitidas.
- JaCoCo comprueba un mínimo del 75 % de líneas cubiertas, pero no detiene la construcción (`haltOnFailure=false`): hay que mirar el informe `*/target/site/jacoco/` y corregirlo.
- La integración continua (`.github/workflows/maven.yml`) ejecuta `xvfb-run -a mvn -B verify` en cada push y
  en cada pull request a `main` y `develop`.
- Si una prueba falla, se corrige el código o la prueba. **No se desactiva ni se borra para que pase.**

## 5. Documentación

| Dónde | Qué | Quién |
|---|---|---|
| Issue (plantilla `caso-de-uso`) | Caso de uso, RF, fase, disciplinas, contratos y criterios de aceptación. | Pareja responsable |
| Wiki `Iteración-NN` | Requisitos, Análisis, Diseño, Implementación, Pruebas y Resumen. | Pareja responsable |
| `DECISIONS.md` | Decisiones, justificación, limitaciones, uso de IA y trazabilidad. | Pareja responsable |
| Wiki de gestión | Planificación, Inventario, Liberaciones, Decisiones, Actas, Evaluación de calidad. | Coordinación |

Cada iteración en `DECISIONS.md` sigue este orden:

1. Servicio y organización del código.
2. Integración con otras iteraciones y ampliaciones de las existentes.
3. Comunicación cliente-servidor (puerto, operaciones y códigos).
4. Control de acceso y seguridad.
5. Interfaz del cliente.
6. Almacenamiento y limitaciones conocidas.
7. Organización de las pruebas y resultados (con la fecha de `mvn clean verify` y el recuento real).
8. Uso de la inteligencia artificial.
9. Trazabilidad (rama, caso de uso, RF, wiki y PR).

Cada decisión lleva **Decisión** y **Justificación**. Los números (pruebas, cobertura, fechas, PR) se copian
de la salida real de Maven y de GitHub, no se estiman.

## 6. Control de versiones

### 6.1 Ramas (Git Flow)

`main` y `develop` están protegidas: no se hace push directo.

| Rama | Sale de | Se integra en | Uso |
|---|---|---|---|
| `feature/cduNN-nombre` | `develop` | `develop` | Un caso de uso. |
| `bugfix/nombre` | `develop` | `develop` | Corregir o ampliar pruebas sobre código ya integrado. |
| `docs/nombre` | `develop` | `develop` | Solo documentación. |
| `release/X.Y.Z` | `develop` | `main` | Preparar una entrega. |
| `hotfix/nombre` | `main` (desde la etiqueta) | `main` y después `develop` | Corrección urgente de una versión publicada. |

**No se editan ficheros desde la web de GitHub.** Las ramas `*-patch-N` que crea el editor de la web no siguen Git Flow. Los cambios se hacen en una rama con el nombre del tipo que corresponda, desde `develop`, y con una pull request. Las ramas de este tipo que ya existen se crearon para editar o subir documentos desde la web, antes de fijar esta norma.

**Lección aprendida:** creamos nueve ramas con el prefijo `hotfix/` que salían de `develop`. Eran `bugfix/` y
se renombraron el 07/12/2026 (ver `DECISIONS.md`). Se decide por el origen y el destino de la rama, no por su
urgencia.

### 6.2 Pull requests

1. **Se mira la rama base antes de crearla.** GitHub propone `develop` por defecto, y una PR de un hotfix a
   `develop` o una release a `develop` es un error ya cometido.
2. Se actualiza la rama con `develop` y se resuelven los conflictos antes de abrirla.
3. La PR la revisa y aprueba **otra persona**, nunca quien la ha escrito.
4. No se integra si `mvn clean verify` o la integración continua fallan.
5. Se integra con **«Create a merge commit»**, nunca con squash ni rebase, para conservar la autoría.
6. La descripción enlaza con la issue y con la sección de `DECISIONS.md`.

### 6.3 Commits

Formato: `tipo(cduNN): descripción en español, en minúsculas y sin punto final`.

| Tipo | Uso |
|---|---|
| `feat` | Funcionalidad nueva. |
| `fix` | Corrección de un defecto. |
| `test` | Pruebas. |
| `refactor` | Cambio interno sin cambiar el comportamiento. |
| `docs` | Documentación. |

Ejemplos: `feat(cdu21): implementar estadísticas globales`, `test(cdu21): añadir pruebas pairwise`.
Un commit hace una cosa. No se mezcla código de producción con documentación.

### 6.4 Versiones y entregas

- Semantic Versioning (`MAJOR.MINOR.PATCH`). En desarrollo se usa `-SNAPSHOT`.
- **En este repositorio la release lleva el código y sus pruebas.** En los repositorios de los trabajos teóricos la release lleva solo el código, y las pruebas y la documentación llegan a `main` después, mediante un `hotfix` desde `main`.
- Cada versión publicada tiene una etiqueta (`v1.0.0`). Se crea sobre el commit de la release, no antes.
- No se sube a `main` nada que no haya pasado por `develop` y por una PR revisada.

## 7. Uso de herramientas de IA

Hemos usado Claude, ChatGPT y Copilot. La IA es una ayuda y **la responsabilidad del resultado es de la
persona del equipo que lo incorpora**.

### 7.1 Principios

1. **Una tarea acotada cada vez:** un caso de uso, una clase o un conjunto de pruebas. No se pide «haz el
   proyecto».
2. **Contexto completo.** Se le da el enunciado, la página «Requisitos y casos de uso», las interfaces de los
   casos de uso de los que depende y este `Plan.md`. Sin eso inventa nombres, puertos y rutas.
3. **Las convenciones mandan.** Si lo que propone choca con este documento, se corrige lo propuesto.
4. **No modifica nada fuera de lo pedido.** Si necesita ampliar otra iteración, lo dice y se decide antes.
5. **Los commits, las ramas y las PR los hace una persona** del equipo. Las herramientas de IA no se añaden
   como coautoras.
6. **Todo se ejecuta.** Ningún código ni prueba se da por bueno hasta pasar `mvn clean verify`.
7. **Los datos son reales o no son.** Los números (pruebas, cobertura, fechas) salen de la ejecución. La IA
   no los inventa.
8. **No se comparten** credenciales, datos clínicos reales ni información personal del equipo.
9. **El uso se declara** en el apartado «Uso de la inteligencia artificial» de `DECISIONS.md` (qué generó la
   IA y qué revisó, ejecutó e integró el equipo), como pidió el profesorado.

### 7.2 Plantilla de petición

```text
Contexto: proyecto Maven multimódulo (Java 17, JUnit 5) del SESCAM. Sigue estrictamente el documento Plan.md
que te adjunto (nombres, capas, códigos HTTP, puertos y pruebas).

Tarea: <qué quiero, en una frase> para el CDU<NN> (<nombre>), RF<NN>.

Material adjunto: enunciado, "Requisitos y casos de uso", interfaces de <CDU de los que depende>,
y un ejemplo ya hecho (<CDU de referencia>).

Alcance: crea solo las clases <lista>. No modifiques otras clases. Si necesitas ampliar otra iteración,
dímelo antes y no lo hagas.

Restricciones: puerto <NNNN>, propiedad <modulo>.puerto, HTTP Basic y rol <ROL>, códigos 200/400/401/403/
404/405/503/500, comentarios en español, sin datos clínicos en las respuestas.

Pruebas: diseña primero las tablas de clases de equivalencia, valores límite, conjetura de errores y
pairwise (válidos combinados, no válidos uno a uno) y después el código JUnit con @DisplayName
"CDU<NN> · Servidor · ...". Fuentes simuladas, sin puertos fijos.

Entrega: el código por archivos y una lista de dudas o supuestos. No inventes números de ejecución.
```

### 7.3 Revisión de lo que propone la IA

Antes de aceptar un código o un texto, quien lo incorpora comprueba:

- [ ] Los nombres, paquetes y capas siguen el apartado 3.
- [ ] El puerto es el reservado y no está repetido.
- [ ] Hay autenticación y control de rol, y los códigos HTTP son los de la tabla.
- [ ] No ha modificado otras iteraciones sin avisar.
- [ ] Las pruebas siguen el apartado 4 y no se han debilitado para que pasen.
- [ ] `mvn clean verify` termina en `BUILD SUCCESS` con los mismos números que se van a documentar.
- [ ] La documentación (wiki y `DECISIONS.md`) coincide con lo que hace el código.
- [ ] Se ha anotado el uso de la IA.

## 8. Definición de «hecho» de una iteración

Una iteración está terminada cuando:

1. El servidor y el cliente están implementados y siguen este plan.
2. Las pruebas están diseñadas, con pairwise, y pasan con `mvn clean verify`.
3. Se han hecho las pruebas de acceso no autorizado y las comprobaciones manuales con capturas.
4. La wiki `Iteración-NN` y `DECISIONS.md` están completas y con los números reales.
5. La PR ha sido revisada y aprobada por otra persona, y está integrada en `develop`.
6. Se ha actualizado la planificación (horas y fechas reales) y el inventario.

## 9. Lecciones aprendidas

| Qué pasó | Cómo lo evitamos |
|---|---|
| Dos servidores con el mismo puerto (CDU17 y CDU19). | Tabla de puertos del apartado 3.3. |
| Servidores de citas, agendas y Mis citas sin autenticación (H-01 y H-02). | Todo servidor nuevo comprueba sesión y rol desde el principio. |
| Interfaz e implementación juntas (CDU13, CDU22). | Siempre `IXxxService` y `XxxServiceImpl`. |
| Pairwise añadido tras la v1.0.0. | Se diseña y se prueba en la misma iteración. |
| Tests de GUI con puerto fijo y `BindException`. | Puerto `0` en las pruebas. |
| Ramas `hotfix/` que salían de `develop`. | Apartado 6.1: el nombre depende del origen y del destino. |
| PR de un hotfix con base `develop` en los repositorios teóricos. | Se mira la rama base antes de crear la PR. |
| Ocupación sin médicos configurados en el CDU21. | Las propiedades necesarias se documentan en la wiki y en `DECISIONS.md`. |
| Archivos duplicados `* 2.java` por trabajar en una carpeta de iCloud. | El repositorio se clona **fuera de iCloud Drive** y los duplicados no se suben. |
| El cliente usaba clases internas del servidor (`AutenticacionServiceImpl` en el inicio de sesión). | Módulo `comun` y comunicación solo por HTTP (apartado 2). |
| Ramas creadas desde la web de GitHub (`SheilaCS-patch-8`). | Apartado 6.1: los cambios se hacen en ramas con nombre de tipo y PR. |

## 10. Mantenimiento de este documento

- Se modifica mediante PR a `develop`, como el resto del repositorio.
- Cada cambio se anota en esta tabla y, si es una decisión, en `DECISIONS.md`.

| Versión | Fecha | Cambio |
|---|---|---|
| 1.0 | 07/12/2026 | Primera versión: convenciones de las iteraciones 1 a 22, flujo de ramas y guía para el uso de la IA. |
| 1.1 | 09/12/2026 | Módulo `comun`, puerto 8101, regla de no usar clases del servidor en el cliente, JaCoCo, ramas desde la web y la release de este repositorio con sus pruebas. |
