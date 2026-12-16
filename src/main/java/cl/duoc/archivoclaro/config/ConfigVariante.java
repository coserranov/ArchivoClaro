package cl.duoc.archivoclaro.config;

/**
 * Variante sorteada por el docente para la pareja.
 *
 * IMPORTANTE: cambiar REGLA_ASIGNADA por la regla que les toco (R1, R2, R3 o R4).
 * Los requisitos de interfaz I1 a I4 estan todos implementados en la vista
 * principal (tema, estado por color, filtro por tipo e indicadores), por lo
 * que cumplen cualquiera de ellos sin cambiar nada.
 */
public final class ConfigVariante {

    /** Reglas de negocio adicionales del documento de caso. */
    public enum Regla {
        R1("R1 · Avance de estado"),
        R2("R2 · Máximo 5 trabajos por institución"),
        R3("R3 · Capacidad por tipo (8 activos)"),
        R4("R4 · Descuento por cantidad (10 %)");

        private final String descripcion;

        Regla(String descripcion) {
            this.descripcion = descripcion;
        }

        public String getDescripcion() {
            return descripcion;
        }
    }

    /** >>> Regla asignada a la pareja <<< */
    public static final Regla REGLA_ASIGNADA = Regla.R1;

    // Limites de la ficha del caso Archivo Claro
    public static final int MAX_TRABAJOS_POR_INSTITUCION = 5;   // R2
    public static final int CAPACIDAD_ACTIVOS_POR_TIPO = 8;     // R3
    public static final int MINIMO_PARA_DESCUENTO = 3;          // R4
    public static final double PORCENTAJE_DESCUENTO = 10.0;     // R4

    private ConfigVariante() {
    }

    public static boolean aplica(Regla regla) {
        return REGLA_ASIGNADA == regla;
    }
}
