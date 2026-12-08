package ec.edu.espe.pa.reactivo.servicio;

import ec.edu.espe.pa.reactivo.modelo.EstadoIncidencia;
import ec.edu.espe.pa.reactivo.modelo.Incidencia;
import ec.edu.espe.pa.reactivo.traza.Traza;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Servicio simulado de consulta de incidencias (Fase 4).
 *
 * <p><strong>Responsabilidad:</strong> devolver un {@code Mono<Incidencia>}
 * por identificador, con una demora no bloqueante de 200 ms que empieza en el
 * momento de la suscripcion.</p>
 *
 * <p><strong>Problema que resuelve:</strong> simula la latencia de un servicio
 * externo sin dormir el hilo. {@code Mono.delay} programa un aviso y libera el
 * hilo; cuando el aviso llega (en un hilo {@code parallel-N}), recien entonces
 * se busca la incidencia y se emite. No se usa {@code Thread.sleep()},
 * {@code block()} ni ninguna llamada bloqueante dentro de la canalizacion.</p>
 *
 * <p><strong>Perezosidad:</strong> {@link #consultar(String)} solo construye el
 * Mono. La demora y la busqueda ocurren al suscribirse, no al invocar el
 * metodo. El servicio nunca se suscribe por su cuenta: la suscripcion es
 * responsabilidad del consumidor (App o una prueba).</p>
 *
 * <p><strong>Se relaciona con:</strong> usa {@link Traza} para registrar
 * {@code INICIO_CONSULTA}; {@code FlujoResumenes} lo invoca dentro de un
 * {@code concatMap}; {@code App} y las pruebas se suscriben al flujo final.</p>
 */
public class ServicioIncidencias {

    /** Demora simulada de cada consulta, contada desde la suscripcion. */
    public static final Duration DEMORA = Duration.ofMillis(200);

    /** Identificador que falla cuando el modo es FALLO_INC_002. */
    public static final String ID_QUE_FALLA = "INC-002";

    /**
     * Datos sinteticos inmutables. Se consultan siempre las mismas tres
     * incidencias; no hay base de datos ni servicio externo.
     */
    private static final Map<String, Incidencia> DATOS = Map.of(
            "INC-001", new Incidencia("INC-001", EstadoIncidencia.ABIERTA),
            "INC-002", new Incidencia("INC-002", EstadoIncidencia.EN_PROCESO),
            "INC-003", new Incidencia("INC-003", EstadoIncidencia.CERRADA));

    private final ModoSimulacion modo;
    private final Traza traza;

    public ServicioIncidencias(ModoSimulacion modo, Traza traza) {
        this.modo = Objects.requireNonNull(modo, "El modo es obligatorio");
        this.traza = Objects.requireNonNull(traza, "La traza es obligatoria");
    }

    /**
     * Devuelve la consulta simulada de una incidencia, SIN suscribirse.
     *
     * <p>Cadena reactiva:</p>
     * <ol>
     *   <li>{@code Mono.delay(DEMORA)}: espera no bloqueante de 200 ms. Es
     *       perezoso: el conteo inicia al suscribirse.</li>
     *   <li>{@code flatMap(t -> buscar(id))}: cuando termina la espera se
     *       construye y suscribe el Mono de la busqueda. La busqueda se hace
     *       dentro de flatMap para que no se ejecute antes de la demora.</li>
     *   <li>{@code doOnSubscribe(...)}: observa la suscripcion y registra
     *       {@code INICIO_CONSULTA}. No altera la senal.</li>
     * </ol>
     *
     * @param id identificador solicitado
     * @return Mono que emite la incidencia o un error, sin suscribirse
     */
    public Mono<Incidencia> consultar(String id) {
        Objects.requireNonNull(id, "El id es obligatorio");

        return Mono.delay(DEMORA)                       // a) espera no bloqueante
                .flatMap(tick -> buscar(id))            // b) buscar despues de la espera
                .doOnSubscribe(s -> traza.registrar("INICIO_CONSULTA", id)); // c) traza
    }

    /**
     * Resuelve la incidencia segun el modo y el identificador.
     *
     * <p>Los errores se devuelven como senales con {@code Mono.error(...)};
     * nunca se lanzan con {@code throw}, porque un error debe viajar por la
     * canalizacion reactiva y no interrumpir la llamada al metodo.</p>
     */
    private Mono<Incidencia> buscar(String id) {
        // Caso 1: modo de fallo y el id es INC-002.
        if (modo == ModoSimulacion.FALLO_INC_002 && ID_QUE_FALLA.equals(id)) {
            return Mono.error(new IllegalStateException("Consulta fallida: " + id));
        }

        // Caso 2: el id existe en los datos sinteticos.
        Incidencia incidencia = DATOS.get(id);
        if (incidencia != null) {
            return Mono.just(incidencia);
        }

        // Caso 3: el id no existe.
        return Mono.error(new NoSuchElementException("Incidencia no encontrada: " + id));
    }
}
