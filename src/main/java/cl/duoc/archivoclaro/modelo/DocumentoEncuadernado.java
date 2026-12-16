package cl.duoc.archivoclaro.modelo;

import java.time.LocalDate;

/**
 * Tipo Documento encuadernado: paginas (1 a 500) y conservacion (normal o delicada).
 */
public class DocumentoEncuadernado extends TrabajoDigitalizacion {

    public static final String TIPO = "Documento encuadernado";
    public static final int MIN_PAGINAS = 1;
    public static final int MAX_PAGINAS = 500;
    public static final int PRECIO_POR_PAGINA = 150;

    private int paginas;
    private Conservacion conservacion;

    public DocumentoEncuadernado(String codigo, String descripcion, LocalDate fechaRegistro, Institucion institucion,
                                 int paginas, Conservacion conservacion) throws ValidacionException {
        super(codigo, descripcion, fechaRegistro, institucion);
        setPaginas(paginas);
        setConservacion(conservacion);
    }

    public DocumentoEncuadernado(String codigo, String descripcion, LocalDate fechaRegistro, EstadoTrabajo estado,
                                 Institucion institucion, int paginas,
                                 Conservacion conservacion) throws ValidacionException {
        super(codigo, descripcion, fechaRegistro, estado, institucion);
        setPaginas(paginas);
        setConservacion(conservacion);
    }

    /** C2: $150 por pagina, mas $5.000 si la conservacion es delicada. */
    @Override
    public int calcularValor() {
        return valorPara(paginas, conservacion);
    }

    /** Regla de valorizacion del tipo; la reutiliza la vista previa del formulario. */
    public static int valorPara(int paginas, Conservacion conservacion) {
        return paginas * PRECIO_POR_PAGINA + conservacion.getRecargo();
    }

    @Override
    public String getTipo() {
        return TIPO;
    }

    @Override
    public String getDetalle() {
        return paginas + " páginas, conservación " + conservacion.getEtiqueta().toLowerCase();
    }

    public int getPaginas() {
        return paginas;
    }

    public void setPaginas(int paginas) throws ValidacionException {
        this.paginas = validarRango(paginas, MIN_PAGINAS, MAX_PAGINAS, "La cantidad de páginas");
    }

    public Conservacion getConservacion() {
        return conservacion;
    }

    public void setConservacion(Conservacion conservacion) throws ValidacionException {
        if (conservacion == null) {
            throw new ValidacionException("Debe seleccionar la conservación (Normal o Delicada).");
        }
        this.conservacion = conservacion;
    }
}
