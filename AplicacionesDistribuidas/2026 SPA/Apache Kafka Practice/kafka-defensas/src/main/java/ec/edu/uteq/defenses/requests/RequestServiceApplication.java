package ec.edu.uteq.defenses.requests;

import ec.edu.uteq.defenses.Config;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;

/**
 * Arranca el microservicio de Solicitudes completo (paso 10):
 * base de datos JSON + logica de negocio + API REST + relay del outbox hacia Kafka.
 * Argumentos opcionales: direccion del broker (por defecto localhost:9092) y puerto
 * del API REST (por defecto 8095; se cambia si ese puerto ya esta ocupado).
 */
public class RequestServiceApplication {

    public static void main(String[] args) throws Exception {
        JsonDatabase db = new JsonDatabase(Path.of("data", "solicitudes-db.json"));
        RequestService service = new RequestService(db);
        EventPublisher publisher = new KafkaEventPublisher(Config.bootstrapServers(args));
        OutboxRelay relay = new OutboxRelay(db, publisher);
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 8095;
        RequestApi api = new RequestApi(service, port);

        relay.start();
        api.start();
        System.out.println("[Solicitudes] Base de datos: " + db.file().toAbsolutePath());
        System.out.println("[Solicitudes] API REST en http://localhost:"
                + port + "/solicitudes");

        // Al detener el programa (boton Stop) se cierra todo en orden
        CountDownLatch done = new CountDownLatch(1);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            api.close();
            relay.close();
            publisher.close();
            System.out.println("[Solicitudes] Servicio detenido");
            done.countDown();
        }));
        done.await();
    }
}
