package ec.edu.uteq.defenses.requests;

import ec.edu.uteq.defenses.DefenseEvent;

/**
 * Publica un evento en el broker y no regresa hasta que el broker lo
 * confirma. Cada proyecto tiene su implementacion (Kafka o RabbitMQ).
 */
public interface EventPublisher extends AutoCloseable {

    /** Publica el evento; devuelve un texto que describe donde quedo. */
    String publish(DefenseEvent event) throws Exception;

    @Override
    void close();
}
