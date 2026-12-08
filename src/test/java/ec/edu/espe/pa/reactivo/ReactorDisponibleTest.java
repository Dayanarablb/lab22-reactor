package ec.edu.espe.pa.reactivo;

import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.Duration;

/**
 * Prueba de humo de la Fase 1.
 *
 * <p>Su unico proposito es comprobar que Maven descargo correctamente
 * reactor-core, reactor-test y JUnit 5, y que StepVerifier funciona.
 * Si esta prueba pasa, el entorno esta listo para el resto del laboratorio.</p>
 *
 * <p>Se suscribe a un Flux de dos valores y verifica que ambos llegan en
 * orden y que despues se emite la senal de finalizacion normal
 * (onComplete). El tiempo maximo de verificacion evita que la prueba
 * quede trabada si algo falla.</p>
 */
class ReactorDisponibleTest {

    @Test
    void reactorYReactorTestEstanDisponibles() {
        StepVerifier.create(Flux.just("A", "B"))
                .expectNext("A", "B")          // los datos llegan en orden
                .expectComplete()              // el flujo termina normalmente
                .verify(Duration.ofSeconds(2)); // tiempo maximo: nunca se queda trabada
    }
}
