package ec.edu.uteq.defenses;

import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.errors.TopicExistsException;

/** Crea el topico defensas.eventos con 3 particiones (paso 7). */
public class TopicCreator {

    public static void main(String[] args) throws InterruptedException {
        Properties props = new Properties();
        props.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, Config.bootstrapServers(args));

        try (Admin admin = Admin.create(props)) {
            // 3 particiones; factor de replicacion 1 porque hay un solo broker
            NewTopic topic = new NewTopic(Config.TOPIC, Config.PARTITIONS, (short) 1);
            admin.createTopics(List.of(topic)).all().get();
            System.out.println("[Admin] Topico creado: " + Config.TOPIC
                    + " con " + Config.PARTITIONS + " particiones");
        } catch (ExecutionException e) {
            if (e.getCause() instanceof TopicExistsException) {
                System.out.println("[Admin] El topico ya existia: " + Config.TOPIC);
            } else {
                throw new IllegalStateException("No se pudo crear el topico", e.getCause());
            }
        }
    }
}
