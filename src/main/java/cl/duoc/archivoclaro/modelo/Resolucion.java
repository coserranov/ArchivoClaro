package cl.duoc.archivoclaro.modelo;

/**
 * Lista cerrada de resoluciones para Fotografia, con su precio por imagen.
 */
public enum Resolucion {
    DPI_300(300, 300),
    DPI_600(600, 500),
    DPI_1200(1200, 800);

    private final int dpi;
    private final int precioPorImagen;

    Resolucion(int dpi, int precioPorImagen) {
        this.dpi = dpi;
        this.precioPorImagen = precioPorImagen;
    }

    public int getDpi() {
        return dpi;
    }

    public int getPrecioPorImagen() {
        return precioPorImagen;
    }

    public static Resolucion desdeDpi(int dpi) throws ValidacionException {
        for (Resolucion r : values()) {
            if (r.dpi == dpi) {
                return r;
            }
        }
        throw new ValidacionException("La resolución debe ser 300, 600 o 1.200 dpi.");
    }

    @Override
    public String toString() {
        return String.format("%,d dpi", dpi).replace(',', '.');
    }
}
