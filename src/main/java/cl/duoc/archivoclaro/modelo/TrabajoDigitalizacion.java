package cl.duoc.archivoclaro.modelo;

import java.time.LocalDate;

/**
 * Elemento principal del negocio (C1): clase abstracta con los datos
 * comunes a todos los trabajos. Cada tipo concreto define su propia
 * regla de valorizacion (C2) al implementar IValorizable (C3).
 */
public abstract class TrabajoDigitalizacion implements IValorizable {

    /** Identificador unico (C5): ARC- seguido de cuatro digitos. */
    public static final String FORMATO_CODIGO = "ARC-\\d{4}";
    public static final int MAX_DESCRIPCION = 200;

    private final String codigo;          // no tiene setter: no se modifica una vez registrado
    private String descripcion;
    private LocalDate fechaRegistro;
    private EstadoTrabajo estado;
    private Institucion institucion;      // colaboracion entre objetos (C4)

    /** Constructor para un trabajo nuevo: comienza en el primer estado. */
    protected TrabajoDigitalizacion(String codigo, String descripcion, LocalDate fechaRegistro,
                                    Institucion institucion) throws ValidacionException {
        this(codigo, descripcion, fechaRegistro, EstadoTrabajo.inicial(), institucion);
    }

    /** Constructor completo (sobrecarga): se usa al reconstruir el objeto desde la base de datos. */
    protected TrabajoDigitalizacion(String codigo, String descripcion, LocalDate fechaRegistro,
                                    EstadoTrabajo estado, Institucion institucion) throws ValidacionException {
        this.codigo = validarCodigo(codigo);
        setDescripcion(descripcion);
        setFechaRegistro(fechaRegistro);
        setEstado(estado);
        setInstitucion(institucion);
    }

    // ---------------------------------------------------------------- validaciones

    /** Verifica el formato del codigo y lo devuelve normalizado en mayusculas. */
    public static String validarCodigo(String codigo) throws ValidacionException {
        if (codigo == null || codigo.isBlank()) {
            throw new ValidacionException("El código del trabajo es obligatorio.");
        }
        String limpio = codigo.trim().toUpperCase();
        if (!limpio.matches(FORMATO_CODIGO)) {
            throw new ValidacionException("El código debe tener el formato ARC-0000 (ARC, guion y cuatro dígitos; por ejemplo, ARC-0001).");
        }
        return limpio;
    }

    /** Verifica que un dato numerico este dentro de su rango; lo usan los tipos concretos. */
    protected static int validarRango(int valor, int minimo, int maximo, String nombreDato) throws ValidacionException {
        if (valor < minimo || valor > maximo) {
            throw new ValidacionException(nombreDato + " debe estar entre " + minimo + " y " + maximo + ".");
        }
        return valor;
    }

    // ---------------------------------------------------------------- comportamiento

    /** Nombre del tipo, para mostrar en la tabla (polimorfismo). */
    public abstract String getTipo();

    /** Resumen de los datos propios del tipo (polimorfismo). */
    public abstract String getDetalle();

    /**
     * Sobrecarga de calcularValor(): aplica un porcentaje de descuento
     * sobre el valor propio del tipo. Se usa para la regla R4.
     */
    public int calcularValor(double porcentajeDescuento) {
        if (porcentajeDescuento <= 0) {
            return calcularValor();
        }
        return (int) Math.round(calcularValor() * (1 - porcentajeDescuento / 100.0));
    }

    /** Avanza al siguiente estado del orden definido. */
    public void avanzarEstado() throws ValidacionException {
        EstadoTrabajo siguiente = estado.siguiente();
        if (siguiente == null) {
            throw new ValidacionException("El trabajo " + codigo + " ya está en el último estado (" + estado + ").");
        }
        estado = siguiente;
    }

    public boolean estaActivo() {
        return !estado.esUltimo();
    }

    // ---------------------------------------------------------------- acceso

    public String getCodigo() {
        return codigo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) throws ValidacionException {
        if (descripcion == null || descripcion.isBlank()) {
            throw new ValidacionException("La descripción es obligatoria.");
        }
        if (descripcion.trim().length() > MAX_DESCRIPCION) {
            throw new ValidacionException("La descripción no puede superar " + MAX_DESCRIPCION + " caracteres.");
        }
        this.descripcion = descripcion.trim();
    }

    public LocalDate getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDate fechaRegistro) throws ValidacionException {
        if (fechaRegistro == null) {
            throw new ValidacionException("La fecha de registro es obligatoria.");
        }
        if (fechaRegistro.isAfter(LocalDate.now())) {
            throw new ValidacionException("La fecha de registro no puede ser posterior a hoy.");
        }
        this.fechaRegistro = fechaRegistro;
    }

    public EstadoTrabajo getEstado() {
        return estado;
    }

    public void setEstado(EstadoTrabajo estado) throws ValidacionException {
        if (estado == null) {
            throw new ValidacionException("El estado es obligatorio.");
        }
        this.estado = estado;
    }

    public Institucion getInstitucion() {
        return institucion;
    }

    public void setInstitucion(Institucion institucion) throws ValidacionException {
        if (institucion == null) {
            throw new ValidacionException("Debe seleccionar o registrar una institución solicitante.");
        }
        this.institucion = institucion;
    }

    @Override
    public String toString() {
        return codigo + " (" + getTipo() + ")";
    }
}
