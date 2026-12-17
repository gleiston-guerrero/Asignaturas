package ec.edu.uteq.defenses;

import java.time.Duration;
import java.util.List;
import java.util.Properties;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.serialization.StringDeserializer;

/**
 * Simula el servicio de Notificaciones: lee los eventos y "envia" un aviso.
 * Varias copias de este programa forman un mismo grupo y se reparten
 * las particiones (paso 9).
 */
public class NotificationConsumer {

    public static void main(String[] args) {
        String instance = args.length > 1 ? args[1] : "N1";

        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, Config.bootstrapServers(args));
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "notificaciones");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class.getName());
        // Si el grupo es nuevo, empieza por el primer evento guardado
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        // El programa decide cuando confirmar lo procesado
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");

        KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props);

        // Al detener el programa (boton Stop), wakeup() saca a poll() de la espera
        Thread mainThread = Thread.currentThread();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            consumer.wakeup();
            try {
                mainThread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }));

        try {
            consumer.subscribe(List.of(Config.TOPIC));
            System.out.println("[" + instance
                    + "] Esperando eventos del grupo 'notificaciones'...");
            while (true) {
                ConsumerRecords<String, String> batch =
                        consumer.poll(Duration.ofMillis(500));
                for (ConsumerRecord<String, String> r : batch) {
                    DefenseEvent ev = DefenseEvent.fromJson(r.value());
                    System.out.printf("[%s] p%d off%-3d %-7s %-20s -> aviso: %s%n",
                            instance, r.partition(), r.offset(),
                            ev.requestId(), ev.type(), ev.detail());
                }
                if (!batch.isEmpty()) {
                    consumer.commitSync(); // confirma DESPUES de procesar: al menos una vez
                }
            }
        } catch (WakeupException e) {
            // cierre ordenado solicitado por el gancho de apagado
        } finally {
            consumer.close(); // abandona el grupo y provoca el reequilibrio de inmediato
            System.out.println("[" + instance + "] Consumidor cerrado");
        }
    }
}
