package ec.edu.uteq.defenses.requests;

import ec.edu.uteq.defenses.Config;
import ec.edu.uteq.defenses.DefenseEvent;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.serialization.StringSerializer;

/**
 * Publica los eventos del outbox en el topico de Kafka. La CLAVE del mensaje
 * es la solicitud: todos sus eventos van a la misma particion, en orden.
 */
public class KafkaEventPublisher implements EventPublisher {

    private final KafkaProducer<String, String> producer;

    public KafkaEventPublisher(String bootstrapServers) {
        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class.getName());
        // Durabilidad: el broker confirma solo cuando todas las replicas
        // sincronizadas lo tienen
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        // Si un envio se reintenta, el broker descarta el duplicado
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, "true");
        // Si el broker no responde, fallar pronto para que el relay reintente despues
        props.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, "5000");
        producer = new KafkaProducer<>(props);
    }

    @Override
    public String publish(DefenseEvent event) throws Exception {
        ProducerRecord<String, String> record =
                new ProducerRecord<>(Config.TOPIC, event.requestId(), event.toJson());
        // get() espera la confirmacion del broker (acks=all) antes de seguir
        RecordMetadata metadata = producer.send(record).get(10, TimeUnit.SECONDS);
        return "particion " + metadata.partition() + ", offset " + metadata.offset();
    }

    @Override
    public void close() {
        producer.close();
    }
}
