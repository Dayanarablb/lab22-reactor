# Bitacora de desarrollo - Laboratorio 2.2 Project Reactor

## Datos generales

- **Asignatura:** Programacion Avanzada (NRC 32821)
- **Practica:** Laboratorio 2.2 - Flujos asincronos con Project Reactor
- **Estudiante:** Dayana Bautista
- **Repositorio:** https://github.com/Dayanarablb/lab22-reactor.git
- **Fecha de inicio:** 2026-12-07
- **Sistema:** Windows 11, JDK 21.0.13 (Microsoft Build of OpenJDK), Maven 3.9.16
- **Paquete base:** `ec.edu.espe.pa.reactivo`

> Esta bitacora registra lo que realmente se ejecuto durante el desarrollo:
> comandos, salidas, decisiones y correcciones. Las "predicciones" se anotan
> como hipotesis derivadas de la guia antes de mirar cada salida; si la salida
> no coincide, se explica la diferencia.

---

## Fase 1. Preparacion del proyecto Maven y Reactor

**Fecha y hora:** 2026-12-07 21:38 (America/Guayaquil)

### Actividades

1. Se verifico el entorno. El equipo tenia Java 17 en el `PATH` y el lanzador
   `mvn` instalado por IntelliJ fijaba `JAVA_HOME` a un JDK 25 interno. Para
   cumplir la guia se instalo Microsoft Build of OpenJDK 21.0.13 y se ejecuto
   Maven con ese JDK.
2. Se creo el proyecto Maven con `groupId=ec.edu.espe.pa`,
   `artifactId=lab22-reactor-bautista` y `maven.compiler.release=21`.
3. Se agrego el BOM `io.projectreactor:reactor-bom:2025.0.9` en
   `<dependencyManagement>` con `<type>pom</type>` y `<scope>import</scope>`.
4. Se declararon `reactor-core`, `reactor-test` (scope `test`) y
   `junit-jupiter:5.11.4` (scope `test`).
5. Se configuraron `maven-compiler-plugin:3.13.0`,
   `maven-surefire-plugin:3.5.2` y `exec-maven-plugin:3.5.0` con
   `mainClass=ec.edu.espe.pa.reactivo.App`.
6. Se creo la prueba de humo `ReactorDisponibleTest`.

### Comandos ejecutados

```powershell
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-21.0.13.103-hotspot'
$mvn='C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd'
& $mvn -v
& $mvn dependency:tree -Dincludes=io.projectreactor
& $mvn clean test
```

> En PowerShell los parametros con punto, como `-Dstyle.color=never`, deben ir
> entre comillas simples. En el primer intento no se citaron y Maven interpreto
> `.color=never` como una fase de ciclo de vida; se corrigio citando el
> argumento completo.

### Resultado observado

- `mvn -v`: Java 21.0.13.1 (Microsoft), Maven 3.9.16.
- `dependency:tree`:
  - `io.projectreactor:reactor-core:jar:3.8.9:compile`
  - `io.projectreactor:reactor-test:jar:3.8.9:test`
- `mvn clean test`: `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0` y
  `BUILD SUCCESS`.

### Prediccion / hipotesis

Antes de compilar se esperaba que el BOM resolviera reactor-core y reactor-test
a la misma version (3.8.x) y que la prueba de humo terminara en menos de dos
segundos.

### Diferencia y correccion

La unica diferencia fue el JDK usado por el lanzador `mvn` (JDK 25 del IDE).
Se soluciono invocando el `mvn.cmd` real de Maven con `JAVA_HOME` apuntando al
JDK 21. No se modifico la configuracion global del equipo.

### Evidencias generadas

- `evidencias/entorno.txt` (salida de `mvn -v`)
- `evidencias/dependency-tree.txt` (arbol de dependencias de Reactor)
- `evidencias/mvn-test.txt` (se regenera en la Fase 7 con las siete pruebas)

### Commit

`fase1: configuracion del proyecto Maven y Reactor`

---

## Fase 2. Demostracion de Mono, Flux, senales y cancelacion

**Fecha y hora:** 2026-12-07 21:41 (America/Guayaquil)

### Actividades

1. Se creo `Demostracion.java` con tres bloques: perezosidad, senales de datos
   y error, y posicion de `doOnCancel` respecto a `take(n)`.
2. Se ajusto `pom.xml` para que `exec-maven-plugin` use la propiedad
   `${exec.mainClass}` (con valor por defecto `App`). Sin este cambio,
   `-Dexec.mainClass` no sobrescribia la clase configurada y Maven intentaba
   ejecutar `App`, que aun no existia.
3. Se ejecuto la demostracion y se guardo la salida completa.

### Comando ejecutado

```powershell
& $mvn -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.Demostracion'
```

### Prediccion / hipotesis

- "Mono definido" debia aparecer antes que `onSubscribe`, porque definir no
  suscribe.
- `onSubscribe` debia correr en `main` (la suscripcion la hace main), y el
  valor de `Mono.delay` debia llegar en un hilo `parallel-N`.
- El Flux de numeros debia emitir 10 y 20, luego `onError`, sin `onComplete`.
- Con `doOnCancel` antes de `take(1)` debia verse la cancelacion; despues de
  `take(1)`, no.

### Resultado observado

```
=== 1) Monos y Flux: definir no ejecuta ===
Mono definido; todavia no hay suscripcion

=== 2) Suscripcion: la canalizacion se enciende ===
onSubscribe en ec.edu.espe.pa.reactivo.Demostracion.main()
main sigue libre mientras corre la demora
onNext 10
onNext 20
onError falla en 3
Recibido: hola desde parallel-1
```

La hipotesis se cumplio. Ademas se observo que el Flux sincrono termino
(con error) antes de que llegara el valor retrasado del Mono, porque `main`
siguio ejecutando mientras `Mono.delay` contaba en segundo plano.

### Diferencia relevante con la guia

La guia sugiere que con `take(3)` no se cancela nada. En Reactor 3.8.9 se
observo lo contrario: al recibir el tercer elemento, `take(3)` ya alcanzo su
limite y cancela aguas arriba; por eso `doOnCancel` se ejecuta:

```
--- c) take(3): alcanza el limite y cancela aguas arriba ---
A
B
C
cancelacion observada al alcanzar el limite
```

Para mostrar un caso sin cancelacion se agrego `take(4)`: la fuente solo tiene
tres elementos y termina con `onComplete` antes de que se alcance el limite,
asi que no hay cancelacion. Esta diferencia se documenta tal como se observo,
sin modificar la conclusion de la guia sobre la posicion de los operadores.

### Evidencia generada

- `evidencias/demostracion.txt` (salida completa de la demostracion)

### Commit

`fase2: demostracion de Mono Flux y senales`

---

## Fase 3. Modelo de incidencias y sistema de trazas

**Fecha y hora:** 2026-12-07 21:47 (America/Guayaquil)

### Actividades

1. Se creo el enum `EstadoIncidencia` con ABIERTA, EN_PROCESO y CERRADA.
2. Se creo el record `Incidencia`, con validacion de id y estado mediante
   `Objects.requireNonNull` y el metodo `resumen()` con formato `ID - ESTADO`.
3. Se creo la clase `Traza`, que usa:
   - un `Scheduler` de Reactor como reloj (real en la App, virtual en pruebas);
   - una `CopyOnWriteArrayList` para registrar desde varios hilos;
   - un formato de columnas con anchos fijos.
4. Se creo `DemoFase3Traza` como verificacion reproducible de la fase. La guia
   pide un main temporal; se conserva como demo para que la evidencia se pueda
   regenerar. No se agregan pruebas JUnit en esta fase para mantener las siete
   pruebas obligatorias de la Fase 7.
5. Se normalizo el nombre del hilo terminado en `.main()` a `main`. El plugin
   `exec:java` ejecuta main en un hilo llamado
   `clase.main()`; sin normalizar, la traza mostraba ese nombre largo.

### Comando ejecutado

```powershell
& $mvn -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.demo.DemoFase3Traza'
```

### Prediccion / hipotesis

`new Incidencia("INC-002", EN_PROCESO).resumen()` debia devolver
`INC-002 - EN_PROCESO`; los datos nulos debian lanzar
`NullPointerException`; las dos lineas de traza debian tener las mismas
columnas y `t` no debia disminuir.

### Resultado observado

```
resumen() -> INC-002 - EN_PROCESO
id nulo rechazado: El id es obligatorio
estado nulo rechazado: El estado es obligatorio
escenario=PRUEBA | evento=SUSCRIPCION          | id=-        | t=   0 ms | hilo=main
escenario=PRUEBA | evento=DATO_EMITIDO         | id=INC-001  | t= 241 ms | hilo=parallel-1 | detalle=INC-001 - ABIERTA
Verificacion Fase 3 correcta: columnas completas y t no disminuye.
```

Todas las comprobaciones pasaron. Se observo un detalle: la demora solicitada
fue de 10 ms y la traza marco 241 ms. Al medir por separado se comprobo que la
**primera** llamada a `Mono.delay` en una JVM nueva tarda unos 400 ms por la
inicializacion interna de Reactor; las siguientes llamadas respetan la demora
(por ejemplo, 210 ms para una demora de 200 ms). No es un bloqueo ni un error
del codigo: es costo de arranque. En las trazas reales, la primera consulta
puede mostrar ese sobrecosto y las siguientes creceran de 200 en 200 ms.

### Evidencia generada

- `evidencias/fase3-traza.txt`

### Commit

`fase3: modelo de incidencias y sistema de trazas`

---

## Fase 4. Consulta simulada con Mono y demora no bloqueante

**Fecha y hora:** 2026-12-07 21:53 (America/Guayaquil)

### Actividades

1. Se creo `ModoSimulacion` con NORMAL y FALLO_INC_002.
2. Se creo `ServicioIncidencias` con el mapa inmutable de las tres
   incidencias, la demora `DEMORA = 200 ms` y el identificador que falla.
3. `buscar(id)` devuelve siempre un Mono:
   - `Mono.error(new IllegalStateException("Consulta fallida: " + id))` en
     modo FALLO_INC_002 para INC-002;
   - `Mono.just(incidencia)` si el id existe;
   - `Mono.error(new NoSuchElementException(...))` si no existe.
4. `consultar(id)` se implemento como
   `Mono.delay(DEMORA).flatMap(t -> buscar(id)).doOnSubscribe(...)`.
5. Se creo `DemoFase4Mono` para verificar la perezosidad y las dos consultas.

### Por que buscar va dentro de flatMap

`buscar(id)` debe ejecutarse **despues** de la demora. Si se llamara antes,
`Mono.just(DATOS.get(id))` se evaluaria al construir la consulta (y
`DATOS.get` podria devolver null, lo que `Mono.just` no acepta). Con
`flatMap`, la busqueda se construye y suscribe solo cuando `Mono.delay` emite
su tick, es decir, cuando termina la espera.

### Comando ejecutado

```powershell
& $mvn -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.demo.DemoFase4Mono'
```

### Prediccion / hipotesis

- Al definir `consultar("INC-001")` sin suscribirse, la traza debia quedar
  vacia.
- Al suscribirse, `INICIO_CONSULTA` debia salir en main y el valor de
  INC-001 debia llegar unos 200 ms despues en un hilo `parallel-N`.
- En modo FALLO_INC_002, INC-002 debia emitir `IllegalStateException` con el
  mensaje `Consulta fallida: INC-002`, sin lanzar la excepcion desde el
  metodo.

### Resultado observado

```
=== 1) Definir la consulta NO la ejecuta ===
Mono definido: true
Lineas de traza tras definir: 0

=== 2) Consulta NORMAL de INC-001 ===
escenario=FASE4-NORMAL | evento=INICIO_CONSULTA      | id=INC-001  | t= 218 ms | hilo=main
CONSUMIDOR_RECIBE -> INC-001 - ABIERTA
CONSUMIDOR_COMPLETA

=== 3) Consulta FALLO_INC_002 de INC-002 ===
escenario=FASE4-FALLO | evento=INICIO_CONSULTA      | id=INC-002  | t=   0 ms | hilo=main
CONSUMIDOR_ERROR  -> IllegalStateException: Consulta fallida: INC-002
```

La perezosidad se confirmo: 0 lineas antes de suscribirse. El error viajo
como senal y fue consumido por el segundo argumento de `subscribe`, sin
excepcion no controlada.

Se observo que el primer `INICIO_CONSULTA` marco 218 ms de tiempo relativo
aunque ocurre al suscribirse. La causa es el costo de inicializacion de las
clases de Reactor en la primera suscripcion de la JVM; en la segunda consulta
el mismo evento marco 0 ms. Esto no es una espera bloqueante de 218 ms dentro
del codigo.

### Evidencia generada

- `evidencias/fase4-mono.txt`

### Commit

`fase4: implementacion de consultas asincronas con Mono`

---

## Fase 5. Flujo de resumenes con Flux, concatMap, map y doOn*

**Fecha y hora:** 2026-12-07 21:57 (America/Guayaquil)

### Actividades

1. Se creo `FlujoResumenes` con la lista `IDS` en el orden obligatorio.
2. `resumenes()` se construyo con:
   `Flux.fromIterable(IDS) -> concatMap(servicio::consultar) -> map(Incidencia::resumen)`
   y, al final, los cinco observadores `doOnSubscribe`, `doOnNext`,
   `doOnComplete`, `doOnError` y `doOnCancel`.
3. El metodo devuelve el Flux sin suscribirse; la suscripcion queda en el
   consumidor.
4. Se creo `DemoFase5Flujo` y se guardo la salida con concatMap.

### Prediccion / hipotesis

Cada `INICIO_CONSULTA` debia aparecer despues del `DATO_EMITIDO` anterior;
los datos debian salir en el orden INC-001, INC-002, INC-003 y los tiempos
debían crecer aproximadamente 200 ms entre consultas. Al final debia verse
`FINALIZACION` y luego `CONSUMIDOR_COMPLETA`.

### Resultado observado

```
escenario=FASE5-CONCAT | evento=SUSCRIPCION          | id=-        | t= 228 ms | hilo=main
escenario=FASE5-CONCAT | evento=INICIO_CONSULTA      | id=INC-001  | t= 238 ms | hilo=main
escenario=FASE5-CONCAT | evento=DATO_EMITIDO         | id=INC-001  | t= 480 ms | hilo=parallel-1 | detalle=INC-001 - ABIERTA
CONSUMIDOR_RECIBE -> INC-001 - ABIERTA
escenario=FASE5-CONCAT | evento=INICIO_CONSULTA      | id=INC-002  | t= 482 ms | hilo=parallel-1
escenario=FASE5-CONCAT | evento=DATO_EMITIDO         | id=INC-002  | t= 692 ms | hilo=parallel-2 | detalle=INC-002 - EN_PROCESO
CONSUMIDOR_RECIBE -> INC-002 - EN_PROCESO
escenario=FASE5-CONCAT | evento=INICIO_CONSULTA      | id=INC-003  | t= 695 ms | hilo=parallel-2
escenario=FASE5-CONCAT | evento=DATO_EMITIDO         | id=INC-003  | t= 909 ms | hilo=parallel-3 | detalle=INC-003 - CERRADA
CONSUMIDOR_RECIBE -> INC-003 - CERRADA
escenario=FASE5-CONCAT | evento=FINALIZACION         | id=-        | t= 910 ms | hilo=parallel-3
CONSUMIDOR_COMPLETA
```

El orden se cumplio. Las diferencias entre datos sucesivos fueron 212 ms,
217 ms y 214 ms; el primer tramo incluyo el sobrecosto de inicializacion de
Reactor ya explicado en la Fase 3. Nunca se solaparon dos consultas: cada
`INICIO_CONSULTA` ocurre despues del `DATO_EMITIDO` previo.

La comparacion con flatMap se realizara en la Fase 7 (prueba de mutacion) y
su salida se anexara a `evidencias/fase5-flux.txt`.

### Evidencia generada

- `evidencias/fase5-flux.txt` (parte con concatMap)

### Commit

`fase5: implementacion del flujo reactivo con Flux y concatMap`

---

## Fase 6. Ejecucion de los tres escenarios con trazas

**Fecha y hora:** 2026-12-07 22:01 (America/Guayaquil)

### Actividades

1. Se creo `App` con el switch EXITO / ERROR / CANCELACION:
   - EXITO: modo NORMAL, sin cancelar;
   - ERROR: modo FALLO_INC_002, sin cancelar;
   - CANCELACION: modo NORMAL, cancelando tras la primera linea.
2. Se implemento un `BaseSubscriber` con `hookOnNext`, `hookOnComplete`,
   `hookOnError`, `hookOnCancel` y `hookFinally`.
3. Se ejecutaron los tres escenarios y se guardo una traza por escenario.
4. Se agregaron, al final de cada archivo, tres comentarios de lectura que
   senalan las lineas clave de la evidencia (no forman parte de la salida del
   programa).

### Prediccion / hipotesis antes de ejecutar

- **EXITO:** tres datos en orden, luego FINALIZACION y CONSUMIDOR_COMPLETA.
- **ERROR:** linea de INC-001, error de INC-002 y **ninguna** linea de
  INC-003; no debe aparecer FINALIZACION.
- **CANCELACION:** solo INC-001; no debe aparecer `INICIO_CONSULTA` de
  INC-002 ni FINALIZACION; `CANCELACION` debe registrarse antes que
  `CONSUMIDOR_CANCELA`; tras 600 ms, FIN_OBSERVACION sin datos nuevos.

### Comandos ejecutados

```powershell
& $mvn -q compile exec:java '-Dexec.args=EXITO'       > evidencias/traza-exito.txt
& $mvn -q compile exec:java '-Dexec.args=ERROR'       > evidencias/traza-error.txt
& $mvn -q compile exec:java '-Dexec.args=CANCELACION' > evidencias/traza-cancelacion.txt
```

### Resultado observado (extractos)

EXITO (13 lineas): los tres resumenes, FINALIZACION y CONSUMIDOR_COMPLETA.
El primer `DATO_EMITIDO` de INC-001 ocurrio a 618 ms por el costo de arranque
de Reactor; los siguientes crecieron ~210 ms. `MAIN_LIBRE` aparecio a 369 ms,
inmediatamente despues de la suscripcion, antes de cualquier dato.

ERROR (8 lineas, sin INC-003):

```
escenario=ERROR | evento=INICIO_CONSULTA      | id=INC-002  | t= 634 ms | hilo=parallel-1
escenario=ERROR | evento=ERROR                | id=-        | t= 847 ms | hilo=parallel-2 | detalle=IllegalStateException: Consulta fallida: INC-002
escenario=ERROR | evento=CONSUMIDOR_ERROR     | id=-        | t= 847 ms | hilo=parallel-2 | detalle=IllegalStateException: Consulta fallida: INC-002
```

CANCELACION (8 lineas, sin INC-002):

```
escenario=CANCELACION | evento=CONSUMIDOR_RECIBE    | id=INC-001  | t= 538 ms | hilo=parallel-1 | detalle=INC-001 - ABIERTA
escenario=CANCELACION | evento=CANCELACION          | id=-        | t= 539 ms | hilo=parallel-1
escenario=CANCELACION | evento=CONSUMIDOR_CANCELA   | id=-        | t= 539 ms | hilo=parallel-1
escenario=CANCELACION | evento=FIN_OBSERVACION      | id=-        | t=1147 ms | hilo=main
```

Todas las predicciones se cumplieron.

### Explicacion de los eventos clave

- **Orden de cancelacion:** al recibir INC-001, `hookOnNext` llama a
  `cancel()`. Esa llamada viaja aguas arriba y ejecuta el `doOnCancel` del
  flujo, que registra `CANCELACION`; cuando `cancel()` retorna, el
  `BaseSubscriber` ejecuta `hookOnCancel` y registra `CONSUMIDOR_CANCELA`.
  Por eso CANCELACION aparece primero.
- **Sin FINALIZACION en la cancelacion:** la cancelacion no es un
  `onComplete`; el flujo no termina normalmente, el consumidor decide dejar
  de pedir datos.
- **Sin INC-003 en el error:** `onError` es terminal. Al fallar INC-002, el
  `concatMap` no inicia la consulta de INC-003.
- **Hilos:** la suscripcion y las escrituras de main ocurren en `main`; los
  datos y las senales terminales llegan en `parallel-N`, porque `Mono.delay`
  usa `Schedulers.parallel()`.

### Evidencias generadas

- `evidencias/traza-exito.txt`
- `evidencias/traza-error.txt`
- `evidencias/traza-cancelacion.txt`

### Commit

`fase6: ejecucion de escenarios de exito error y cancelacion`

---

## Fase 7. Pruebas automatizadas con StepVerifier y tiempo virtual

**Fecha y hora:** 2026-12-07 21:55 a 21:57 (America/Guayaquil)

### Actividades

1. Se completo `FlujoResumenesTest` (3 pruebas):
   - exito: tres lineas en orden, `expectNoEvent` de 199 ms entre consultas,
     `thenAwait(1 ms)`, `expectComplete`;
   - error: INC-001, luego `expectErrorSatisfies` con
     `IllegalStateException` y el mensaje exacto; se comprueba que la traza no
     menciona INC-003 y que no hay FINALIZACION;
   - cancelacion: `expectNext(INC-001)`, `thenCancel()`,
     `PublisherProbe.assertWasSubscribed()` y `assertWasCancelled()`; se
     comprueba que no se inicio INC-002 y que `doOnCancel` registro
     CANCELACION.
2. Se completo `ServicioIncidenciasTest` (3 pruebas):
   - demora de 200 ms desde la suscripcion;
   - error de INC-002 despues de la demora;
   - definir la consulta sin suscribirse deja la traza vacia.
3. Se mantuvo `ReactorDisponibleTest` (1 prueba) de la Fase 1.
4. Se ejecuto la prueba de mutacion: `concatMap` se sustituyo temporalmente
   por `flatMap`, se ejecutaron las pruebas, se guardo el fallo y se restauro
   `concatMap`.
5. Se ejecuto `mvn clean test` con la implementacion restaurada.

### Resultado de `mvn clean test`

```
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

En tiempo virtual las trazas de las pruebas muestran los eventos en
`hilo=main`: el `VirtualTimeScheduler` ejecuta las tareas simuladas en el hilo
de la prueba, no en `parallel-N`. Los tiempos si son los esperados: 0, 200,
400 y 600 ms.

### Prueba de mutacion (flatMap en lugar de concatMap)

Comando: `mvn clean test`. Resultado: **BUILD FAILURE** con 3 pruebas fallidas
(la guia anticipaba al menos exito y cancelacion):

```
[ERROR] Failures:
[ERROR]   FlujoResumenesTest.cancelacionTrasLaPrimeraLineaLlegaALaFuente:140
          La cancelacion debio impedir el inicio de INC-002
[ERROR]   FlujoResumenesTest.errorEnInc002SePropagaYNoSeEmiteInc003:101
          Unexpected error during a no-event expectation:
          java.lang.IllegalStateException: Consulta fallida: INC-002
[ERROR]   FlujoResumenesTest.exitoEmiteLasTresLineasEnOrdenYCompleta:74
          Unexpected completion during a no-event expectation
[ERROR] Tests run: 7, Failures: 3, Errors: 0, Skipped: 0
```

Con `flatMap`, las tres consultas arrancan al mismo tiempo. Por eso:
- el exito falla en `expectNoEvent`, porque los datos llegan juntos;
- el error falla, porque el error de INC-002 aparece durante la espera sin
  eventos;
- la cancelacion falla, porque INC-002 ya se habia iniciado y la traza lo
  demuestra.

La salida de la demo con flatMap se anexo a `evidencias/fase5-flux.txt`:
los tres `INICIO_CONSULTA` aparecen casi al mismo tiempo y los tres
`DATO_EMITIDO` llegan juntos.

Despues se restauro `concatMap` y se volvio a ejecutar `mvn clean test`:
7 pruebas correctas y `BUILD SUCCESS`.

### Evidencias generadas

- `evidencias/mvn-test.txt` (salida final con 7 pruebas)
- `evidencias/mutacion-flatmap.txt` (fallo completo de la mutacion)
- `evidencias/fase5-flux.txt` (parte con concatMap y parte con flatMap)

### Commit

`fase7: pruebas automatizadas con StepVerifier`

---

## Fase 8. Documentación y organización de evidencias

**Fecha y hora:** 2026-12-07 22:00 a 22:10 (America/Guayaquil)

### Actividades

1. Se redacto `README.md` con: datos generales, objetivos, requisitos,
   tecnologias, estructura, descripcion de la solucion, comandos, resultados,
   analisis, respuestas a las preguntas, bitacora resumida, evidencias,
   registro de uso de IA, reflexion, preparacion del informe ESPE,
   conclusiones, recomendaciones y referencias.
2. Se redacto `GUIA_CAPTURAS_EVIDENCIAS.md` con 26 capturas ordenadas por fase:
   archivo o comando, que debe verse, que demuestra y texto sugerido.
3. Se agrego `scripts/mvn21.cmd` para ejecutar Maven con el JDK 21 del
   laboratorio y que `mvn -v` muestre la version correcta en las capturas.
4. Se genero `evidencias/estructura-proyecto.txt` con el arbol de archivos.
5. Se ejecuto la verificacion final: `mvn clean test` con 7 pruebas correctas,
   `git status`, `git log --oneline` y un nuevo intento de `git push`.

### Verificacion final

```
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

El arbol del proyecto y el historial de commits se guardaron en
`evidencias/estructura-proyecto.txt` y `evidencias/git-log.txt`.

### Problema con el repositorio remoto

`git push -u origin main` fallo con:

```
remote: Repository not found.
fatal: repository 'https://github.com/Daynarablb/lab22-reactor.git/' not found
```

Posibles causas: el repositorio aun no existe en GitHub, el nombre o el usuario
no coinciden, o la cuenta no tiene permisos. No se forzo el envio ni se
sobrescribio nada. Los commits quedan en el repositorio local y el push debe
repetirse cuando el repositorio exista y la autenticacion este configurada.

### Evidencias generadas

- `README.md`
- `GUIA_CAPTURAS_EVIDENCIAS.md` (eliminada en el cierre de entrega)
- `scripts/mvn21.cmd`
- `evidencias/estructura-proyecto.txt`
- `evidencias/git-log.txt`

### Commit

`fase8: documentacion y organizacion de evidencias`








---

## Correccion final del repositorio y cierre de entrega

**Fecha y hora:** 2026-12-08 21:40 (America/Guayaquil)

### Correccion aplicada

El error `Repository not found` no era de credenciales: la URL tenia el usuario
`Daynarablb`, pero el repositorio correcto esta en `Dayanarablb`. Se corrigio el
remoto y se publico la rama:

```powershell
git remote set-url origin https://github.com/Dayanarablb/lab22-reactor.git
git push -u origin main
```

Resultado: la rama `main` quedo publicada y `git ls-remote origin
refs/heads/main` devuelve el commit final. El repositorio es:
https://github.com/Dayanarablb/lab22-reactor

### Limpieza de la entrega

- Se elimino `GUIA_CAPTURAS_EVIDENCIAS.md` de la entrega final.
- Los comandos de reproduccion y las secciones de codigo quedaron en
  `README.md` y en esta bitacora.
- La carpeta `target/` no se versiona ni se incluye en el ZIP; se genera al
  ejecutar Maven.
- Se actualizaron `README.md`, la estructura del proyecto y el historial de
  commits para reflejar el estado final.

### Verificacion

Se ejecuto `mvn clean test` con 7 pruebas correctas y se probo el proyecto en
una carpeta nueva sin `target/`, con el mismo resultado. El ZIP debe contener
`pom.xml`, `src/`, `evidencias/` y `README.md`, sin `target/` ni `.git/`.
