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
