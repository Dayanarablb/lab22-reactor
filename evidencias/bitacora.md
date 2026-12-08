# Bitacora de desarrollo - Laboratorio 2.2 Project Reactor

## Datos generales

- **Asignatura:** Programacion Avanzada (NRC 32808)
- **Practica:** Laboratorio 2.2 - Flujos asincronos con Project Reactor
- **Estudiante:** Dayana Bautista
- **Repositorio:** https://github.com/Daynarablb/lab22-reactor.git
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

