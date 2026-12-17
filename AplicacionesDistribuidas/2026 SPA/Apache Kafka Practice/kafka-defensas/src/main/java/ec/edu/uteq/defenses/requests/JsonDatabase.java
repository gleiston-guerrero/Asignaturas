package ec.edu.uteq.defenses.requests;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Function;

/**
 * Base de datos simulada con un archivo JSON (data/solicitudes-db.json).
 * Cada transaction() trabaja sobre el estado en memoria y, si termina sin
 * error, escribe el archivo completo de forma atomica: primero en un archivo
 * temporal y luego lo renombra. Asi el archivo nunca queda a medio escribir.
 * Los metodos son synchronized: una transaccion a la vez, como un bloqueo.
 */
public class JsonDatabase {

    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private final Path file;
    private DatabaseState state;

    /** Abre la base de datos; si el archivo no existe, empieza vacia. */
    public JsonDatabase(Path file) {
        this.file = file;
        try {
            if (Files.exists(file)) {
                state = JSON.readValue(file.toFile(), DatabaseState.class);
            } else {
                Files.createDirectories(file.toAbsolutePath().getParent());
                state = new DatabaseState();
                save(state);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo abrir la base de datos " + file, e);
        }
    }

    /**
     * Ejecuta un cambio como una transaccion: trabaja sobre una copia del
     * estado y, solo si no hay error, la guarda en disco y la hace oficial.
     * Si el cambio lanza una excepcion, no se guarda nada.
     */
    public synchronized <T> T transaction(Function<DatabaseState, T> change) {
        DatabaseState copy = JSON.convertValue(state, DatabaseState.class);
        T result = change.apply(copy);
        save(copy);
        state = copy;
        return result;
    }

    /** Lectura sin cambios (devuelve una copia para no alterar el estado). */
    public synchronized DatabaseState snapshot() {
        return JSON.convertValue(state, DatabaseState.class);
    }

    public Path file() {
        return file;
    }

    private void save(DatabaseState newState) {
        try {
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            JSON.writeValue(tmp.toFile(), newState);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la base de datos " + file, e);
        }
    }
}
