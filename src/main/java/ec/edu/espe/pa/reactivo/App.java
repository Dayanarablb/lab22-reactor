package ec.edu.espe.pa.reactivo;

import ec.edu.espe.pa.reactivo.flujo.FlujoResumenes;
import ec.edu.espe.pa.reactivo.servicio.ModoSimulacion;
import ec.edu.espe.pa.reactivo.servicio.ServicioIncidencias;
import ec.edu.espe.pa.reactivo.traza.Traza;
import reactor.core.publisher.BaseSubscriber;
import reactor.core.publisher.SignalType;
import reactor.core.scheduler.Schedulers;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Aplicacion de consola del laboratorio (Fase 6).
 *
 * <p><strong>Responsabilidad:</strong> actuar como consumidor del flujo.
 * Recibe por argumento el escenario ({@code EXITO}, {@code ERROR} o
 * {@code CANCELACION}), arma la traza, el servicio y el flujo, y se suscribe
 * con un {@link BaseSubscriber} para reaccionar a cada senal.</p>
 *
 * <p><strong>Por que BaseSubscriber:</strong> permite sobrescribir
 * {@code hookOnNext}, {@code hookOnComplete}, {@code hookOnError},
 * {@code hookOnCancel} y {@code hookFinally}. En la cancelacion, el consumidor
 * deja de solicitar datos llamando a {@code cancel()} desde
 * {@code hookOnNext}.</p>
 *
 * <p><strong>Por que main espera:</strong> los hilos {@code parallel-N} son
 * demonios; si main terminara de inmediato, la JVM se cerraria antes de que
 * lleguen las senales. La espera con {@link CountDownLatch} y tiempo maximo
 * ocurre en el borde del programa, fuera de la canalizacion reactiva.</p>
 *
 * <p><strong>Se relaciona con:</strong> {@link FlujoResumenes} construye el
 * flujo, {@link ServicioIncidencias} simula las consultas y {@link Traza}
 * registra todos los eventos con el mismo formato.</p>
 */
public class App {

    /** Tiempo maximo de espera para que el flujo termine o se cancele. */
    private static final long ESPERA_MAXIMA_SEGUNDOS = 5;

    public static void main(String[] args) throws InterruptedException {
        String escenario = args.length > 0 ? args[0].toUpperCase() : "TODOS";

        switch (escenario) {
            case "EXITO" -> ejecutar("EXITO", ModoSimulacion.NORMAL, false);
            case "ERROR" -> ejecutar("ERROR", ModoSimulacion.FALLO_INC_002, false);
            case "CANCELACION" -> ejecutar("CANCELACION", ModoSimulacion.NORMAL, true);
            default -> System.out.println("Use EXITO, ERROR o CANCELACION");
        }
    }

    /**
     * Ejecuta un escenario completo.
     *
     * @param escenario          nombre que se registra en la traza
     * @param modo               NORMAL o FALLO_INC_002
     * @param cancelarTrasPrimera si es true, el consumidor cancela al recibir
     *                            la primera linea
     */
    static void ejecutar(String escenario, ModoSimulacion modo, boolean cancelarTrasPrimera)
            throws InterruptedException {

        Traza traza = new Traza(escenario, Schedulers.parallel());
        FlujoResumenes flujo = new FlujoResumenes(new ServicioIncidencias(modo, traza), traza);
        CountDownLatch fin = new CountDownLatch(1);

        flujo.resumenes().subscribe(new BaseSubscriber<String>() {

            @Override
            protected void hookOnNext(String linea) {
                // linea tiene el formato "INC-001 - ABIERTA"; los 7 primeros
                // caracteres son el identificador.
                traza.registrar("CONSUMIDOR_RECIBE", linea.substring(0, 7), linea);

                // Si el escenario es CANCELACION, se deja de solicitar datos.
                // cancel() viaja aguas arriba y dispara el doOnCancel del
                // flujo, por eso CANCELACION se registra antes que
                // CONSUMIDOR_CANCELA (ver comentario en hookOnCancel).
                if (cancelarTrasPrimera) {
                    cancel();
                }
            }

            @Override
            protected void hookOnComplete() {
                traza.registrar("CONSUMIDOR_COMPLETA", null);
            }

            @Override
            protected void hookOnError(Throwable e) {
                traza.registrar("CONSUMIDOR_ERROR", null,
                        e.getClass().getSimpleName() + ": " + e.getMessage());
            }

            @Override
            protected void hookOnCancel() {
                // Se ejecuta despues de que el upstream procesa la cancelacion
                // (por eso el evento CANCELACION del doOnCancel aparece antes).
                traza.registrar("CONSUMIDOR_CANCELA", null);
            }

            @Override
            protected void hookFinally(SignalType tipo) {
                // Se ejecuta al completar, al fallar o al cancelar: libera main.
                fin.countDown();
            }
        });

        // Si esta linea aparece de inmediato, subscribe no bloqueo a main.
        traza.registrar("MAIN_LIBRE", null);

        // Espera en el borde del programa, fuera de la canalizacion y con
        // tiempo maximo para que la aplicacion nunca quede trabada.
        if (!fin.await(ESPERA_MAXIMA_SEGUNDOS, TimeUnit.SECONDS)) {
            traza.registrar("TIEMPO_MAXIMO", null);
        }

        if (cancelarTrasPrimera) {
            // Ventana de observacion en main: comprueba que despues de
            // cancelar no llegan mas datos. Es una espera en el borde del
            // programa, no dentro de la canalizacion reactiva.
            TimeUnit.MILLISECONDS.sleep(600);
            traza.registrar("FIN_OBSERVACION", null);
        }
    }
}
