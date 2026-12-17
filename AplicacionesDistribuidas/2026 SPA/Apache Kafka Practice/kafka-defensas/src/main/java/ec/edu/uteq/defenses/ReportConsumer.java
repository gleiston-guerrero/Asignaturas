package ec.edu.uteq.defenses;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.serialization.StringDeserializer;

/**
 * Simula el servicio de Reportes: otro grupo, independiente de Notificaciones,
 * que recibe TODOS los eventos y mantiene el ultimo estado de cada solicitud (paso 9).
 */
public class ReportConsumer {

    public static void main(String[] args) {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, Config.bootstrapServers(args));
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "reportes");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class.getName());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");

        Map<String, String> latestState = new TreeMap<>(); // vista derivada de los eventos
        KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props);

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
            System.out.println("[Reportes] Esperando eventos del grupo 'reportes'...");
            while (true) {
                ConsumerRecords<String, String> batch =
                        consumer.poll(Duration.ofMillis(500));
                for (ConsumerRecord<String, String> r : batch) {
                    DefenseEvent ev = DefenseEvent.fromJson(r.value());
                    latestState.put(ev.requestId(), ev.type());
                }
                if (!batch.isEmpty()) {
                    consumer.commitSync();
                    System.out.println("[Reportes] " + batch.count()
                            + " eventos nuevos; estado actual: " + latestState);
                }
            }
        } catch (WakeupException e) {
            // cierre ordenado
        } finally {
            consumer.close();
            System.out.println("[Reportes] Consumidor cerrado");
        }
    }
}
