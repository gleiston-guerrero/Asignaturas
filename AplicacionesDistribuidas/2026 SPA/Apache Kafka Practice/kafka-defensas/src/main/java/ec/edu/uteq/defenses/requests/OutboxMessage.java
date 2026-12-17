package ec.edu.uteq.defenses.requests;

import com.fasterxml.jackson.annotation.JsonIgnore;
import ec.edu.uteq.defenses.DefenseEvent;

/**
 * Un evento guardado en la bandeja de salida (outbox) de la base de datos.
 * publishedAt es null mientras el evento no se haya publicado en el broker.
 */
public record OutboxMessage(DefenseEvent event, String publishedAt) {

    /** El evento ya llego al broker (no se guarda en el JSON: se deduce de publishedAt). */
    @JsonIgnore
    public boolean isPublished() {
        return publishedAt != null;
    }

    /** Copia marcada como publicada en el instante indicado. */
    public OutboxMessage markPublished(String now) {
        return new OutboxMessage(event, now);
    }
}
