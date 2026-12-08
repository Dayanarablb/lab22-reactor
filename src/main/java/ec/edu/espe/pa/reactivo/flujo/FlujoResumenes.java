package ec.edu.espe.pa.reactivo.flujo;

import ec.edu.espe.pa.reactivo.modelo.Incidencia;
import ec.edu.espe.pa.reactivo.servicio.ServicioIncidencias;
import ec.edu.espe.pa.reactivo.traza.Traza;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Objects;

/**
 * Flujo de resumenes de incidencias (Fase 5).
 *
 * <p><strong>Responsabilidad:</strong> construir un {@code Flux<String>} que
 * consulta las tres incidencias en orden, una por una, y emite una linea
 * {@code ID - ESTADO} por cada una. El flujo se devuelve SIN suscribirse.</p>
 *
 * <p><strong>Problema que resuelve:</strong> unir varias consultas
 * asincronas sin mezclarlas. {@code concatMap} convierte cada identificador
 * en un publicador interno (el Mono de la consulta) y se suscribe a ellos de
 * uno en uno: el siguiente empieza solo cuando termina el anterior. Por eso el
 * orden de salida es el mismo que el de entrada y los tiempos crecen de 200 en
 * 200 ms.</p>
 *
 * <p><strong>Operadores usados:</strong></p>
 * <ul>
 *   <li>{@code Flux.fromIterable(IDS)}: fuente de los tres identificadores.</li>
 *   <li>{@code concatMap(servicio::consultar)}: consultas secuenciales y en
 *       orden.</li>
 *   <li>{@code map(Incidencia::resumen)}: transforma el modelo en la linea de
 *       texto.</li>
 *   <li>{@code doOnSubscribe}, {@code doOnNext}, {@code doOnComplete},
 *       {@code doOnError}, {@code doOnCancel}: observan las senales sin
 *       modificarlas. Estan al final de la cadena, dentro del metodo, para
 *       quedar aguas arriba del consumidor y poder ver su cancelacion.</li>
 * </ul>
 *
 * <p><strong>Se relaciona con:</strong> recibe un {@link ServicioIncidencias}
 * y una {@link Traza}; {@code App} y las pruebas son los consumidores que
 * deciden cuando suscribirse, cuantos datos pedir y cuando cancelar.</p>
 */
public class FlujoResumenes {

    /** Identificadores en el orden obligatorio del laboratorio. */
    public static final List<String> IDS = List.of("INC-001", "INC-002", "INC-003");

    private final ServicioIncidencias servicio;
    private final Traza traza;

    public FlujoResumenes(ServicioIncidencias servicio, Traza traza) {
        this.servicio = Objects.requireNonNull(servicio, "El servicio es obligatorio");
        this.traza = Objects.requireNonNull(traza, "La traza es obligatoria");
    }

    /**
     * Construye el flujo de resumenes.
     *
     * <p>No se suscribe: solo describe la canalizacion. Cada suscripcion
     * vuelve a ejecutar las tres consultas (un Flux es reutilizable y
     * perezoso).</p>
     *
     * @return Flux que emite INC-001 - ABIERTA, INC-002 - EN_PROCESO e
     *         INC-003 - CERRADA, en ese orden, o termina con el error de la
     *         consulta que falle
     */
    public Flux<String> resumenes() {
        return Flux.fromIterable(IDS)                       // 1) fuente de ids
                .concatMap(servicio::consultar)             // 2) una consulta a la vez, en orden
                .map(Incidencia::resumen)                   // 3) modelo -> "ID - ESTADO"
                // 4) Se observa la suscripcion (no hay id asociado).
                .doOnSubscribe(s -> traza.registrar("SUSCRIPCION", null))
                // 5) Cada linea que pasa se registra con su id y como detalle.
                .doOnNext(linea -> traza.registrar("DATO_EMITIDO", idDe(linea), linea))
                // 6) Finalizacion normal: llega despues del ultimo dato.
                .doOnComplete(() -> traza.registrar("FINALIZACION", null))
                // 7) Error: se registra el tipo y el mensaje. Esta senal es
                //    terminal y excluyente con onComplete.
                .doOnError(e -> traza.registrar("ERROR", null,
                        e.getClass().getSimpleName() + ": " + e.getMessage()))
                // 8) Cancelacion: viaja del consumidor hacia la fuente. Al
                //    estar dentro del metodo queda aguas arriba del consumidor.
                .doOnCancel(() -> traza.registrar("CANCELACION", null));
    }

    /**
     * Extrae el identificador de una linea con formato {@code INC-001 - ABIERTA}.
     * El separador es exactamente espacio-guion-espacio.
     */
    private static String idDe(String linea) {
        return linea.substring(0, linea.indexOf(" - "));
    }
}
