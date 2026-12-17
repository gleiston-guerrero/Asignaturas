package ec.edu.uteq.defenses.requests;

import java.util.ArrayList;
import java.util.List;

/**
 * Contenido completo de la base de datos JSON del servicio de Solicitudes:
 * las solicitudes y la bandeja de salida (outbox) viven en el MISMO archivo,
 * de modo que un cambio y su evento se guardan juntos o no se guardan.
 */
public class DatabaseState {

    /** Ultimo numero de solicitud asignado (para generar SOL-001, SOL-002...). */
    public int lastNumber;

    /** Tabla de solicitudes. */
    public List<DefenseRequest> requests = new ArrayList<>();

    /** Tabla de eventos pendientes o ya publicados (transactional outbox). */
    public List<OutboxMessage> outbox = new ArrayList<>();
}
