package cl.duoc.archivoclaro.modelo;

/**
 * Estados del trabajo (C6), en el orden definido por el caso.
 * Todo trabajo nuevo comienza en REGISTRADO.
 */
public enum EstadoTrabajo {
    REGISTRADO("Registrado"),
    EN_PROCESO("En proceso"),
    LISTO("Listo"),
    CERRADO("Cerrado");

    private final String etiqueta;

    EstadoTrabajo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** Estado inicial de todo registro nuevo. */
    public static EstadoTrabajo inicial() {
        return REGISTRADO;
    }

    /** Siguiente estado en el orden, o null si ya es el ultimo. */
    public EstadoTrabajo siguiente() {
        EstadoTrabajo[] todos = values();
        int pos = ordinal() + 1;
        return pos < todos.length ? todos[pos] : null;
    }

    public boolean esUltimo() {
        return this == values()[values().length - 1];
    }

    /** Busca el estado por su etiqueta (la que se guarda en la base de datos). */
    public static EstadoTrabajo desdeEtiqueta(String etiqueta) {
        for (EstadoTrabajo e : values()) {
            if (e.etiqueta.equalsIgnoreCase(etiqueta)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Estado desconocido: " + etiqueta);
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
