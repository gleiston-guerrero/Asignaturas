package ec.edu.uteq.defenses.requests;

/**
 * Una solicitud de defensa tal como la guarda el servicio de Solicitudes
 * en su base de datos (el archivo data/solicitudes-db.json).
 * Es inmutable: cada cambio crea una copia con los campos nuevos.
 */
public record DefenseRequest(
        String id,            // SOL-001, SOL-002... (lo asigna el servicio)
        String student,       // estudiante que registra la solicitud
        String title,         // titulo del trabajo de practicas
        RequestStatus status, // estado actual (ver RequestStatus)
        String schedule,      // fecha y aula asignadas por el coordinador
        String result,        // calificacion del tribunal
        String updatedAt) {   // instante del ultimo cambio (ISO-8601, UTC)

    /** Copia con la fecha y el aula asignadas. */
    public DefenseRequest withSchedule(String newSchedule, String now) {
        return new DefenseRequest(id, student, title, RequestStatus.DATE_ASSIGNED,
                newSchedule, result, now);
    }

    /** Copia con la calificacion del tribunal. */
    public DefenseRequest withResult(String newResult, String now) {
        return new DefenseRequest(id, student, title, RequestStatus.GRADED,
                schedule, newResult, now);
    }

    /** Copia con el acta firmada. */
    public DefenseRequest withSignedRecord(String now) {
        return new DefenseRequest(id, student, title, RequestStatus.RECORD_SIGNED,
                schedule, result, now);
    }
}
