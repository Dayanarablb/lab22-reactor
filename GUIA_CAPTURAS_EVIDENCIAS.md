# Guía ordenada de capturas de evidencia

Esta guía indica **qué capturar, en qué orden, con qué comando y qué texto
explicativo** usar en el informe. Las capturas las toma el estudiante en su
equipo; el repositorio guarda las salidas de texto que respaldan cada captura.

## Reglas para todas las capturas

1. Abrir el proyecto en IntelliJ IDEA con el SDK del proyecto en **Java 21**.
2. Antes de capturar, ejecutar `.\scripts\mvn21.cmd -v` y comprobar que dice
   `Java version: 21.x`. Si no, revisar `JAVA_HOME_21` o el SDK del IDE.
3. En cada captura deben verse: el nombre del proyecto, el archivo o comando,
   la salida y la fecha/hora del sistema (barra de tareas o reloj del IDE).
4. Usar zoom legible (125 % o 150 %), tema claro u oscuro consistente y ventana
   completa. No recortar de forma que se pierda el contexto.
5. No incluir datos personales, tokens ni rutas con información sensible.
6. Guardar con el nombre sugerido, por ejemplo `E01_fase1_entorno.png`, dentro
   de una carpeta local `capturas/` (no se versiona).
7. Si una captura muestra una terminal, preferir la terminal integrada del IDE
   para que se vea el proyecto y el comando juntos.

Comandos de preparación (desde la raíz del proyecto, PowerShell):

```powershell
.\scripts\mvn21.cmd -v
.\scripts\mvn21.cmd clean test
```

## Parte A. Evidencias de texto ya generadas

Estos archivos ya están en `evidencias/` y respaldan las capturas. Se pueden
mostrar en el IDE o abrir con un editor para capturarlos.

| Archivo | Fase | Contenido |
|---|---|---|
| `entorno.txt` | 1 | Versiones de Java, Maven y Reactor |
| `dependency-tree.txt` | 1 | Árbol de dependencias |
| `demostracion.txt` | 2 | Pereza, señales y `take` |
| `fase3-traza.txt` | 3 | Modelo y traza |
| `fase4-mono.txt` | 4 | Consultas `Mono` |
| `fase5-flux.txt` | 5 y 7 | `concatMap` y comparación con `flatMap` |
| `traza-exito.txt` | 6 | Escenario de éxito |
| `traza-error.txt` | 6 | Escenario de error |
| `traza-cancelacion.txt` | 6 | Escenario de cancelación |
| `mvn-test.txt` | 7 | Salida final de las 7 pruebas |
| `mutacion-flatmap.txt` | 7 | Fallo de la mutación |
| `estructura-proyecto.txt` | 8 | Árbol del proyecto |
| `git-log.txt` | 8 | Historial de commits |
| `bitacora.md` | 1-8 | Registro del proceso |

## Parte B. Capturas en orden

### E01 - Entorno del laboratorio (Fase 1)

- **Archivo/comando:** terminal del proyecto.
- **Comando:**

  ```powershell
  .\scripts\mvn21.cmd -v
  java -version
  ```

- **Debe verse:** Apache Maven 3.9.16, `Java version: 21.0.13.1`, vendor
  Microsoft, sistema Windows, y el nombre del proyecto en el prompt o en la
  barra del IDE.
- **Qué demuestra:** que el proyecto se ejecuta con Java 21 y Maven 3.9+.
- **Texto sugerido:** "Entorno verificado: Java 21 de Microsoft y Maven 3.9.16.
  El script `mvn21.cmd` fuerza el JDK 21 porque el lanzador global de Maven
  apuntaba a otro JDK."

### E02 - `pom.xml` con BOM y dependencias (Fase 1)

- **Archivo:** `pom.xml`.
- **Debe verse:** `maven.compiler.release` 21, `reactor-bom` 2025.0.9,
  `reactor-core`, `reactor-test`, JUnit 5.11.4 y los plugins.
- **Qué demuestra:** configuración reproducible y versiones alineadas.
- **Texto sugerido:** "El BOM alinea reactor-core y reactor-test; el compilador
  apunta a Java 21 y Surefire ejecuta JUnit 5."

### E03 - Árbol de dependencias (Fase 1)

- **Comando:**

  ```powershell
  .\scripts\mvn21.cmd dependency:tree "-Dincludes=io.projectreactor"
  ```

- **Debe verse:** `reactor-core:3.8.9` y `reactor-test:3.8.9`.
- **Qué demuestra:** que las versiones usadas son las del BOM.
- **Texto sugerido:** "Reactor 3.8.9, alineado por el BOM 2025.0.9."

### E04 - Primera prueba en verde (Fase 1)

- **Archivo:** `src/test/java/ec/edu/espe/pa/reactivo/ReactorDisponibleTest.java`.
- **Comando:**

  ```powershell
  .\scripts\mvn21.cmd -Dtest=ReactorDisponibleTest test
  ```

- **Debe verse:** `Tests run: 1, Failures: 0, Errors: 0` y `BUILD SUCCESS`.
- **Qué demuestra:** que Reactor está disponible en el classpath.
- **Texto sugerido:** "Prueba de humo: `Mono.just` emite el valor esperado."

### E05 - Código de la demostración (Fase 2)

- **Archivo:** `src/main/java/ec/edu/espe/pa/reactivo/Demostracion.java`.
- **Debe verse:** los bloques A (sin suscripción), B (suscripción) y C
  (`take` y `doOnCancel`).
- **Qué demuestra:** pereza, señales y cancelación aguas arriba.
- **Texto sugerido:** "Construir el flujo no ejecuta nada; la suscripción
  dispara el trabajo y `take` cancela el origen."

### E06 - Salida de la demostración (Fase 2)

- **Comando:**

  ```powershell
  .\scripts\mvn21.cmd -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.Demostracion'
  ```

- **Debe verse:** el bloque A sin líneas de ejecución, el bloque B con
  `onNext`/`onComplete`, y el bloque C con la diferencia entre `take(1)` /
  `take(3)` y `take(4)`.
- **Qué demuestra:** el comportamiento real de las señales.
- **Texto sugerido:** "La salida confirma la pereza y que la cancelación viaja
  al origen; `take(4)` no cancela porque el origen termina antes."

### E07 - Modelo de incidencias (Fase 3)

- **Archivos:** `src/main/java/ec/edu/espe/pa/reactivo/modelo/Incidencia.java`
  y `EstadoIncidencia.java`.
- **Debe verse:** el `record`, la validación y `resumen()`.
- **Qué demuestra:** modelo inmutable y formato de salida.
- **Texto sugerido:** "El record valida sus campos y produce el resumen
  `INC-001 - ABIERTA`."

### E08 - Clase de traza (Fase 3)

- **Archivo:** `src/main/java/ec/edu/espe/pa/reactivo/traza/Traza.java`.
- **Debe verse:** el formato de columnas, la lista concurrente y el uso del
  reloj del `Scheduler`.
- **Qué demuestra:** evidencia uniforme con tiempo y nombre de hilo.
- **Texto sugerido:** "La traza usa el reloj del scheduler para funcionar
  también con tiempo virtual."

### E09 - Salida de la traza (Fase 3)

- **Comando:**

  ```powershell
  .\scripts\mvn21.cmd -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.demo.DemoFase3Traza'
  ```

- **Debe verse:** eventos con `t=` y `hilo=`; el cambio de `main` a
  `parallel-N`.
- **Qué demuestra:** que la traza registra tiempos y hilos.
- **Texto sugerido:** "El formato permite leer el orden y el hilo de cada
  evento."

### E10 - Servicio de consultas (Fase 4)

- **Archivo:** `src/main/java/ec/edu/espe/pa/reactivo/servicio/ServicioIncidencias.java`.
- **Debe verse:** `DEMORA`, `ID_QUE_FALLA`, `consultar()` con `Mono.delay` y
  `flatMap`, `buscar()` con el error de INC-002.
- **Qué demuestra:** consulta asíncrona no bloqueante y error controlado.
- **Texto sugerido:** "La consulta se define sin suscribirse; el error de
  INC-002 se lanza dentro del `Mono`."

### E11 - Salida de las consultas `Mono` (Fase 4)

- **Comando:**

  ```powershell
  .\scripts\mvn21.cmd -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.demo.DemoFase4Mono'
  ```

- **Debe verse:** consultas exitosas con ~200 ms, el error de INC-002 y la
  prueba de que definir sin suscribirse no registra eventos.
- **Qué demuestra:** la demora se cumple y el error se propaga.
- **Texto sugerido:** "Cada consulta tarda 200 ms; INC-002 falla con el mensaje
  exacto."

### E12 - Flujo con `concatMap` (Fase 5)

- **Archivo:** `src/main/java/ec/edu/espe/pa/reactivo/flujo/FlujoResumenes.java`.
- **Debe verse:** `Flux.fromIterable`, `concatMap`, `map` y los cinco `doOn*`.
- **Qué demuestra:** el orden se garantiza con `concatMap`.
- **Texto sugerido:** "`concatMap` espera cada consulta antes de iniciar la
  siguiente."

### E13 - Salida del flujo con `concatMap` (Fase 5)

- **Comando:**

  ```powershell
  .\scripts\mvn21.cmd -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.demo.DemoFase5Flujo'
  ```

- **Debe verse:** los tres datos en orden y con ~200 ms entre ellos.
- **Qué demuestra:** orden y secuencialidad.
- **Texto sugerido:** "Los resúmenes llegan en el orden de los IDs."

### E14 - Comparación `concatMap` frente a `flatMap` (Fases 5 y 7)

- **Archivo:** `evidencias/fase5-flux.txt` (contiene la parte con `concatMap`
  y la parte con la mutación `flatMap`).
- **Debe verse:** en la parte `concatMap`, inicios separados; en la parte
  `flatMap`, los tres `INICIO_CONSULTA` casi al mismo tiempo.
- **Qué demuestra:** que el orden no lo da la demora sino el operador.
- **Texto sugerido:** "Con `flatMap` las consultas arrancan juntas; con
  `concatMap` se ejecutan una tras otra."

### E15 - Hooks del consumidor (Fase 6)

- **Archivo:** `src/main/java/ec/edu/espe/pa/reactivo/App.java`.
- **Debe verse:** `hookOnNext`, `hookOnError`, `hookOnComplete`, `hookOnCancel`,
  `hookFinally`, el `CountDownLatch` y el `switch` de escenarios.
- **Qué demuestra:** observación de todas las señales sin `block()`.
- **Texto sugerido:** "El consumidor registra datos, error, completación y
  cancelación; `main` espera con un latch, no con `block`."

### E16 - Escenario de éxito (Fase 6)

- **Comando visible antes de capturar:**

  ```powershell
  .\scripts\mvn21.cmd -q compile exec:java '-Dexec.args=EXITO'
  ```

- **Debe verse:** 13 líneas con INC-001, INC-002, INC-003, `FINALIZACION` y
  `CONSUMIDOR_COMPLETA`; `MAIN_LIBRE` antes de los datos.
- **Qué demuestra:** orden, no bloqueo y completación normal.
- **Texto sugerido:** "El hilo principal queda libre y los tres resúmenes
  llegan en orden."

### E17 - Escenario de error (Fase 6)

- **Comando visible antes de capturar:**

  ```powershell
  .\scripts\mvn21.cmd -q compile exec:java '-Dexec.args=ERROR'
  ```

- **Debe verse:** INC-001, inicio de INC-002, `ERROR` con
  `IllegalStateException: Consulta fallida: INC-002`, y ninguna línea de
  INC-003.
- **Qué demuestra:** el error es terminal y detiene la secuencia.
- **Texto sugerido:** "El error de INC-002 impide la consulta de INC-003."

### E18 - Escenario de cancelación (Fase 6)

- **Comando visible antes de capturar:**

  ```powershell
  .\scripts\mvn21.cmd -q compile exec:java '-Dexec.args=CANCELACION'
  ```

- **Debe verse:** INC-001, `CANCELACION` antes de `CONSUMIDOR_CANCELA`,
  `FIN_OBSERVACION` después de ~600 ms y ninguna línea de INC-002.
- **Qué demuestra:** la cancelación llega al origen y no se inicia la siguiente
  consulta.
- **Texto sugerido:** "La cancelación sube al upstream y evita la consulta de
  INC-002; no hay `onComplete`."

### E19 - Código de las pruebas (Fase 7)

- **Archivos:** `FlujoResumenesTest.java` y `ServicioIncidenciasTest.java`.
- **Debe verse:** `StepVerifier.withVirtualTime`, `expectNoEvent`,
  `thenAwait`, `expectErrorSatisfies`, `thenCancel` y `PublisherProbe`.
- **Qué demuestra:** pruebas deterministas y verificación de la cancelación en
  la fuente.
- **Texto sugerido:** "Las pruebas usan tiempo virtual y verifican orden,
  error, pereza y cancelación."

### E20 - Siete pruebas en verde (Fase 7)

- **Comando:**

  ```powershell
  .\scripts\mvn21.cmd clean test
  ```

- **Debe verse:** 3 + 1 + 3 pruebas y `Tests run: 7, Failures: 0, Errors: 0,
  Skipped: 0`, `BUILD SUCCESS`.
- **Qué demuestra:** la implementación cumple los siete comportamientos.
- **Texto sugerido:** "Las siete pruebas pasan con la implementación final."

### E21 - Mutación con `flatMap` (Fase 7)

- **Archivo:** `evidencias/mutacion-flatmap.txt` y la línea de
  `FlujoResumenes.java` que muestra `concatMap`.
- **Debe verse:** el encabezado de la mutación, los tres fallos y
  `BUILD FAILURE`.
- **Qué demuestra:** las pruebas detectan un cambio real de comportamiento.
- **Texto sugerido:** "Al cambiar `concatMap` por `flatMap` fallan tres
  pruebas: orden, error y cancelación."

### E22 - Restauración y verificación final (Fase 7)

- **Comando:**

  ```powershell
  .\scripts\mvn21.cmd clean test
  ```

- **Debe verse:** nuevamente `Tests run: 7` y `BUILD SUCCESS`.
- **Qué demuestra:** la mutación se revirtió y el proyecto quedó correcto.
- **Texto sugerido:** "Restaurado `concatMap`, las siete pruebas vuelven a
  pasar."

### E23 - Estructura del proyecto (Fase 8)

- **Archivo:** `README.md` o árbol del IDE.
- **Comando opcional:**

  ```powershell
  Get-ChildItem -Recurse -File src, scripts, evidencias, pom.xml, README.md, GUIA_CAPTURAS_EVIDENCIAS.md |
    ForEach-Object { $_.FullName.Replace((Get-Location).Path + '\', '') }
  ```

- **Debe verse:** `src/main`, `src/test`, `scripts`, `evidencias`, `pom.xml`,
  `README.md` y la guía.
- **Qué demuestra:** organización del entregable.
- **Texto sugerido:** "El proyecto separa código, pruebas, evidencias y
  documentación."

### E24 - Documentación (Fase 8)

- **Archivo:** `README.md`, secciones 1, 8 y 14.
- **Debe verse:** datos generales, resultados y registro de uso de IA.
- **Qué demuestra:** el informe se apoya en documentación reproducible.
- **Texto sugerido:** "El README resume objetivos, comandos, resultados,
  análisis y uso de IA."

### E25 - Historial de commits (Fase 8)

- **Comando:**

  ```powershell
  git log --oneline --decorate
  ```

- **Debe verse:** al menos los ocho commits de fase, en orden, con sus
  mensajes.
- **Qué demuestra:** el avance se registró fase por fase.
- **Texto sugerido:** "Cada fase tiene su commit; el historial permite
  reconstruir el proceso."

### E26 - Repositorio remoto (Fase 8, si el push está resuelto)

- **Archivo/página:** repositorio en GitHub.
- **Comando previo:**

  ```powershell
  git remote -v
  git push -u origin main
  ```

- **Debe verse:** el repositorio con los archivos y el historial, y el remoto
  `origin` apuntando a `https://github.com/Daynarablb/lab22-reactor.git`.
- **Qué demuestra:** el entregable está publicado.
- **Texto sugerido:** "El proyecto y su historial están publicados en el
  repositorio del laboratorio."
- **Nota:** si GitHub responde `Repository not found`, crear el repositorio,
  verificar el nombre y autenticarse con GitHub Desktop, Git Credential Manager
  o un token. Este paso quedó pendiente al cerrar la documentación.

## Orden final recomendado para el informe

1. E01-E04 (entorno y configuración).
2. E05-E06 (pereza y señales).
3. E07-E09 (modelo y traza).
4. E10-E11 (consultas `Mono`).
5. E12-E14 (flujo y comparación de operadores).
6. E15-E18 (escenarios).
7. E19-E22 (pruebas y mutación).
8. E23-E26 (documentación, Git y repositorio).

Cada captura debe ir acompañada por una frase que indique **qué se ve** y **qué
demuestra**; no basta con pegar la imagen.
