package ec.edu.espe.pa.reactivo.demo;

import ec.edu.espe.pa.reactivo.modelo.EstadoIncidencia;
import ec.edu.espe.pa.reactivo.modelo.Incidencia;
import ec.edu.espe.pa.reactivo.traza.Traza;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Verificacion de la Fase 3 (modelo y traza).
 *
 * <p>Este ejecutable de apoyo comprueba, antes de usar la traza en el servicio
 * y en el flujo, que:</p>
 * <ul>
 *   <li>{@code Incidencia.resumen()} produce {@code INC-002 - EN_PROCESO};</li>
 *   <li>el record rechaza id y estado nulos;</li>
 *   <li>dos eventos de la traza tienen las mismas columnas y el tiempo
 *       relativo no disminuye.</li>
 * </ul>
 *
 * <p>La guia pide un main temporal; se conserva como clase de demostracion
 * para que la evidencia sea reproducible con Maven.</p>
 */
public class DemoFase3Traza {

    public static void main(String[] args) throws InterruptedException {

        // 1) El resumen del modelo debe respetar el formato ID - ESTADO.
        Incidencia incidencia = new Incidencia("INC-002", EstadoIncidencia.EN_PROCESO);
        String esperado = "INC-002 - EN_PROCESO";
        if (!esperado.equals(incidencia.resumen())) {
            throw new IllegalStateException("Resumen incorrecto: " + incidencia.resumen());
        }
        System.out.println("resumen() -> " + incidencia.resumen());

        // 2) Las invariantes del record deben impedir datos incompletos.
        try {
            new Incidencia(null, EstadoIncidencia.ABIERTA);
            throw new IllegalStateException("Se esperaba NullPointerException para id nulo");
        } catch (NullPointerException e) {
            System.out.println("id nulo rechazado: " + e.getMessage());
        }
        try {
            new Incidencia("INC-001", null);
            throw new IllegalStateException("Se esperaba NullPointerException para estado nulo");
        } catch (NullPointerException e) {
            System.out.println("estado nulo rechazado: " + e.getMessage());
        }

        // 3) Dos registros separados por una demora reactiva de 10 ms.
        Traza traza = new Traza("PRUEBA", Schedulers.parallel());
        traza.registrar("SUSCRIPCION", null);

        CountDownLatch fin = new CountDownLatch(1);
        Mono.delay(Duration.ofMillis(10))
                .doOnNext(tick -> traza.registrar("DATO_EMITIDO", "INC-001", "INC-001 - ABIERTA"))
                .doFinally(senal -> fin.countDown())
                .subscribe();
        if (!fin.await(2, TimeUnit.SECONDS)) {
            throw new IllegalStateException("La verificacion de la traza no termino");
        }

        List<String> lineas = traza.lineas();

        // 4) Todas las lineas deben tener las mismas columnas.
        for (String linea : lineas) {
            boolean completa = linea.contains("escenario=")
                    && linea.contains("evento=")
                    && linea.contains("id=")
                    && linea.contains("t=")
                    && linea.contains("hilo=");
            if (!completa) {
                throw new IllegalStateException("Linea incompleta: " + linea);
            }
        }

        // 5) El tiempo relativo no debe disminuir.
        long anterior = -1;
        for (String linea : lineas) {
            long t = extraerTiempo(linea);
            if (t < anterior) {
                throw new IllegalStateException("El tiempo disminuyo: " + linea);
            }
            anterior = t;
        }

        System.out.println("Verificacion Fase 3 correcta: columnas completas y t no disminuye.");
    }

    /** Extrae el valor numerico que aparece entre "t=" y " ms". */
    private static long extraerTiempo(String linea) {
        int desde = linea.indexOf("t=") + 2;
        int hasta = linea.indexOf(" ms", desde);
        return Long.parseLong(linea.substring(desde, hasta).trim());
    }
}
