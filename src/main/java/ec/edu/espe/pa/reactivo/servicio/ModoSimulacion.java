package ec.edu.espe.pa.reactivo.servicio;

/**
 * Modo de simulacion del servicio de incidencias.
 *
 * <p><strong>Responsabilidad:</strong> indicar si la consulta debe comportarse
 * normalmente o si debe fallar la incidencia INC-002. Permite reutilizar el
 * mismo servicio para el escenario de exito y el de error.</p>
 *
 * <p><strong>Se relaciona con:</strong> {@link ServicioIncidencias} lee este
 * modo y decide entre {@code Mono.just(...)} y {@code Mono.error(...)}.
 * {@code App} y las pruebas eligen el modo segun el escenario.</p>
 */
public enum ModoSimulacion {
    NORMAL,
    FALLO_INC_002
}
