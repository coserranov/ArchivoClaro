package cl.duoc.archivoclaro.modelo;

/**
 * Lista cerrada del estado de conservacion de un documento encuadernado.
 */
public enum Conservacion {
    NORMAL("Normal", 0),
    DELICADA("Delicada", 5000);

    private final String etiqueta;
    private final int recargo;

    Conservacion(String etiqueta, int recargo) {
        this.etiqueta = etiqueta;
        this.recargo = recargo;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public int getRecargo() {
        return recargo;
    }

    public static Conservacion desdeEtiqueta(String etiqueta) throws ValidacionException {
        for (Conservacion c : values()) {
            if (c.etiqueta.equalsIgnoreCase(etiqueta)) {
                return c;
            }
        }
        throw new ValidacionException("La conservación debe ser Normal o Delicada.");
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
