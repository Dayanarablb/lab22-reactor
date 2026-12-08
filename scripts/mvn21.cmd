@echo off
rem ---------------------------------------------------------------------
rem Ejecuta Maven forzando el JDK 21 del laboratorio.
rem
rem Motivo: en este equipo el comando "mvn" del PATH es un lanzador de
rem IntelliJ que fija JAVA_HOME a un JDK 25 interno. Este script usa el
rem Maven real con JAVA_HOME apuntando al JDK 21, para que "mvn -v"
rem muestre Java 21 y las capturas de evidencia sean correctas.
rem
rem Uso (desde la raiz del proyecto):
rem   .\scripts\mvn21.cmd -v
rem   .\scripts\mvn21.cmd clean test
rem   .\scripts\mvn21.cmd -q compile exec:java "-Dexec.args=EXITO"
rem
rem Se puede sobrescribir la ruta del JDK con JAVA_HOME_21 y la de Maven
rem con MAVEN_CMD antes de llamar al script.
rem ---------------------------------------------------------------------

if not defined JAVA_HOME_21 set "JAVA_HOME_21=C:\Program Files\Microsoft\jdk-21.0.13.103-hotspot"

if not exist "%JAVA_HOME_21%\bin\java.exe" (
    echo [ERROR] No se encontro el JDK 21 en "%JAVA_HOME_21%".
    echo Defina JAVA_HOME_21 con la ruta del JDK 21 e intente de nuevo.
    exit /b 1
)

set "JAVA_HOME=%JAVA_HOME_21%"
set "PATH=%JAVA_HOME%\bin;%PATH%"

if not defined MAVEN_CMD set "MAVEN_CMD=C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd"

if not exist "%MAVEN_CMD%" (
    echo [ERROR] No se encontro Maven en "%MAVEN_CMD%".
    echo Defina MAVEN_CMD con la ruta del mvn.cmd de Maven 3.9 o superior.
    exit /b 1
)

call "%MAVEN_CMD%" %*
