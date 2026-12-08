package ec.edu.espe.pa.reactivo.demo;

import ec.edu.espe.pa.reactivo.flujo.FlujoResumenes;
import ec.edu.espe.pa.reactivo.servicio.ModoSimulacion;
import ec.edu.espe.pa.reactivo.servicio.ServicioIncidencias;
import ec.edu.espe.pa.reactivo.traza.Traza;
import reactor.core.scheduler.Schedulers;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Verificacion de la Fase 5: flujo de resumenes con concatMap y map.
 *
 * <p>Se suscribe al flujo en modo NORMAL y muestra, intercaladas, las lineas
 * de la traza y lo que recibe el consumidor. Con {@code concatMap} se espera
 * que cada {@code INICIO_CONSULTA} aparezca despues del {@code DATO_EMITIDO}
 * anterior y que los tiempos crezcan de 200 en 200 ms.</p>
 *
 * <p>La espera final esta en el borde del programa (CountDownLatch), no dentro
 * de la canalizacion reactiva.</p>
 */
public class DemoFase5Flujo {

    public static void main(String[] args) throws InterruptedException {

        Traza traza = new Traza("FASE5-CONCAT", Schedulers.parallel());
        FlujoResumenes flujo = new FlujoResumenes(
                new ServicioIncidencias(ModoSimulacion.NORMAL, traza), traza);

        CountDownLatch fin = new CountDownLatch(1);

        flujo.resumenes()
                .doFinally(senal -> fin.countDown())
                .subscribe(
                        linea -> System.out.println("CONSUMIDOR_RECIBE -> " + linea),
                        error -> System.out.println("CONSUMIDOR_ERROR  -> " + error.getMessage()),
                        () -> System.out.println("CONSUMIDOR_COMPLETA"));

        if (!fin.await(5, TimeUnit.SECONDS)) {
            System.out.println("TIEMPO_MAXIMO: el flujo no termino");
        }
    }
}
