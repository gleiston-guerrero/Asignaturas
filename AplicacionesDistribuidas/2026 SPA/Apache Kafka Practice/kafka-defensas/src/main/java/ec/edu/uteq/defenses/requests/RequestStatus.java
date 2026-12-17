package ec.edu.uteq.defenses.requests;

/**
 * Estados por los que pasa una solicitud, en este orden obligatorio:
 * REGISTERED -> DATE_ASSIGNED -> GRADED -> RECORD_SIGNED.
 * El servicio rechaza cualquier cambio que no respete el orden.
 */
public enum RequestStatus {
    REGISTERED,     // el estudiante registro la solicitud
    DATE_ASSIGNED,  // el coordinador asigno fecha y aula
    GRADED,         // el tribunal califico la defensa
    RECORD_SIGNED   // el tribunal firmo el acta
}
