package ec.edu.uteq.defenses;

/** Valores compartidos por todos los programas de la practica. */
public final class Config {

    /** Topico donde se publican todos los eventos de las defensas. */
    public static final String TOPIC = "defensas.eventos";

    /** Numero de particiones del topico (unidad de paralelismo). */
    public static final int PARTITIONS = 3;

    private Config() {
    }

    /** Direccion del broker: primer argumento o, si no hay, localhost:9092. */
    public static String bootstrapServers(String[] args)
    {
        return args.length > 0 ? args[0] : "localhost:9092";
    }
}
