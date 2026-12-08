package ec.edu.espe.pa.reactivo.modelo;

/**
 * Estados posibles de una incidencia.
 *
 * <p><strong>Responsabilidad:</strong> representar de forma cerrada y segura
 * el estado de una incidencia. Al ser un {@code enum}, el compilador impide
 * escribir valores invalidos como {@code ABIERTO}, {@code abierta} o
 * {@code EnProceso}.</p>
 *
 * <p><strong>Se relaciona con:</strong> {@link Incidencia} guarda uno de estos
 * estados y lo usa para construir la linea de resumen que viaja por el
 * {@code Flux} de {@code FlujoResumenes}.</p>
 */
public enum EstadoIncidencia {
    ABIERTA,
    EN_PROCESO,
    CERRADA
}
