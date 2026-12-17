package ec.edu.uteq.defenses.requests;

import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Relevo de la bandeja de salida (outbox relay). Cada 200 ms revisa el outbox,
 * publica en orden los eventos pendientes y los marca como publicados.
 * Si el broker falla, deja el evento pendiente y lo reintenta 5 s despues:
 * ningun evento se pierde, aunque alguno podria publicarse dos veces (por eso
 * los consumidores deben tolerar duplicados con el eventId).
 */
public class OutboxRelay implements AutoCloseable {

    private final JsonDatabase db;
    private final EventPublisher publisher;
    private final ScheduledExecutorService timer =
            Executors.newSingleThreadScheduledExecutor();
    private long retryAt; // si el broker fallo, no reintentar antes de este instante (ms)

    public OutboxRelay(JsonDatabase db, EventPublisher publisher) {
        this.db = db;
        this.publisher = publisher;
    }

    /** Arranca la revision periodica del outbox. */
    public void start() {
        timer.scheduleWithFixedDelay(this::publishPending, 0, 200, TimeUnit.MILLISECONDS);
    }

    /** Publica todos los eventos pendientes, uno por uno y en orden. */
    private void publishPending() {
        if (System.currentTimeMillis() < retryAt) {
            return; // esperando para reintentar
        }
        try {
            publishInOrder();
        } catch (RuntimeException e) {
            // un error inesperado no debe detener el relay:
            // se reintenta en la siguiente vuelta
            System.out.println("[Relay] Error inesperado: " + e.getMessage());
        }
    }

    private void publishInOrder() {
        for (OutboxMessage message : db.snapshot().outbox) {
            if (message.isPublished()) {
                continue;
            }
            try {
                String where = publisher.publish(message.event());
                String eventId = message.event().eventId();
                db.transaction(state -> {
                    state.outbox.replaceAll(m -> m.event().eventId().equals(eventId)
                            ? m.markPublished(Instant.now().toString()) : m);
                    return null;
                });
                System.out.printf("[Relay] %-7s %-20s -> %s%n",
                        message.event().requestId(), message.event().type(), where);
            } catch (Exception e) {
                System.out.println("[Relay] Broker no disponible; reintento en 5 s ("
                        + e.getMessage() + ")");
                retryAt = System.currentTimeMillis() + 5000;
                return; // conserva el orden: no se salta al siguiente evento
            }
        }
    }

    @Override
    public void close() {
        timer.shutdown();
    }
}
