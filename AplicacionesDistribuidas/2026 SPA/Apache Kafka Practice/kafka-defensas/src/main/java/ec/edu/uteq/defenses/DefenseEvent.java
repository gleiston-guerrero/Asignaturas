package ec.edu.uteq.defenses;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;

/**
 * Un hecho de negocio que ya ocurrio en el servicio de Solicitudes.
 *
 * DONDE SE GENERA: en el servicio de Solicitudes (paquete requests). Cada vez
 * que RequestService guarda un cambio de una solicitud de defensa (el
 * estudiante la registra, el coordinador asigna fecha y aula, el tribunal la
 * califica o firma el acta), crea el evento y lo deja en la bandeja de salida
 * (outbox) de la base de datos JSON. Despues OutboxRelay lo publica (paso 10).
 *
 * COMO SE GENERA: con create(). Quien produjo el cambio aporta requestId,
 * type y detail; create() agrega un eventId unico (UUID aleatorio) y el
 * instante actual en UTC. Luego toJson() lo convierte en texto y asi viaja
 * por Kafka. Ejemplo real de un evento serializado:
 * {"eventId":"0fbd1bd9-5a59-4ec4-a336-27c0ee727b80","requestId":"SOL-001",
 *  "type":"FECHA_ASIGNADA","detail":"2027-01-20 10:00, aula 3",
 *  "timestamp":"2026-12-16T18:31:03.995501901Z"}
 * Los consumidores lo reconstruyen con fromJson().
 */
public record DefenseEvent(
        String eventId,       // identificador unico del evento (para deduplicar)
        String requestId,     // solicitud a la que pertenece y clave del mensaje: SOL-001...
        // SOLICITUD_REGISTRADA, FECHA_ASIGNADA, ESTADO_CAMBIADO o ACTA_FIRMADA
        String type,
        String detail,        // dato propio de cada tipo de evento
        String timestamp) {   // momento en que ocurrio, en formato ISO-8601

    private static final ObjectMapper JSON = new ObjectMapper();

    /** Crea un evento nuevo: genera el eventId (UUID) y toma el instante actual (UTC). */
    public static DefenseEvent create(String requestId, String type, String detail) {
        return new DefenseEvent(UUID.randomUUID().toString(), requestId, type,
                detail, Instant.now().toString());
    }

    /** Convierte el evento a texto JSON. */
    public String toJson() {
        try {
            return JSON.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo convertir a JSON", e);
        }
    }

    /** Reconstruye el evento a partir de su texto JSON. */
    public static DefenseEvent fromJson(String text) {
        try {
            return JSON.readValue(text, DefenseEvent.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON invalido: " + text, e);
        }
    }
}
