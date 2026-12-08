package ec.edu.espe.pa.reactivo.modelo;

import java.util.Objects;

/**
 * Incidencia atendida por el servicio simulado.
 *
 * <p><strong>Responsabilidad:</strong> agrupar el identificador y el estado de
 * una incidencia, y saber producir su propia linea de resumen con el formato
 * {@code ID - ESTADO} (por ejemplo, {@code INC-002 - EN_PROCESO}).</p>
 *
 * <p><strong>Problema que resuelve:</strong> centraliza el formato del resumen
 * en el modelo. Asi {@code FlujoResumenes} solo tiene que llamar a
 * {@link #resumen()} dentro de un {@code map}, sin duplicar el formato.</p>
 *
 * <p><strong>Se relaciona con:</strong> {@link EstadoIncidencia};
 * {@code ServicioIncidencias} construye instancias y las emite dentro de un
 * {@code Mono<Incidencia>}; {@code FlujoResumenes} las transforma en texto.</p>
 *
 * @param id     identificador, por ejemplo {@code INC-001}; no puede ser nulo
 * @param estado estado actual; no puede ser nulo
 */
public record Incidencia(String id, EstadoIncidencia estado) {

    /**
     * Constructor compacto del record: valida las invariantes del modelo.
     * Se ejecuta antes de asignar los componentes del record.
     */
    public Incidencia {
        Objects.requireNonNull(id, "El id es obligatorio");
        Objects.requireNonNull(estado, "El estado es obligatorio");
    }

    /**
     * Devuelve la linea de resumen que viaja por el flujo reactivo.
     *
     * @return por ejemplo {@code INC-001 - ABIERTA}
     */
    public String resumen() {
        return id + " - " + estado;
    }
}
