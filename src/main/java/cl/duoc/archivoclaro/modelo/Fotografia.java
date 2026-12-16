package cl.duoc.archivoclaro.modelo;

import java.time.LocalDate;

/**
 * Tipo Fotografia: cantidad de imagenes (1 a 500), resolucion
 * (300, 600 o 1.200 dpi) y si es a color.
 */
public class Fotografia extends TrabajoDigitalizacion {

    public static final String TIPO = "Fotografía";
    public static final int MIN_IMAGENES = 1;
    public static final int MAX_IMAGENES = 500;
    public static final int RECARGO_COLOR = 100;

    private int cantidadImagenes;
    private Resolucion resolucion;
    private boolean color;

    public Fotografia(String codigo, String descripcion, LocalDate fechaRegistro, Institucion institucion,
                      int cantidadImagenes, Resolucion resolucion, boolean color) throws ValidacionException {
        super(codigo, descripcion, fechaRegistro, institucion);
        setCantidadImagenes(cantidadImagenes);
        setResolucion(resolucion);
        setColor(color);
    }

    public Fotografia(String codigo, String descripcion, LocalDate fechaRegistro, EstadoTrabajo estado,
                      Institucion institucion, int cantidadImagenes, Resolucion resolucion,
                      boolean color) throws ValidacionException {
        super(codigo, descripcion, fechaRegistro, estado, institucion);
        setCantidadImagenes(cantidadImagenes);
        setResolucion(resolucion);
        setColor(color);
    }

    /** C2: precio por imagen segun resolucion, mas $100 por imagen si es a color. */
    @Override
    public int calcularValor() {
        return valorPara(cantidadImagenes, resolucion, color);
    }

    /** Regla de valorizacion del tipo; la reutiliza la vista previa del formulario. */
    public static int valorPara(int cantidadImagenes, Resolucion resolucion, boolean color) {
        int precioImagen = resolucion.getPrecioPorImagen();
        if (color) {
            precioImagen += RECARGO_COLOR;
        }
        return cantidadImagenes * precioImagen;
    }

    @Override
    public String getTipo() {
        return TIPO;
    }

    @Override
    public String getDetalle() {
        return cantidadImagenes + " imágenes, " + resolucion + (color ? ", color" : ", blanco y negro");
    }

    public int getCantidadImagenes() {
        return cantidadImagenes;
    }

    public void setCantidadImagenes(int cantidadImagenes) throws ValidacionException {
        this.cantidadImagenes = validarRango(cantidadImagenes, MIN_IMAGENES, MAX_IMAGENES, "La cantidad de imágenes");
    }

    public Resolucion getResolucion() {
        return resolucion;
    }

    public void setResolucion(Resolucion resolucion) throws ValidacionException {
        if (resolucion == null) {
            throw new ValidacionException("Debe seleccionar una resolución (300, 600 o 1.200 dpi).");
        }
        this.resolucion = resolucion;
    }

    public boolean isColor() {
        return color;
    }

    public void setColor(boolean color) {
        this.color = color;
    }
}
