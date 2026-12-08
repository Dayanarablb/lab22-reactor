package ec.edu.espe.pa.reactivo;

import ec.edu.espe.pa.reactivo.modelo.EstadoIncidencia;
import ec.edu.espe.pa.reactivo.modelo.Incidencia;
import ec.edu.espe.pa.reactivo.servicio.ModoSimulacion;
import ec.edu.espe.pa.reactivo.servicio.ServicioIncidencias;
import ec.edu.espe.pa.reactivo.traza.Traza;
import org.junit.jupiter.api.Test;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de la consulta simulada (Fase 7).
 *
 * <p>Comprueban tres propiedades:</p>
 * <ol>
 *   <li>la demora de 200 ms empieza al suscribirse (no antes);</li>
 *   <li>en modo FALLO_INC_002, INC-002 falla despues de su demora con el tipo
 *       y el mensaje exigidos;</li>
 *   <li>definir la consulta sin suscribirse no registra nada.</li>
 * </ol>
 */
class ServicioIncidenciasTest {

    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(2);

    /** Servicio con una traza real; dentro de withVirtualTime se vuelve virtual. */
    private static ServicioIncidencias servicio(ModoSimulacion modo) {
        return new ServicioIncidencias(modo, new Traza("SERVICIO", Schedulers.parallel()));
    }

    /** Modelo entregado por la guia: demora de 200 ms y emision de INC-001. */
    @Test
    void laDemoraIniciaAlSuscribirseYDura200Ms() {
        StepVerifier.withVirtualTime(() -> servicio(ModoSimulacion.NORMAL).consultar("INC-001"))
                .expectSubscription()
                .expectNoEvent(Duration.ofMillis(199))      // nada durante 199 ms
                .thenAwait(Duration.ofMillis(1))            // se completan los 200 ms
                .expectNext(new Incidencia("INC-001", EstadoIncidencia.ABIERTA))
                .expectComplete()
                .verify(TIEMPO_MAXIMO);
    }

    /** FALLO_INC_002: el error llega recien despues de la demora de 200 ms. */
    @Test
    void enModoDePruebaInc002FallaDespuesDeSuDemora() {
        StepVerifier.withVirtualTime(() ->
                        servicio(ModoSimulacion.FALLO_INC_002).consultar("INC-002"))
                .expectSubscription()
                .expectNoEvent(Duration.ofMillis(199))
                .thenAwait(Duration.ofMillis(1))
                .expectErrorSatisfies(e -> {
                    assertInstanceOf(IllegalStateException.class, e);
                    assertEquals("Consulta fallida: INC-002", e.getMessage());
                })
                .verify(TIEMPO_MAXIMO);
    }

    /** Definir la consulta no la ejecuta: la traza sigue vacia sin suscripcion. */
    @Test
    void definirLaConsultaNoLaEjecuta() {
        Traza traza = new Traza("SIN-SUSCRIPCION", Schedulers.parallel());
        ServicioIncidencias servicio = new ServicioIncidencias(ModoSimulacion.NORMAL, traza);

        servicio.consultar("INC-001");   // se define, pero NO se suscribe

        assertTrue(traza.lineas().isEmpty(),
                "Sin suscripcion no debe registrarse INICIO_CONSULTA");
    }
}
