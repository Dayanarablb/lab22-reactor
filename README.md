# Laboratorio 2.2 - Project Reactor: flujos asíncronos y no bloqueantes

Implementación completa del laboratorio de **Project Reactor** para la asignatura
**Programación Avanzada**. El proyecto modela la consulta asíncrona de incidencias
y construye un `Flux<String>` con sus resúmenes, respetando el orden de llegada,
propagando errores y permitiendo la cancelación.

## 1. Datos generales

| Campo | Valor |
|---|---|
| Asignatura | Programación Avanzada |
| Práctica | Laboratorio 2.2 - Project Reactor |
| Estudiante | Dayanara Bautista |
| NRC | 32821 |
| Fecha de ejecución | 2026-12-08 |
| Repositorio | https://github.com/Dayanarablb/lab22-reactor.git |
| Lenguaje | Java 21 |
| Construcción | Maven 3.9+ |
| Librerías | reactor-core, reactor-test, JUnit Jupiter |
| Framework web | Ninguno (no se usa Spring Boot) |

> El repositorio está publicado en la URL indicada. La rama `main` contiene el
> historial de las ocho fases y el commit de documentación final.

## 2. Objetivos

**Objetivo general:** implementar y verificar flujos asíncronos con Project Reactor,
aplicando `Mono`, `Flux`, operadores de transformación, manejo de errores,
cancelación y pruebas automatizadas con `StepVerifier`.

**Objetivos específicos:**

- Configurar un proyecto Maven con Java 21 y las dependencias de Reactor.
- Comprender la pereza (*laziness*) y las señales del protocolo reactivo.
- Modelar incidencias y registrar una traza con tiempos y nombres de hilo.
- Simular consultas asíncronas de 200 ms sin bloquear el hilo principal.
- Construir un flujo con `concatMap` que conserve el orden de las consultas.
- Ejecutar y explicar los escenarios de éxito, error y cancelación.
- Verificar el comportamiento con siete pruebas automatizadas y una mutación.
- Organizar el código, las evidencias y la documentación en Git.

## 3. Requisitos

- JDK 21 (probado con Microsoft OpenJDK 21.0.13.1).
- Maven 3.9 o superior (probado con 3.9.16).
- Git.
- Editor o IDE (IntelliJ IDEA recomendado).
- No se requieren servicios externos, credenciales ni base de datos.

> En este equipo el comando `mvn` del `PATH` es un lanzador de IntelliJ que fija
> `JAVA_HOME` a un JDK 25 interno. Para que `mvn -v` muestre Java 21 se incluyó
> `scripts/mvn21.cmd`, que usa el Maven real con el JDK 21 del laboratorio.

## 4. Tecnologías

| Tecnología | Versión | Uso |
|---|---|---|
| Java | 21 | Lenguaje y `record` |
| Maven | 3.9.16 | Ciclo de vida y dependencias |
| reactor-core | 3.8.9 (BOM 2025.0.9) | `Mono`, `Flux`, operadores |
| reactor-test | 3.8.9 (BOM 2025.0.9) | `StepVerifier`, `PublisherProbe` |
| JUnit Jupiter | 5.11.4 | Motor de pruebas |
| exec-maven-plugin | 3.5.0 | Ejecutar los escenarios |
| maven-surefire-plugin | 3.5.2 | Ejecutar las pruebas |

Las versiones se gestionan con el BOM `reactor-bom:2025.0.9`, por lo que
`reactor-core` y `reactor-test` quedan alineadas sin declarar versión individual.

## 5. Estructura del proyecto

```text
lab22-reactor-bautista/
|-- pom.xml
|-- README.md
|-- .gitignore
|-- scripts/
|   `-- mvn21.cmd
|-- evidencias/
|   |-- bitacora.md
|   |-- entorno.txt
|   |-- dependency-tree.txt
|   |-- demostracion.txt
|   |-- fase3-traza.txt
|   |-- fase4-mono.txt
|   |-- fase5-flux.txt
|   |-- traza-exito.txt
|   |-- traza-error.txt
|   |-- traza-cancelacion.txt
|   |-- mvn-test.txt
|   |-- mutacion-flatmap.txt
|   |-- estructura-proyecto.txt
|   `-- git-log.txt
`-- src/
    |-- main/java/ec/edu/espe/pa/reactivo/
    |   |-- App.java
    |   |-- Demostracion.java
    |   |-- demo/
    |   |   |-- DemoFase3Traza.java
    |   |   |-- DemoFase4Mono.java
    |   |   `-- DemoFase5Flujo.java
    |   |-- flujo/
    |   |   `-- FlujoResumenes.java
    |   |-- modelo/
    |   |   |-- EstadoIncidencia.java
    |   |   `-- Incidencia.java
    |   |-- servicio/
    |   |   |-- ModoSimulacion.java
    |   |   `-- ServicioIncidencias.java
    |   `-- traza/
    |       `-- Traza.java
    `-- test/java/ec/edu/espe/pa/reactivo/
        |-- FlujoResumenesTest.java
        |-- ReactorDisponibleTest.java
        `-- ServicioIncidenciasTest.java
```

## 6. Descripción de la solución

### 6.1 Modelo

- `EstadoIncidencia`: enumeración `ABIERTA`, `EN_PROCESO`, `CERRADA`.
- `Incidencia`: `record` inmutable con `id`, `estado` y `descripcion`. Valida
  que los campos no sean nulos o vacíos y expone `resumen()` con el formato
  `"INC-001 - ABIERTA"`.

### 6.2 Traza

`Traza` registra eventos con un formato de columnas:

```text
escenario=EXITO | evento=DATO_EMITIDO | id=INC-001 | t= 618 ms | hilo=parallel-1 | detalle=INC-001 - ABIERTA
```

- El tiempo se mide con el reloj de un `Scheduler` de Reactor, no con
  `System.currentTimeMillis()` directo, para funcionar también con tiempo
  virtual en las pruebas.
- Los eventos se guardan en una lista concurrente.
- Los nombres de hilo terminados en `.main()` se normalizan a `main` para que
  la evidencia sea legible.

### 6.3 Servicio de incidencias

`ServicioIncidencias` contiene las tres incidencias fijas:

| ID | Estado |
|---|---|
| INC-001 | ABIERTA |
| INC-002 | EN_PROCESO |
| INC-003 | CERRADA |

`consultar(id)` devuelve `Mono<Incidencia>` y **no se suscribe**. La consulta se
simula así:

```java
return Mono.delay(DEMORA, scheduler)              // 200 ms, no bloqueante
        .flatMap(t -> buscar(id))                 // busca al vencer la demora
        .doOnSubscribe(s -> traza.registrar(...)); // evidencia del inicio
```

`buscar(id)` es privado y lanza `IllegalStateException("Consulta fallida: INC-002")`
cuando el ID es `INC-002` en modo `FALLO_INC_002`. La demora es de 200 ms por
consulta y el servicio nunca llama a `subscribe()`, `block()` ni `sleep()`.

### 6.4 Flujo de resúmenes

```java
public Flux<String> resumenes() {
    return Flux.fromIterable(IDS)
            .doOnSubscribe(s -> traza.registrar(TRAZA, "SUSCRIPCION", null, null))
            .concatMap(servicio::consultar)        // una consulta a la vez, en orden
            .map(Incidencia::resumen)
            .doOnNext(r -> traza.registrar(TRAZA, "DATO_EMITIDO", idDe(r), r))
            .doOnComplete(() -> traza.registrar(TRAZA, "FINALIZACION", null, null))
            .doOnError(e -> traza.registrar(TRAZA, "ERROR", null, e.toString()))
            .doOnCancel(() -> traza.registrar(TRAZA, "CANCELACION", null, null));
}
```

`concatMap` espera a que termine cada `Mono` antes de suscribirse al siguiente.
Eso garantiza el orden y explica que las consultas tarden 200, 400 y 600 ms.

### 6.5 Escenarios

`App` recibe `EXITO`, `ERROR` o `CANCELACION` por `-Dexec.args`. Usa un
`BaseSubscriber` para observar datos, error, completación y cancelación, con
`hookOnNext`, `hookOnError`, `hookOnComplete`, `hookOnCancel` y `hookFinally`.
El `main` se suscribe y espera con un `CountDownLatch` de 5 s; no usa `block()`.
En cancelación, el consumidor cancela tras el primer dato y el programa espera
600 ms en el borde para que se registre `FIN_OBSERVACION` (exigido por la guía;
no está dentro de la canalización reactiva).

### 6.6 Pruebas

Se usan `StepVerifier.withVirtualTime`, `expectNoEvent`, `thenAwait`,
`expectErrorSatisfies`, `thenCancel` y `PublisherProbe`. No se usan
`Thread.sleep()` ni `block()` en las pruebas.

## 7. Comandos de reproducción

Todos los comandos se ejecutan desde la raíz del proyecto en PowerShell.

```powershell
# Verificar el entorno (debe mostrar Java 21)
mvn -v

# Dependencias de Reactor
mvn dependency:tree "-Dincludes=io.projectreactor"

# Compilar y ejecutar las siete pruebas
mvn clean test

# Escenario de éxito
mvn -q compile exec:java '-Dexec.args=EXITO'

# Escenario de error
mvn -q compile exec:java '-Dexec.args=ERROR'

# Escenario de cancelación
mvn -q compile exec:java '-Dexec.args=CANCELACION'

# Demostraciones de las fases 2 a 5
mvn -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.Demostracion'
mvn -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.demo.DemoFase3Traza'
mvn -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.demo.DemoFase4Mono'
mvn -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.demo.DemoFase5Flujo'
```

Si en este equipo `mvn -v` no muestra Java 21, usa `.\scripts\mvn21.cmd` en
lugar de `mvn`; el script fuerza el JDK 21 del laboratorio.

Para guardar una traza en evidencia:

```powershell
mvn -q compile exec:java '-Dexec.args=EXITO' > evidencias\traza-exito.txt
```

Las capturas de pantalla no se incluyen en el repositorio porque deben ser
tomadas por el estudiante en su equipo.

## 8. Resultados obtenidos

### 8.1 Escenario de éxito

Salida completa en `evidencias/traza-exito.txt` (13 líneas). Extracto:

```text
escenario=EXITO | evento=SUSCRIPCION          | id=-        | t= 339 ms | hilo=main
escenario=EXITO | evento=INICIO_CONSULTA      | id=INC-001  | t= 358 ms | hilo=main
escenario=EXITO | evento=MAIN_LIBRE           | id=-        | t= 369 ms | hilo=main
escenario=EXITO | evento=DATO_EMITIDO         | id=INC-001  | t= 618 ms | hilo=parallel-1 | detalle=INC-001 - ABIERTA
escenario=EXITO | evento=CONSUMIDOR_RECIBE    | id=INC-001  | t= 620 ms | hilo=parallel-1 | detalle=INC-001 - ABIERTA
escenario=EXITO | evento=INICIO_CONSULTA      | id=INC-002  | t= 624 ms | hilo=parallel-1
escenario=EXITO | evento=DATO_EMITIDO         | id=INC-002  | t= 837 ms | hilo=parallel-2 | detalle=INC-002 - EN_PROCESO
escenario=EXITO | evento=CONSUMIDOR_RECIBE    | id=INC-002  | t= 837 ms | hilo=parallel-2 | detalle=INC-002 - EN_PROCESO
escenario=EXITO | evento=INICIO_CONSULTA      | id=INC-003  | t= 837 ms | hilo=parallel-2
escenario=EXITO | evento=DATO_EMITIDO         | id=INC-003  | t=1049 ms | hilo=parallel-3 | detalle=INC-003 - CERRADA
escenario=EXITO | evento=CONSUMIDOR_RECIBE    | id=INC-003  | t=1049 ms | hilo=parallel-3 | detalle=INC-003 - CERRADA
escenario=EXITO | evento=FINALIZACION         | id=-        | t=1050 ms | hilo=parallel-3
escenario=EXITO | evento=CONSUMIDOR_COMPLETA  | id=-        | t=1050 ms | hilo=parallel-3
```

Lectura:

1. `SUSCRIPCION` e `INICIO_CONSULTA` ocurren en `main`; luego `MAIN_LIBRE`
   demuestra que `subscribe()` no bloqueó al hilo principal.
2. Cada `DATO_EMITIDO` aparece después del anterior: `concatMap` conserva el
   orden INC-001, INC-002, INC-003.
3. `FINALIZACION` y `CONSUMIDOR_COMPLETA` son las señales terminales normales;
   no hay `ERROR` ni `CANCELACION`.
4. Los tiempos de las consultas 2 y 3 avanzan ~210 ms entre sí. El primer tramo
   es mayor por el arranque en frío de la JVM (primera programación de
   `Mono.delay`), no porque la consulta bloquee.

### 8.2 Escenario de error

Salida completa en `evidencias/traza-error.txt` (8 líneas). Extracto:

```text
escenario=ERROR | evento=DATO_EMITIDO         | id=INC-001  | t= 632 ms | hilo=parallel-1 | detalle=INC-001 - ABIERTA
escenario=ERROR | evento=CONSUMIDOR_RECIBE    | id=INC-001  | t= 632 ms | hilo=parallel-1 | detalle=INC-001 - ABIERTA
escenario=ERROR | evento=INICIO_CONSULTA      | id=INC-002  | t= 634 ms | hilo=parallel-1
escenario=ERROR | evento=ERROR                | id=-        | t= 847 ms | hilo=parallel-2 | detalle=IllegalStateException: Consulta fallida: INC-002
escenario=ERROR | evento=CONSUMIDOR_ERROR     | id=-        | t= 847 ms | hilo=parallel-2 | detalle=IllegalStateException: Consulta fallida: INC-002
```

Lectura:

1. INC-001 se emite normalmente; el fallo ocurre en la segunda consulta.
2. `ERROR` y `CONSUMIDOR_ERROR` son señales terminales de error.
3. No aparece `INC-003` ni `FINALIZACION`: `onError` es terminal y excluyente
   con `onComplete`.

### 8.3 Escenario de cancelación

Salida completa en `evidencias/traza-cancelacion.txt` (8 líneas). Extracto:

```text
escenario=CANCELACION | evento=DATO_EMITIDO         | id=INC-001  | t= 538 ms | hilo=parallel-1 | detalle=INC-001 - ABIERTA
escenario=CANCELACION | evento=CONSUMIDOR_RECIBE    | id=INC-001  | t= 538 ms | hilo=parallel-1 | detalle=INC-001 - ABIERTA
escenario=CANCELACION | evento=CANCELACION          | id=-        | t= 539 ms | hilo=parallel-1
escenario=CANCELACION | evento=CONSUMIDOR_CANCELA   | id=-        | t= 539 ms | hilo=parallel-1
escenario=CANCELACION | evento=FIN_OBSERVACION      | id=-        | t=1147 ms | hilo=main
```

Lectura:

1. Solo se emite INC-001; no aparece `INICIO_CONSULTA` de INC-002.
2. `CANCELACION` se registra antes de `CONSUMIDOR_CANCELA`: la señal de
   cancelación sube al upstream y `doOnCancel` corre dentro de `cancel()`.
3. `FIN_OBSERVACION`, 600 ms después, no muestra datos nuevos; no hay
   `FINALIZACION` porque no hubo `onComplete`.

### 8.4 Pruebas automatizadas

Salida final en `evidencias/mvn-test.txt`:

```text
[INFO] Running ec.edu.espe.pa.reactivo.FlujoResumenesTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running ec.edu.espe.pa.reactivo.ReactorDisponibleTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running ec.edu.espe.pa.reactivo.ServicioIncidenciasTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
[INFO] Results:
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

| # | Clase | Método | Qué verifica | Resultado |
|---|---|---|---|---|
| 1 | `ReactorDisponibleTest` | `reactorEstaDisponible` | Que `Mono.just` emita el valor esperado | PASS |
| 2 | `ServicioIncidenciasTest` | `consultaTardaLaDemoraConfigurada` | Demora de 200 ms desde la suscripción | PASS |
| 3 | `ServicioIncidenciasTest` | `inc002FallaConElMensajeIndicado` | Error de INC-002 con mensaje exacto | PASS |
| 4 | `ServicioIncidenciasTest` | `definirConsultaNoRegistraEventos` | Pereza: sin suscripción no hay traza | PASS |
| 5 | `FlujoResumenesTest` | `exitoEmiteLasTresLineasEnOrdenYCompleta` | Orden, 200 ms entre consultas y completación | PASS |
| 6 | `FlujoResumenesTest` | `errorEnInc002SePropagaYNoSeEmiteInc003` | Error terminal y ausencia de INC-003 | PASS |
| 7 | `FlujoResumenesTest` | `cancelacionTrasLaPrimeraLineaLlegaALaFuente` | Cancelación hasta la fuente (probe) | PASS |

En tiempo virtual las trazas de las pruebas muestran `hilo=main`, porque el
`VirtualTimeScheduler` ejecuta las tareas simuladas en el hilo de la prueba.

### 8.5 Prueba de mutación

Se sustituyó temporalmente `concatMap` por `flatMap` en
`FlujoResumenes.resumenes()` y se ejecutó `mvn clean test`. Resultado:
**BUILD FAILURE** con 3 pruebas fallidas (`evidencias/mutacion-flatmap.txt`):

| Prueba | Síntoma observado |
|---|---|
| `exitoEmiteLasTresLineasEnOrdenYCompleta` | "Unexpected completion during a no-event expectation" |
| `errorEnInc002SePropagaYNoSeEmiteInc003` | El error de INC-002 llega durante la espera sin eventos |
| `cancelacionTrasLaPrimeraLineaLlegaALaFuente` | "La cancelacion debio impedir el inicio de INC-002" (ya se había iniciado) |

Con `flatMap`, las tres consultas arrancan al mismo tiempo. La guía anticipaba
que fallaran al menos éxito y cancelación; en esta versión de Reactor también
falló la prueba de error, lo que se documentó como diferencia.

La salida de la demo con `flatMap` se anexó a `evidencias/fase5-flux.txt`: los
tres `INICIO_CONSULTA` aparecen casi al mismo tiempo y los tres `DATO_EMITIDO`
llegan juntos. Después se restauró `concatMap` y las 7 pruebas volvieron a pasar.

## 9. Análisis

### 9.1 Mono y Flux

`Mono` representa 0 o 1 elemento; por eso cada consulta devuelve
`Mono<Incidencia>`. `Flux` representa 0 a N elementos; por eso el resumen es
`Flux<String>`. La pereza se comprobó en la Fase 2 y en
`definirConsultaNoRegistraEventos`: construir el flujo no ejecuta nada; solo la
suscripción dispara el trabajo.

### 9.2 concatMap frente a flatMap

| Aspecto | `concatMap` | `flatMap` |
|---|---|---|
| Orden de salida | Conserva el orden de los IDs | Depende de quién termine primero |
| Consultas simultáneas | Una a la vez | Hasta el límite de concurrencia |
| Tiempo total (3 × 200 ms) | ~600 ms | ~200 ms |
| Efecto de cancelar tras el primer dato | No se inicia la siguiente consulta | Las otras consultas ya se iniciaron |

La prueba de éxito detecta la diferencia con `expectNoEvent(Duration.ofMillis(199))`
antes de cada dato. La prueba de cancelación la detecta porque con `flatMap` la
traza ya contiene el inicio de INC-002.

### 9.3 Error, completación y cancelación

- `onError` es terminal: después de un error no se emiten más datos ni
  `onComplete`. Por eso no aparece INC-003.
- `onComplete` también es terminal, pero indica final normal.
- La cancelación va del suscriptor hacia la fuente. Los operadores que están
  aguas abajo del punto de cancelación no ven `onCancel`; por ejemplo, en la
  demo de la Fase 2 el `doOnCancel` del `Flux` interno no se ejecuta cuando
  `take(1)` ya completó su rama.
- En `App`, el consumidor llama a `cancel()` y `doOnCancel` registra
  `CANCELACION`; luego el consumidor registra `CONSUMIDOR_CANCELA`.

### 9.4 Tiempos y hilos

- El hilo `main` queda libre después de suscribirse (`MAIN_LIBRE`).
- Las consultas y las emisiones ocurren en `parallel-N`.
- El cambio de hilo por sí solo no prueba no bloqueo; la evidencia es que
  `main` continúa, que no se usan `sleep`/`block` en la canalización, que las
  pruebas con tiempo virtual pasan y que las demoras se respetan.
- La primera consulta de una JVM nueva tarda más por el arranque en frío de la
  programación de `Mono.delay`. Los incrementos posteriores son de ~200 ms.

### 9.5 Tiempo virtual

`StepVerifier.withVirtualTime` reemplaza el `Scheduler` por uno virtual: los
600 ms se simulan sin esperar en tiempo real. El proveedor debe construir el
flujo dentro de la lambda para que use el scheduler virtual; si se construye
antes, el flujo queda atado al scheduler real y la prueba falla o se vuelve
lenta.

### 9.6 PublisherProbe

`PublisherProbe` envuelve una fuente y registra si fue suscrita y cancelada.
Es más fuerte que comprobar solo el consumidor: demuestra que la señal de
cancelación atravesó los operadores y llegó hasta la fuente, y no que se quedó
en el camino.

## 10. Respuestas a las preguntas de análisis

1. **Diferencia entre `Mono` y `Flux`.** `Mono` emite como máximo un elemento;
   `Flux`, de cero a muchos. La consulta usa `Mono<Incidencia>` y el resumen
   `Flux<String>`.
2. **Diferencia entre `Mono.delay` y `Thread.sleep`.** `Mono.delay` programa
   una tarea en un `Scheduler` y libera el hilo; `Thread.sleep` bloquea el hilo
   actual. Si se usara `sleep` en el servicio, se bloquearían los hilos
   `parallel`, se reduciría la concurrencia y el no bloqueo sería falso. La
   demora de `Mono.delay` tampoco garantiza el orden: el orden lo da
   `concatMap`.
3. **Por qué no se emite INC-003.** `onError` es terminal. `concatMap` detiene
   la secuencia interior y propaga el error; no se suscribe a INC-003.
   `onErrorResume` dentro de `concatMap` recuperaría solo INC-002 y permitiría
   continuar con INC-003 (el flujo completaría). Colocado después de
   `concatMap`, terminaría todo el flujo y se perderían los IDs restantes.
4. **Cómo llega `onCancel` al upstream.** La cancelación viaja desde el
   suscriptor hacia atrás. `doOnCancel` se ejecuta cuando la señal pasa por ese
   operador. Los operadores aguas abajo del punto de cancelación no la ven;
   pueden haber recibido `onComplete` (por ejemplo, `take`).
5. **Ventajas del tiempo virtual.** Permite probar demoras de cientos de
   milisegundos en milisegundos reales, de forma determinista y sin `sleep`.
   El flujo debe construirse dentro del proveedor para que use el
   `VirtualTimeScheduler`.
6. **Qué demuestra `PublisherProbe`.** Que la fuente fue efectivamente
   suscrita y cancelada. No basta con que el consumidor llame a `cancel()`:
   la señal podría no llegar a la fuente si un operador la intercepta.

## 11. Respuestas a las preguntas de evaluación

1. **`Mono` frente a `Flux`.** Un `Mono<Incidencia>` para una consulta única y
   un `Flux<String>` para la secuencia de resúmenes; así se expresa en los tipos
   que puede haber cero, uno o varios elementos.
2. **`Mono.delay` frente a `Thread.sleep`.** `Mono.delay` es no bloqueante y
   usa un scheduler; `Thread.sleep` ocupa el hilo. Bloquear los hilos
   `parallel` degradaría la concurrencia y ocultaría el error conceptual. El
   orden no depende de la demora, sino de `concatMap`.
3. **Error sin INC-003.** `onError` es terminal; `concatMap` no continúa.
   `onErrorResume` interno por consulta permitiría seguir; después de
   `concatMap` cambiaría el resultado global.
4. **`doOnCancel` y la dirección de la cancelación.** La cancelación va del
   suscriptor al publicador; `doOnCancel` se ejecuta al paso de la señal. Los
   operadores aguas abajo del punto de cancelación no la reciben.
5. **Tiempo virtual.** Elimina esperas reales, hace las pruebas rápidas y
   deterministas, y exige construir el flujo dentro del proveedor para usar el
   scheduler virtual.
6. **`PublisherProbe` y confirmación de cancelación.** Confirma la suscripción
   y la cancelación en la fuente; es la evidencia de que la señal llegó al
   origen y no se quedó en un operador intermedio.

## 12. Bitácora resumida

La bitácora completa, con comandos y resultados, está en
`evidencias/bitacora.md`.

| Fase | Punto de control | Resultado |
|---|---|---|
| 1 | Proyecto Maven, Java 21 y Reactor | BUILD SUCCESS, 1 prueba, reactor-core 3.8.9 |
| 2 | Pereza y señales | Sin suscripción no hay ejecución; `take` cancela aguas arriba |
| 3 | Modelo y traza | Formato estable, tiempos y hilos correctos |
| 4 | Consultas con `Mono` | 200 ms por consulta, sin bloqueo, error de INC-002 |
| 5 | `Flux` con `concatMap` | Orden INC-001, INC-002, INC-003; ~200 ms entre datos |
| 6 | Escenarios | Éxito, error y cancelación con trazas completas |
| 7 | Pruebas y mutación | 7/7 pruebas; con `flatMap` fallan 3 |
| 8 | Documentación y Git | README, guía de capturas, evidencias y commits |

## 13. Evidencias

| Archivo | Contenido |
|---|---|
| `evidencias/entorno.txt` | Versiones de Java, Maven y Reactor |
| `evidencias/dependency-tree.txt` | Árbol de dependencias de Reactor |
| `evidencias/demostracion.txt` | Pereza, señales y `take` de la Fase 2 |
| `evidencias/fase3-traza.txt` | Modelo y traza de la Fase 3 |
| `evidencias/fase4-mono.txt` | Consultas `Mono` de la Fase 4 |
| `evidencias/fase5-flux.txt` | `concatMap` y comparación con `flatMap` |
| `evidencias/traza-exito.txt` | Escenario de éxito |
| `evidencias/traza-error.txt` | Escenario de error |
| `evidencias/traza-cancelacion.txt` | Escenario de cancelación |
| `evidencias/mvn-test.txt` | Salida final de las 7 pruebas |
| `evidencias/mutacion-flatmap.txt` | Fallo de la mutación |
| `evidencias/estructura-proyecto.txt` | Árbol del proyecto |
| `evidencias/git-log.txt` | Historial de commits |
| `evidencias/bitacora.md` | Registro cronológico del proceso |

Las capturas de pantalla no se incluyen en el repositorio porque deben ser
tomadas por el estudiante en su equipo.

## 14. Registro de uso de inteligencia artificial

| Campo | Detalle |
|---|---|
| Objetivo | Generar la base de código del laboratorio y solicitar explicaciones de los operadores reactivos, a solicitud del estudiante |
| Herramienta | Asistente de IA de línea de comandos (opencode) |
| Uso declarado | Generación de código y solicitud de explicaciones |
| Prompt relevante | Se pidió implementar las ocho fases, las siete pruebas, la mutación y las evidencias, y explicar `Mono`, `Flux`, `concatMap`, `flatMap`, los `doOn*`, `StepVerifier.withVirtualTime` y la cancelación |
| Sugerencias aplicadas | Estructura por fases, `Mono.delay` + `flatMap`, `concatMap` en el flujo, los cinco `doOn*`, `StepVerifier.withVirtualTime`, `PublisherProbe` y separación de evidencias |
| Verificación realizada | `mvn clean test` (7/7), tres escenarios, mutación (3 fallos), restauración (7/7) y revisión de las tres trazas |
| Revisión del estudiante | El estudiante revisó el código generado y solicitó explicaciones; comprobó el orden de las trazas, la diferencia entre éxito, error y cancelación, y que la mutación `flatMap` rompe las pruebas |
| Cambio realizado por el estudiante | Corrigió el usuario del repositorio a `Dayanarablb`, actualizó el NRC a 32821 y eliminó la guía de capturas para dejar solo los archivos de entrega |
| Limitación | La IA no puede tomar las capturas ni sustituir la explicación oral; la responsabilidad de entender y defender el código es del estudiante |
| Diferencia encontrada | La guía suponía que `take(3)` no cancelaba; en Reactor 3.8.9 sí cancela al alcanzar el límite. Se documentó y se añadió `take(4)` para mostrar el caso sin cancelación |

## 15. Reflexión personal

Lo que más me costó fue entender que definir un `Mono` o un `Flux` no ejecuta
nada y que el trabajo empieza recién con la suscripción. Al principio miraba la
traza y no comprendía por qué no aparecía ningún evento; después entendí que
debía suscribirme y que la demora de `Mono.delay` también empieza en ese
momento. Otro punto difícil fue el tiempo virtual: si el flujo se construye
fuera del proveedor de `StepVerifier.withVirtualTime`, la prueba usa el reloj
real y se vuelve lenta o falla. Construirlo dentro de la lambda fue la
corrección clave.

El error que más me enseñó fue la mutación de `concatMap` a `flatMap`. Al
ejecutar las pruebas fallaron tres, no solo una: el éxito falló porque los
datos llegaban juntos, el error porque INC-002 aparecía antes de lo esperado y
la cancelación porque INC-002 ya se había iniciado. Ver la traza con los tres
`INICIO_CONSULTA` casi al mismo tiempo me hizo comprender que la demora de
200 ms no garantiza el orden; el orden lo impone `concatMap`. También aprendí
que la cancelación viaja del consumidor hacia la fuente y que `PublisherProbe`
es necesario para demostrar que la señal llegó hasta el origen.

Si volviera a hacer la práctica, empezaría por verificar el JDK y el Maven
antes de escribir código, porque perdí tiempo con un lanzador de Maven que
usaba otro JDK. También guardaría las evidencias a medida que ejecutaba cada
fase, en lugar de reconstruirlas al final, y dejaría la mutación en un archivo
aparte para no confundirla con el código definitivo. Antes del `push` revisaría
dos veces la URL del repositorio, porque el error estaba en el nombre del
usuario y no en las credenciales.

Me llevo como aprendizaje que una traza bien diseñada permite explicar el
comportamiento sin adivinar: muestra el orden, el tiempo y el hilo de cada
señal. Ahora puedo justificar por qué se usa `concatMap`, por qué el error es
terminal, por qué después de cancelar no hay `onComplete` y por qué un cambio
de hilo, por sí solo, no demuestra que una espera sea no bloqueante.

## 16. Preparación del informe ESPE

| Sección del informe | Fuente |
|---|---|
| Resumen | Secciones 2 y 8 de este README |
| Introducción | Secciones 2 y 6.1-6.3 |
| Objetivos | Sección 2 |
| Marco teórico | Secciones 9.1-9.6 y referencias |
| Procedimiento | Sección 7 y evidencias del repositorio |
| Resultados y análisis | Sección 8 y bitácora |
| Gráficos e imágenes | Capturas de la guía (las toma el estudiante) |
| Discusión | Secciones 8.5, 9.2 y 9.4 |
| Conclusiones | Sección 17 |
| Bibliografía | Sección 19 |

## 17. Conclusiones

- Se implementó un flujo reactivo completo con `Mono`, `Flux`, `concatMap`,
  manejo de errores, cancelación y pruebas automatizadas.
- `concatMap` es la pieza que garantiza el orden; la demora de 200 ms no lo
  garantiza por sí sola.
- El error de INC-002 es terminal y detiene la secuencia; la cancelación viaja
  al upstream y evita que se inicie INC-002.
- Las siete pruebas pasan y la mutación a `flatMap` produce tres fallos, lo que
  confirma que las pruebas verifican el comportamiento esperado.
- El uso de tiempo virtual permite probar demoras sin esperar en tiempo real y
  sin `Thread.sleep`.

## 18. Recomendaciones

- Ejecutar siempre con JDK 21 y comprobar con `mvn -v` antes de tomar capturas.
- No usar `block()`, `sleep()` ni `subscribe()` dentro de la canalización.
- Construir el flujo dentro del proveedor de `StepVerifier.withVirtualTime`.
- Revisar el código antes de la defensa y poder explicar cada operador.
- Verificar el remoto con `git remote -v` antes de hacer `push`.

## 19. Referencias

- Project Reactor. *Reactor 3 Reference Guide - Testing*.
  https://projectreactor.io/docs/core/release/reference/testing.html
- Project Reactor. *Flux API*.
  https://projectreactor.io/docs/core/release/api/reactor/core/publisher/Flux.html
- Project Reactor. *Mono API*.
  https://projectreactor.io/docs/core/release/api/reactor/core/publisher/Mono.html
- Project Reactor. *Reactor 3 Reference Guide*.
  https://projectreactor.io/docs/core/release/reference/
- JUnit Team. *JUnit 5 User Guide*.
  https://junit.org/junit5/docs/current/user-guide/
- Oracle. *Java SE 21 API Documentation*.
  https://docs.oracle.com/en/java/javase/21/docs/api/
- Apache Maven. *Maven Guides*.
  https://maven.apache.org/guides/
