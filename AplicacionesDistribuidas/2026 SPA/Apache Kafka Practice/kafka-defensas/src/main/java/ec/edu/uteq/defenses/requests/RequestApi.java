package ec.edu.uteq.defenses.requests;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * API REST del servicio de Solicitudes, con el servidor HTTP que trae Java.
 *   POST /solicitudes                      {"student": ..., "title": ...}   estudiante
 *   POST /solicitudes/{id}/fecha           {"schedule": ...}                coordinador
 *   POST /solicitudes/{id}/calificacion    {"result": ...}                  tribunal
 *   POST /solicitudes/{id}/acta                                             tribunal
 *   GET  /solicitudes                      lista todas las solicitudes
 * Respuestas: 201/200 con la solicitud en JSON, 404 si no existe,
 * 409 si el cambio no respeta el orden de estados.
 */
public class RequestApi implements AutoCloseable {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final RequestService service;
    private final HttpServer server;

    public RequestApi(RequestService service, int port) throws IOException {
        this.service = service;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/solicitudes", this::handle);
    }

    public void start() {
        server.start();
    }

    /** Atiende cada peticion HTTP segun el metodo y la ruta. */
    private void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        // La ruta se parte en ["", "solicitudes", id, accion]
        String[] parts = exchange.getRequestURI().getPath().split("/");
        try {
            if (method.equals("GET") && parts.length == 2) {
                send(exchange, 200, service.findAll());
            } else if (method.equals("POST") && parts.length == 2) {
                Map<String, String> body = readBody(exchange);
                DefenseRequest r = service.register(body.get("student"), body.get("title"));
                log(method, exchange, r);
                send(exchange, 201, r);
            } else if (method.equals("POST") && parts.length == 4) {
                String id = parts[2];
                Map<String, String> body = readBody(exchange);
                DefenseRequest r = switch (parts[3]) {
                    case "fecha" -> service.assignDate(id, body.get("schedule"));
                    case "calificacion" -> service.grade(id, body.get("result"));
                    case "acta" -> service.signRecord(id);
                    default -> throw new RequestService.RequestNotFoundException(
                            "Ruta desconocida: " + parts[3]);
                };
                log(method, exchange, r);
                send(exchange, 200, r);
            } else {
                send(exchange, 405, Map.of("error", "Metodo o ruta no permitidos"));
            }
        } catch (RequestService.RequestNotFoundException e) {
            send(exchange, 404, Map.of("error", e.getMessage()));
        } catch (RequestService.InvalidTransitionException e) {
            System.out.println("[Solicitudes] 409 " + e.getMessage());
            send(exchange, 409, Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            System.out.println("[Solicitudes] 500 " + e);
            send(exchange, 500, Map.of("error", String.valueOf(e.getMessage())));
        }
    }

    private static void log(String method, HttpExchange exchange, DefenseRequest r) {
        System.out.printf("[Solicitudes] %s %-32s -> %s %s (guardado en BD + outbox)%n",
                method, exchange.getRequestURI().getPath(), r.id(), r.status());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> readBody(HttpExchange exchange) throws IOException {
        byte[] bytes = exchange.getRequestBody().readAllBytes();
        return bytes.length == 0 ? Map.of() : JSON.readValue(bytes, Map.class);
    }

    private static void send(HttpExchange exchange, int status, Object body)
            throws IOException {
        byte[] bytes = JSON.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
