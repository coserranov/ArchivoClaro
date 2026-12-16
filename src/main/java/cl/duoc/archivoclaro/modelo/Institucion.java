package cl.duoc.archivoclaro.modelo;

import java.util.Objects;

/**
 * Entidad relacionada (C4): institucion solicitante.
 * Una institucion puede tener varios trabajos asociados (uno a muchos).
 */
public class Institucion {

    /** Formato del codigo ficticio de institucion: INS- y tres digitos. */
    public static final String FORMATO_CODIGO = "INS-\\d{3}";

    private String codigo;
    private String nombre;

    public Institucion(String codigo, String nombre) throws ValidacionException {
        setCodigo(codigo);
        setNombre(nombre);
    }

    public String getCodigo() {
        return codigo;
    }

    private void setCodigo(String codigo) throws ValidacionException {
        if (codigo == null || codigo.isBlank()) {
            throw new ValidacionException("El código de la institución es obligatorio.");
        }
        String limpio = codigo.trim().toUpperCase();
        if (!limpio.matches(FORMATO_CODIGO)) {
            throw new ValidacionException("El código de la institución debe tener el formato INS-000 (por ejemplo, INS-001).");
        }
        this.codigo = limpio;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) throws ValidacionException {
        if (nombre == null || nombre.isBlank()) {
            throw new ValidacionException("El nombre de la institución es obligatorio.");
        }
        if (nombre.trim().length() > 100) {
            throw new ValidacionException("El nombre de la institución no puede superar 100 caracteres.");
        }
        this.nombre = nombre.trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Institucion)) return false;
        return codigo.equals(((Institucion) o).codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo);
    }

    /** Se usa para mostrar la institucion en el ComboBox del formulario. */
    @Override
    public String toString() {
        return codigo + " - " + nombre;
    }
}
