package ec.edu.espe.pa.reactivo;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;

/**
 * Demostracion de los conceptos basicos de Project Reactor (Fase 2).
 *
 * <p><strong>Responsabilidad:</strong> mostrar, con salidas en consola, la
 * diferencia entre <em>definir</em> y <em>suscribirse</em> a un publicador, la
 * llegada de las senales {@code onNext}, {@code onError} y {@code onComplete},
 * el efecto de la cancelacion y la posicion de los operadores
 * {@code doOn*}.</p>
 *
 * <p><strong>Problema que resuelve:</strong> un Mono o un Flux es perezoso.
 * Al construirlo solo se describe la canalizacion; nada se ejecuta hasta que
 * aparece un suscriptor. Esta clase hace visible esa diferencia: el mensaje
 * "Mono definido; todavia no hay suscripcion" se imprime antes de que
 * {@code Mono.delay} empiece a contar.</p>
 *
 * <p><strong>Se relaciona con:</strong> el resto del laboratorio usa las
 * mismas ideas. {@code ServicioIncidencias} envuelve su consulta en un Mono con
 * {@code Mono.delay}; {@code FlujoResumenes} usa operadores doOn* para trazar;
 * y {@code App} es quien se suscribe. Aqui se observan esas senales sin el
 * modelo de incidencias, para comprenderlas aisladas.</p>
 */
public class Demostracion {

    public static void main(String[] args) throws InterruptedException {

        System.out.println("=== 1) Monos y Flux: definir no ejecuta ===");

        // Mono.delay devuelve un Mono<Long> que emite 0L despues de 200 ms.
        // La demora NO empieza a contar aqui: empieza al suscribirse.
        Mono<String> saludo = Mono.delay(Duration.ofMillis(200))
                .map(tick -> "hola desde " + Thread.currentThread().getName())
                // doOnSubscribe observa el momento exacto de la suscripcion,
                // antes de que llegue cualquier dato.
                .doOnSubscribe(s -> System.out.println(
                        "onSubscribe en " + Thread.currentThread().getName()));

        System.out.println("Mono definido; todavia no hay suscripcion");

        // Flux.just emite los valores indicados y luego onComplete. El map
        // lanza una excepcion con el valor 3: el error viaja como senal y
        // corta el flujo; no se ejecutara doOnComplete.
        Flux<Integer> numeros = Flux.just(1, 2, 3)
                .map(n -> {
                    if (n == 3) {
                        throw new IllegalStateException("falla en " + n);
                    }
                    return n * 10;
                })
                .doOnNext(n -> System.out.println("onNext " + n))
                .doOnComplete(() -> System.out.println("onComplete (no se ejecutara)"))
                .doOnError(e -> System.out.println("onError " + e.getMessage()));

        System.out.println();
        System.out.println("=== 2) Suscripcion: la canalizacion se enciende ===");

        // CountDownLatch permite que main espere en el BORDE del programa.
        // Esta espera no forma parte de la canalizacion reactiva.
        CountDownLatch fin = new CountDownLatch(1);

        saludo.doFinally(senal -> fin.countDown())
                .subscribe(texto -> System.out.println("Recibido: " + texto));

        // Si esta linea aparece de inmediato, subscribe no bloqueo a main.
        System.out.println("main sigue libre mientras corre la demora");

        // El segundo lambda (Consumer<Throwable>) consume el error del Flux.
        numeros.subscribe(n -> { }, e -> { });

        fin.await(); // espera fuera de la canalizacion, con tiempo maximo ausente aqui

        System.out.println();
        System.out.println("=== 3) Posicion de doOnCancel respecto a take(1) ===");

        Flux<String> fuente = Flux.just("A", "B", "C");

        // a) doOnCancel AGUAS ARRIBA del punto que corta la demanda: SI se ejecuta.
        System.out.println("--- a) doOnCancel antes de take(1): debe observarse ---");
        fuente.doOnCancel(() -> System.out.println("cancelacion observada"))
                .take(1)
                .subscribe(System.out::println);

        // b) doOnCancel AGUAS ABAJO de take(1): NO se ejecuta, porque el
        // consumidor recibe onComplete y no una cancelacion.
        System.out.println("--- b) doOnCancel despues de take(1): no debe observarse ---");
        fuente.take(1)
                .doOnCancel(() -> System.out.println("nunca se imprime"))
                .subscribe(System.out::println);

        // c) take(3) alcanza el limite solicitado justo en el ultimo elemento.
        // En Reactor 3.8.9, take cancela aguas arriba al alcanzar el limite,
        // por eso doOnCancel SI se ejecuta aunque la fuente tenga solo 3 datos.
        System.out.println("--- c) take(3): alcanza el limite y cancela aguas arriba ---");
        fuente.doOnCancel(() -> System.out.println("cancelacion observada al alcanzar el limite"))
                .take(3)
                .subscribe(System.out::println);

        // d) take(4) pide mas de lo que la fuente puede emitir. La fuente
        // termina primero con onComplete, asi que NO hay cancelacion.
        System.out.println("--- d) take(4): la fuente completa antes; no hay cancelacion ---");
        fuente.doOnCancel(() -> System.out.println("cancelacion observada (no deberia)"))
                .take(4)
                .subscribe(System.out::println);
    }
}
