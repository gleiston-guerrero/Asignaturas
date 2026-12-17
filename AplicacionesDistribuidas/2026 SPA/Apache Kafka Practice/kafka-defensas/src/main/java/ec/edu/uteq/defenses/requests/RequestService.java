package ec.edu.uteq.defenses.requests;

import java.util.function.BiFunction;
import ec.edu.uteq.defenses.DefenseEvent;
import java.time.Instant;

/**
 * Logica de negocio del servicio de Solicitudes. DONDE SE GENERAN LOS EVENTOS:
 * cada metodo valida el cambio, actualiza la solicitud y, en la MISMA
 * transaccion, agrega el evento a la bandeja de salida (outbox). No publica
 * nada en el broker: de eso se encarga OutboxRelay. Asi, si el broker esta
 * caido, la operacion igual se confirma y el evento sale despues.
 */
public class RequestService {

    private final JsonDatabase db;

    public RequestService(JsonDatabase db) {
        this.db = db;
    }

    /** El estudiante registra su solicitud: evento SOLICITUD_REGISTRADA. */
    public DefenseRequest register(String student, String title) {
        return db.transaction(state -> {
            String now = Instant.now().toString();
            state.lastNumber++;
            String id = String.format("SOL-%03d", state.lastNumber);
            DefenseRequest request = new DefenseRequest(id, student, title,
                    RequestStatus.REGISTERED, null, null, now);
            state.requests.add(request);
            addEvent(state, id, "SOLICITUD_REGISTRADA", student + ": " + title);
            return request;
        });
    }

    /** El coordinador asigna fecha y aula: evento FECHA_ASIGNADA. */
    public DefenseRequest assignDate(String id, String schedule) {
        return change(id, RequestStatus.REGISTERED, "FECHA_ASIGNADA", schedule,
                (r, now) -> r.withSchedule(schedule, now));
    }

    /** El tribunal califica la defensa: evento ESTADO_CAMBIADO. */
    public DefenseRequest grade(String id, String result) {
        return change(id, RequestStatus.DATE_ASSIGNED, "ESTADO_CAMBIADO", result,
                (r, now) -> r.withResult(result, now));
    }

    /** El tribunal firma el acta: evento ACTA_FIRMADA. */
    public DefenseRequest signRecord(String id) {
        return change(id, RequestStatus.GRADED, "ACTA_FIRMADA",
                "acta firmada por el tribunal",
                (r, now) -> r.withSignedRecord(now));
    }

    /** Todas las solicitudes guardadas (para GET /solicitudes). */
    public java.util.List<DefenseRequest> findAll() {
        return db.snapshot().requests;
    }

    /** Cambio comun: busca, valida el estado esperado, actualiza y agrega el evento. */
    private DefenseRequest change(String id, RequestStatus expected, String eventType,
            String detail, BiFunction<DefenseRequest, String, DefenseRequest> update) {
        return db.transaction(state -> {
            int pos = indexOf(state, id);
            DefenseRequest current = state.requests.get(pos);
            if (current.status() != expected) {
                throw new InvalidTransitionException(id + " esta en " + current.status()
                        + " y se esperaba " + expected);
            }
            DefenseRequest updated = update.apply(current, Instant.now().toString());
            state.requests.set(pos, updated);
            addEvent(state, id, eventType, detail);
            return updated;
        });
    }

    private static int indexOf(DatabaseState state, String id) {
        for (int i = 0; i < state.requests.size(); i++) {
            if (state.requests.get(i).id().equals(id)) {
                return i;
            }
        }
        throw new RequestNotFoundException("No existe la solicitud " + id);
    }

    /** Crea el evento (eventId y instante nuevos) y lo deja pendiente en el outbox. */
    private static void addEvent(DatabaseState state, String id, String type,
            String detail) {
        state.outbox.add(new OutboxMessage(DefenseEvent.create(id, type, detail), null));
    }

    /** La solicitud no existe: el API responde 404. */
    public static class RequestNotFoundException extends RuntimeException {
        public RequestNotFoundException(String message) {
            super(message);
        }
    }

    /** El cambio no respeta el orden de estados: el API responde 409. */
    public static class InvalidTransitionException extends RuntimeException {
        public InvalidTransitionException(String message) {
            super(message);
        }
    }
}
