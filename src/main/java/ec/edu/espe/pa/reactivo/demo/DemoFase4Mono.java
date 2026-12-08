package ec.edu.espe.pa.reactivo.demo;

import ec.edu.espe.pa.reactivo.modelo.Incidencia;
import ec.edu.espe.pa.reactivo.servicio.ModoSimulacion;
import ec.edu.espe.pa.reactivo.servicio.ServicioIncidencias;
import ec.edu.espe.pa.reactivo.traza.Traza;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Verificacion de la Fase 4: consulta simulada con Mono.delay.
 *
 * <p>Demuestra tres puntos:</p>
 * <ol>
 *   <li>Definir la consulta sin suscribirse no registra nada ni inicia la
 *       demora.</li>
 *   <li>Al suscribirse, {@code INICIO_CONSULTA} aparece en el hilo de la
 *       suscripcion (main) y el dato llega despues de la demora en un hilo
 *       {@code parallel-N}.</li>
 *   <li>En modo {@code FALLO_INC_002}, la consulta de INC-002 emite el error
 *       {@code IllegalStateException} con el mensaje exigido.</li>
 * </ol>
 *
 * <p>La espera final con {@code CountDownLatch} esta en el borde del programa,
 * fuera de la canalizacion reactiva, para que la JVM no termine antes de que
 * lleguen las senales.</p>
 */
public class DemoFase4Mono {

    public static void main(String[] args) throws InterruptedException {

        System.out.println("=== 1) Definir la consulta NO la ejecuta ===");
        Traza sinSuscripcion = new Traza("FASE4-SIN-SUSCRIPCION", Schedulers.parallel());
        ServicioIncidencias servicioSinSuscripcion =
                new ServicioIncidencias(ModoSimulacion.NORMAL, sinSuscripcion);

        Mono<Incidencia> consulta = servicioSinSuscripcion.consultar("INC-001");
        System.out.println("Mono definido: " + (consulta != null));
        System.out.println("Lineas de traza tras definir: " + sinSuscripcion.lineas().size());

        System.out.println();
        System.out.println("=== 2) Consulta NORMAL de INC-001 ===");
        ejecutar("FASE4-NORMAL", ModoSimulacion.NORMAL, "INC-001");

        System.out.println();
        System.out.println("=== 3) Consulta FALLO_INC_002 de INC-002 ===");
        ejecutar("FASE4-FALLO", ModoSimulacion.FALLO_INC_002, "INC-002");
    }

    private static void ejecutar(String escenario, ModoSimulacion modo, String id)
            throws InterruptedException {

        Traza traza = new Traza(escenario, Schedulers.parallel());
        ServicioIncidencias servicio = new ServicioIncidencias(modo, traza);
        CountDownLatch fin = new CountDownLatch(1);

        servicio.consultar(id)
                .doFinally(senal -> fin.countDown())
                .subscribe(
                        incidencia -> System.out.println("CONSUMIDOR_RECIBE -> " + incidencia.resumen()),
                        error -> System.out.println("CONSUMIDOR_ERROR  -> "
                                + error.getClass().getSimpleName() + ": " + error.getMessage()),
                        () -> System.out.println("CONSUMIDOR_COMPLETA"));

        if (!fin.await(5, TimeUnit.SECONDS)) {
            System.out.println("TIEMPO_MAXIMO: la consulta no termino");
        }
    }
}
