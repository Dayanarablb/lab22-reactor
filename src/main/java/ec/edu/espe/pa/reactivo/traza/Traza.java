package ec.edu.espe.pa.reactivo.traza;

import reactor.core.scheduler.Scheduler;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

/**
 * Registro de eventos de una ejecucion reactiva.
 *
 * <p><strong>Responsabilidad:</strong> dar a cada evento el mismo formato de
 * columnas (escenario, evento, identificador, tiempo relativo e hilo),
 * almacenarlo de forma segura entre hilos y mostrarlo por consola.</p>
 *
 * <p><strong>Problema que resuelve:</strong> las senales reactivas pueden llegar
 * en hilos distintos ({@code main} para la suscripcion, {@code parallel-N}
 * para {@code Mono.delay}). Un {@code ArrayList} compartido se corrompe o
 * pierde lineas en ese contexto; por eso se usa
 * {@link CopyOnWriteArrayList}, pensada para lecturas concurrentes.</p>
 *
 * <p><strong>Reloj:</strong> no se usa {@code System.currentTimeMillis()}.
 * El reloj es un {@link Scheduler} de Reactor. En {@code App} es
 * {@code Schedulers.parallel()} (tiempo real); en las pruebas con
 * {@code StepVerifier.withVirtualTime} Reactor reemplaza ese scheduler por uno
 * virtual, de modo que los tiempos de la traza avanzan con {@code thenAwait}
 * sin esperar de verdad.</p>
 *
 * <p><strong>Se relaciona con:</strong> {@code ServicioIncidencias} registra
 * {@code INICIO_CONSULTA}; {@code FlujoResumenes} registra las senales del
 * flujo; {@code App} registra los eventos del consumidor. Gracias a este
 * formato comun, las tres trazas del laboratorio se pueden comparar.</p>
 */
public final class Traza {

    /** Nombre del escenario: EXITO, ERROR, CANCELACION, SERVICIO, etc. */
    private final String escenario;

    /** Reloj de Reactor: real en la App, virtual en las pruebas. */
    private final Scheduler reloj;

    /** Instante inicial en milisegundos, tomado del reloj indicado. */
    private final long inicio;

    /** Lista segura entre hilos: las senales pueden llegar en paralelo-N. */
    private final List<String> lineas = new CopyOnWriteArrayList<>();

    /**
     * @param escenario nombre que aparecera en cada linea
     * @param reloj     scheduler usado para medir el tiempo relativo
     */
    public Traza(String escenario, Scheduler reloj) {
        this.escenario = Objects.requireNonNull(escenario, "El escenario es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
        this.inicio = reloj.now(TimeUnit.MILLISECONDS);
    }

    /** Registra un evento sin identificador ni detalle. */
    public void registrar(String evento, String id) {
        registrar(evento, id, null);
    }

    /**
     * Registra un evento y lo imprime.
     *
     * <p>Formato de cada linea:</p>
     * <pre>
     * escenario=EXITO | evento=DATO_EMITIDO | id=INC-001 | t= 205 ms | hilo=parallel-1 | detalle=INC-001 - ABIERTA
     * </pre>
     *
     * <p>El tiempo {@code t} es relativo al momento en que se creo la traza y
     * se obtiene del reloj de Reactor, nunca del reloj del sistema.</p>
     *
     * @param evento  nombre de la senal o del evento del consumidor
     * @param id      identificador de la incidencia, o {@code null} si no aplica
     * @param detalle informacion adicional opcional
     */
    public void registrar(String evento, String id, String detalle) {
        Objects.requireNonNull(evento, "El evento es obligatorio");

        // 1) Tiempo relativo medido con el reloj de Reactor.
        long transcurrido = reloj.now(TimeUnit.MILLISECONDS) - inicio;

        // 2) Hilo actual: main, parallel-N, etc. El plugin exec:java ejecuta
        //    main en un hilo cuyo nombre es "clase.main()"; se normaliza a
        //    "main" para que la traza sea legible y comparable.
        String hilo = Thread.currentThread().getName();
        if (hilo.endsWith(".main()")) {
            hilo = "main";
        }

        // 3) Si no hay identificador se escribe un guion; las columnas se
        //    mantienen alineadas con anchos fijos.
        String idTexto = (id == null || id.isBlank()) ? "-" : id;

        StringBuilder linea = new StringBuilder(String.format(
                "escenario=%s | evento=%-20s | id=%-8s | t=%4d ms | hilo=%s",
                escenario, evento, idTexto, transcurrido, hilo));

        if (detalle != null && !detalle.isBlank()) {
            linea.append(" | detalle=").append(detalle);
        }

        // 4) Se guarda y se muestra. CopyOnWriteArrayList evita perder lineas
        //    cuando varios hilos registran a la vez.
        String texto = linea.toString();
        lineas.add(texto);
        System.out.println(texto);
    }

    /** Devuelve una copia inmutable de las lineas registradas hasta ahora. */
    public List<String> lineas() {
        return List.copyOf(lineas);
    }
}
