package ec.edu.espe.pa.reactivo;

import ec.edu.espe.pa.reactivo.flujo.FlujoResumenes;
import ec.edu.espe.pa.reactivo.servicio.ModoSimulacion;
import ec.edu.espe.pa.reactivo.servicio.ServicioIncidencias;
import ec.edu.espe.pa.reactivo.traza.Traza;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;
import reactor.test.publisher.PublisherProbe;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del flujo completo de resumenes (Fase 7).
 *
 * <p>Las tres pruebas usan {@code StepVerifier.withVirtualTime}: el reloj de
 * Reactor se reemplaza por uno simulado y {@code thenAwait} lo adelanta sin
 * esperar de verdad. Por eso las pruebas terminan en milisegundos y son
 * deterministas.</p>
 *
 * <p>El flujo se construye <strong>dentro del proveedor</strong> de
 * {@code withVirtualTime}. Asi {@code Mono.delay} y la {@link Traza} usan el
 * reloj virtual. Si se construyera fuera, usarian el reloj real y la prueba
 * fallaria por tiempo o se quedaria esperando.</p>
 *
 * <p>Todas las verificaciones terminan con {@code verify(TIEMPO_MAXIMO)} para
 * que una prueba defectuosa falle en lugar de quedar trabada.</p>
 */
class FlujoResumenesTest {

    private static final Duration DEMORA = ServicioIncidencias.DEMORA;      // 200 ms
    private static final Duration CASI_DEMORA = DEMORA.minusMillis(1);      // 199 ms
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(2);    // detecta pruebas trabadas

    /**
     * Crea el flujo DENTRO del proveedor de withVirtualTime. La traza se
     * expone con una referencia atomica para poder revisarla despues.
     */
    private static Flux<String> crearFlujo(ModoSimulacion modo, String escenario,
                                           AtomicReference<Traza> trazaCreada) {
        Traza traza = new Traza(escenario, Schedulers.parallel());
        trazaCreada.set(traza);
        return new FlujoResumenes(new ServicioIncidencias(modo, traza), traza).resumenes();
    }

    /**
     * Exito: las tres lineas en orden y finalizacion normal.
     * Se verifica que no haya eventos antes de cada demora de 200 ms.
     */
    @Test
    void exitoEmiteLasTresLineasEnOrdenYCompleta() {
        AtomicReference<Traza> traza = new AtomicReference<>();

        StepVerifier.withVirtualTime(() -> crearFlujo(ModoSimulacion.NORMAL, "EXITO", traza))
                .expectSubscription()                       // consume onSubscribe
                .expectNoEvent(CASI_DEMORA)                 // nada antes de 200 ms
                .thenAwait(Duration.ofMillis(1))            // completa los 200 ms
                .expectNext("INC-001 - ABIERTA")
                .expectNoEvent(CASI_DEMORA)                 // INC-002 empieza cuando termino INC-001
                .thenAwait(Duration.ofMillis(1))
                .expectNext("INC-002 - EN_PROCESO")
                .expectNoEvent(CASI_DEMORA)
                .thenAwait(Duration.ofMillis(1))
                .expectNext("INC-003 - CERRADA")
                .expectComplete()
                .verify(TIEMPO_MAXIMO);

        assertEquals(3, traza.get().lineas().stream()
                .filter(l -> l.contains("DATO_EMITIDO"))
                .count());
    }

    /**
     * Error: INC-001 se emite, INC-002 falla con IllegalStateException y el
     * mensaje exacto, y no se emite INC-003 porque onError es terminal.
     */
    @Test
    void errorEnInc002SePropagaYNoSeEmiteInc003() {
        AtomicReference<Traza> traza = new AtomicReference<>();

        StepVerifier.withVirtualTime(() ->
                        crearFlujo(ModoSimulacion.FALLO_INC_002, "ERROR", traza))
                .expectSubscription()
                .expectNoEvent(CASI_DEMORA)
                .thenAwait(Duration.ofMillis(1))
                .expectNext("INC-001 - ABIERTA")
                .expectNoEvent(CASI_DEMORA)                 // segunda consulta en curso
                .thenAwait(Duration.ofMillis(1))
                .expectErrorSatisfies(e -> {
                    assertInstanceOf(IllegalStateException.class, e);
                    assertEquals("Consulta fallida: INC-002", e.getMessage());
                })
                .verify(TIEMPO_MAXIMO);

        // La traza no debe mencionar INC-003 ni una finalizacion normal.
        assertTrue(traza.get().lineas().stream()
                        .noneMatch(l -> l.contains("INC-003")),
                "No deberia existir ninguna linea de INC-003");
        assertFalse(traza.get().lineas().stream()
                        .anyMatch(l -> l.contains("FINALIZACION")),
                "Un error no produce FINALIZACION");
    }

    /**
     * Cancelacion: se recibe solo INC-001, el consumidor cancela y la
     * cancelacion llega hasta la fuente (PublisherProbe). No debe iniciarse
     * la consulta de INC-002 ni aparecer FINALIZACION.
     */
    @Test
    void cancelacionTrasLaPrimeraLineaLlegaALaFuente() {
        AtomicReference<Traza> traza = new AtomicReference<>();
        AtomicReference<PublisherProbe<String>> sonda = new AtomicReference<>();

        StepVerifier.withVirtualTime(() -> {
                    PublisherProbe<String> probe = PublisherProbe.of(
                            crearFlujo(ModoSimulacion.NORMAL, "CANCELACION", traza));
                    sonda.set(probe);
                    return probe.flux();
                })
                .expectSubscription()
                .expectNoEvent(CASI_DEMORA)
                .thenAwait(Duration.ofMillis(1))
                .expectNext("INC-001 - ABIERTA")
                .thenCancel()                               // cancela la suscripcion
                .verify(TIEMPO_MAXIMO);

        // La sonda confirma que hubo suscripcion y que la cancelacion subio.
        sonda.get().assertWasSubscribed();
        sonda.get().assertWasCancelled();

        // No debe haberse iniciado la consulta de INC-002.
        assertTrue(traza.get().lineas().stream()
                        .noneMatch(l -> l.contains("INICIO_CONSULTA") && l.contains("INC-002")),
                "La cancelacion debio impedir el inicio de INC-002");

        // La traza si debe haber observado la cancelacion.
        assertTrue(traza.get().lineas().stream()
                        .anyMatch(l -> l.contains("CANCELACION")),
                "doOnCancel debio registrar CANCELACION");
    }
}
