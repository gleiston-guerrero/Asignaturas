package ec.edu.uteq.defenses.simulation;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Simula a las personas que usan el sistema: el estudiante, el coordinador
 * y el tribunal. No toca la base de datos ni el broker: solo llama al API
 * REST del servicio de Solicitudes, como lo haria la aplicacion web.
 * Hace avanzar cuatro defensas a la vez: primero registra las cuatro, luego
 * asigna las cuatro fechas, despues califica y al final firma las actas.
 * Argumento opcional: URL del servicio (por defecto http://localhost:8095) (paso 11).
 */
public class ActorSimulator {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {
        String baseUrl = args.length > 0 ? args[0] : "http://localhost:8095";

        // Datos de ejemplo: estudiante, titulo, fecha y aula, calificacion
        String[][] defenses = {
                {"Ana Torres", "Sistema de inventario con IoT", "2027-01-20 10:00, aula 3",
                        "APROBADA_CON_OBSERVACIONES"},
                {"Luis Mora", "App movil de tutorias", "2027-01-20 11:00, aula 3",
                        "APROBADA"},
                {"Carla Vera", "Portal de practicas preprofesionales",
                        "2027-01-21 09:00, aula 5", "APROBADA"},
                {"Diego Ruiz", "Chatbot de la biblioteca", "2027-01-21 10:00, aula 5",
                        "APROBADA_CON_OBSERVACIONES"}};

        // 1) Cada estudiante registra su solicitud; el servicio asigna el id
        List<String> ids = new ArrayList<>();
        for (String[] d : defenses) {
            Map<?, ?> created = call("Estudiante", baseUrl + "/solicitudes",
                    Map.of("student", d[0], "title", d[1]));
            ids.add((String) created.get("id"));
        }
        // 2) El coordinador asigna fecha y aula a cada solicitud
        for (int i = 0; i < ids.size(); i++) {
            call("Coordinador", baseUrl + "/solicitudes/" + ids.get(i) + "/fecha",
                    Map.of("schedule", defenses[i][2]));
        }
        // 3) El tribunal califica cada defensa
        for (int i = 0; i < ids.size(); i++) {
            call("Tribunal", baseUrl + "/solicitudes/" + ids.get(i) + "/calificacion",
                    Map.of("result", defenses[i][3]));
        }
        // 4) El tribunal firma cada acta
        for (String id : ids) {
            call("Tribunal", baseUrl + "/solicitudes/" + id + "/acta", Map.of());
        }
        System.out.println("[Simulador] 16 operaciones enviadas al servicio de Solicitudes");
    }

    /** Envia un POST con cuerpo JSON y muestra el codigo HTTP de la respuesta. */
    private static Map<?, ?> call(String actor, String url, Map<String, String> body)
            throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
                .build();
        HttpResponse<String> response =
                HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        Map<?, ?> json = JSON.readValue(response.body(), Map.class);
        System.out.printf("[%-11s] POST %-38s -> %d %s %s%n",
                actor, URI.create(url).getPath(),
                response.statusCode(), json.get("id"), json.get("status"));
        if (response.statusCode() >= 400) {
            throw new IllegalStateException(
                    "El servicio respondio " + response.statusCode() + ": " + json);
        }
        Thread.sleep(300); // solo para poder seguir la salida con calma
        return json;
    }
}
