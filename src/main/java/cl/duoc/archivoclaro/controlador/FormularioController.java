package cl.duoc.archivoclaro.controlador;

import cl.duoc.archivoclaro.App;
import cl.duoc.archivoclaro.config.ConfigVariante;
import cl.duoc.archivoclaro.dao.AccesoDatosException;
import cl.duoc.archivoclaro.modelo.Conservacion;
import cl.duoc.archivoclaro.modelo.DocumentoEncuadernado;
import cl.duoc.archivoclaro.modelo.EstadoTrabajo;
import cl.duoc.archivoclaro.modelo.Fotografia;
import cl.duoc.archivoclaro.modelo.Institucion;
import cl.duoc.archivoclaro.modelo.Resolucion;
import cl.duoc.archivoclaro.modelo.TrabajoDigitalizacion;
import cl.duoc.archivoclaro.modelo.ValidacionException;
import cl.duoc.archivoclaro.repositorio.TrabajoRepository;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Controlador de la vista secundaria: registra un trabajo nuevo o edita
 * uno existente. Valida cada dato antes de enviarlo al Repository y
 * devuelve el resultado al controlador principal.
 */
public class FormularioController {

    @FXML private Label lblTitulo;
    @FXML private TextField txtCodigo;
    @FXML private TextArea txtDescripcion;
    @FXML private DatePicker dpFecha;
    @FXML private ComboBox<String> cmbTipo;
    @FXML private ComboBox<EstadoTrabajo> cmbEstado;
    @FXML private Label lblAyudaEstado;

    @FXML private RadioButton rbInstExistente;
    @FXML private RadioButton rbInstNueva;
    @FXML private ToggleGroup grupoInstitucion;
    @FXML private ComboBox<Institucion> cmbInstitucion;
    @FXML private TextField txtCodInstitucion;
    @FXML private TextField txtNomInstitucion;

    @FXML private VBox panelFotografia;
    @FXML private TextField txtImagenes;
    @FXML private ComboBox<Resolucion> cmbResolucion;
    @FXML private CheckBox chkColor;

    @FXML private VBox panelDocumento;
    @FXML private TextField txtPaginas;
    @FXML private ComboBox<Conservacion> cmbConservacion;

    @FXML private Label lblValorEstimado;
    @FXML private Button btnGuardar;
    @FXML private Button btnCancelar;

    private TrabajoRepository repositorio;
    private TrabajoDigitalizacion original;     // null cuando se registra uno nuevo
    private TrabajoDigitalizacion resultado;    // lo que se devuelve a la vista principal

    @FXML
    private void initialize() {
        cmbTipo.setItems(FXCollections.observableArrayList(Fotografia.TIPO, DocumentoEncuadernado.TIPO));
        cmbResolucion.setItems(FXCollections.observableArrayList(Resolucion.values()));
        cmbConservacion.setItems(FXCollections.observableArrayList(Conservacion.values()));
        dpFecha.setValue(LocalDate.now());

        // RF6: al elegir el tipo solo quedan habilitados sus datos propios
        cmbTipo.valueProperty().addListener((obs, anterior, nuevo) -> actualizarPanelesTipo());
        actualizarPanelesTipo();

        // Institucion existente o nueva
        grupoInstitucion.selectedToggleProperty().addListener((obs, anterior, nuevo) -> actualizarInstitucion());

        // Vista previa del valor a medida que se completan los datos
        txtImagenes.textProperty().addListener((o, a, n) -> actualizarValorEstimado());
        txtPaginas.textProperty().addListener((o, a, n) -> actualizarValorEstimado());
        cmbResolucion.valueProperty().addListener((o, a, n) -> actualizarValorEstimado());
        cmbConservacion.valueProperty().addListener((o, a, n) -> actualizarValorEstimado());
        chkColor.selectedProperty().addListener((o, a, n) -> actualizarValorEstimado());
    }

    /** Modo registro: codigo sugerido editable y estado inicial fijo. */
    public void prepararRegistro(TrabajoRepository repositorio) {
        this.repositorio = repositorio;
        this.original = null;
        lblTitulo.setText("Registrar trabajo de digitalización");
        txtCodigo.setText(repositorio.sugerirCodigo());
        cmbEstado.setItems(FXCollections.observableArrayList(EstadoTrabajo.inicial()));
        cmbEstado.setValue(EstadoTrabajo.inicial());
        cmbEstado.setDisable(true);
        lblAyudaEstado.setText("Todo trabajo nuevo comienza en " + EstadoTrabajo.inicial() + ".");
        cargarInstituciones();
        txtCodInstitucion.setText(repositorio.sugerirCodigoInstitucion());
        if (repositorio.listarInstituciones().isEmpty()) {
            rbInstNueva.setSelected(true);
        }
        actualizarInstitucion();
    }

    /** Modo edicion: carga los datos del trabajo; el codigo y el tipo no se modifican. */
    public void prepararEdicion(TrabajoRepository repositorio, TrabajoDigitalizacion trabajo) {
        this.repositorio = repositorio;
        this.original = trabajo;
        lblTitulo.setText("Editar trabajo " + trabajo.getCodigo());

        txtCodigo.setText(trabajo.getCodigo());
        txtCodigo.setEditable(false);
        txtCodigo.getStyleClass().add("campo-bloqueado");
        txtDescripcion.setText(trabajo.getDescripcion());
        dpFecha.setValue(trabajo.getFechaRegistro());
        cmbTipo.setValue(trabajo.getTipo());
        cmbTipo.setDisable(true);

        // Estados permitidos: con R1 solo el actual y el siguiente
        List<EstadoTrabajo> permitidos = new ArrayList<>();
        if (ConfigVariante.aplica(ConfigVariante.Regla.R1)) {
            permitidos.add(trabajo.getEstado());
            if (trabajo.getEstado().siguiente() != null) {
                permitidos.add(trabajo.getEstado().siguiente());
            }
            lblAyudaEstado.setText("Regla R1: el estado solo puede avanzar al siguiente.");
        } else {
            permitidos.addAll(List.of(EstadoTrabajo.values()));
            lblAyudaEstado.setText("");
        }
        cmbEstado.setItems(FXCollections.observableArrayList(permitidos));
        cmbEstado.setValue(trabajo.getEstado());

        cargarInstituciones();
        cmbInstitucion.setValue(trabajo.getInstitucion());
        txtCodInstitucion.setText(repositorio.sugerirCodigoInstitucion());

        if (trabajo instanceof Fotografia foto) {
            txtImagenes.setText(String.valueOf(foto.getCantidadImagenes()));
            cmbResolucion.setValue(foto.getResolucion());
            chkColor.setSelected(foto.isColor());
        } else if (trabajo instanceof DocumentoEncuadernado doc) {
            txtPaginas.setText(String.valueOf(doc.getPaginas()));
            cmbConservacion.setValue(doc.getConservacion());
        }
        actualizarInstitucion();
        actualizarValorEstimado();
    }

    public TrabajoDigitalizacion getResultado() {
        return resultado;
    }

    // ============================================================ eventos

    @FXML
    private void onGuardar() {
        try {
            TrabajoDigitalizacion trabajo = construirTrabajo();
            if (original == null) {
                repositorio.registrar(trabajo);
            } else {
                repositorio.actualizar(trabajo);
            }
            resultado = trabajo;
            cerrar();
        } catch (ValidacionException e) {
            mostrar(Alert.AlertType.WARNING, "Revise los datos del formulario", e.getMessage());
        } catch (AccesoDatosException e) {
            mostrar(Alert.AlertType.ERROR, "Error de base de datos", e.getMessage());
        }
    }

    @FXML
    private void onCancelar() {
        resultado = null;
        cerrar();
    }

    // ============================================================ validacion y construccion

    /**
     * Lee y valida cada campo. Las reglas de cada dato viven en el modelo
     * (setters y constructores); aqui se validan los campos vacios y la
     * conversion de texto a numero.
     */
    private TrabajoDigitalizacion construirTrabajo() throws ValidacionException {
        String codigo = TrabajoDigitalizacion.validarCodigo(txtCodigo.getText());
        String descripcion = txtDescripcion.getText();
        LocalDate fecha = dpFecha.getValue();
        String tipo = cmbTipo.getValue();
        if (tipo == null) {
            throw new ValidacionException("Seleccione el tipo de trabajo (Fotografía o Documento encuadernado).");
        }
        Institucion institucion = leerInstitucion();
        EstadoTrabajo estado = cmbEstado.getValue();

        if (Fotografia.TIPO.equals(tipo)) {
            int imagenes = leerEntero(txtImagenes, "La cantidad de imágenes");
            if (original == null) {
                return new Fotografia(codigo, descripcion, fecha, institucion,
                        imagenes, cmbResolucion.getValue(), chkColor.isSelected());
            }
            return new Fotografia(codigo, descripcion, fecha, estado, institucion,
                    imagenes, cmbResolucion.getValue(), chkColor.isSelected());
        }
        int paginas = leerEntero(txtPaginas, "La cantidad de páginas");
        if (original == null) {
            return new DocumentoEncuadernado(codigo, descripcion, fecha, institucion,
                    paginas, cmbConservacion.getValue());
        }
        return new DocumentoEncuadernado(codigo, descripcion, fecha, estado, institucion,
                paginas, cmbConservacion.getValue());
    }

    private Institucion leerInstitucion() throws ValidacionException {
        if (rbInstExistente.isSelected()) {
            Institucion seleccionada = cmbInstitucion.getValue();
            if (seleccionada == null) {
                throw new ValidacionException("Seleccione la institución solicitante o elija \"Registrar nueva\".");
            }
            return seleccionada;
        }
        Institucion nueva = new Institucion(txtCodInstitucion.getText(), txtNomInstitucion.getText());
        if (repositorio.existeInstitucion(nueva.getCodigo())) {
            throw new ValidacionException("El código " + nueva.getCodigo()
                    + " ya pertenece a otra institución. Use otro código o selecciónela de la lista.");
        }
        return nueva;
    }

    /** Convierte el texto a entero; si no es un numero, indica que corregir. */
    private int leerEntero(TextField campo, String nombreDato) throws ValidacionException {
        String texto = campo.getText() == null ? "" : campo.getText().trim();
        if (texto.isEmpty()) {
            throw new ValidacionException(nombreDato + " es obligatoria.");
        }
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            throw new ValidacionException(nombreDato + " debe ser un número entero (por ejemplo, 120).");
        }
    }

    // ============================================================ estado de la vista

    private void cargarInstituciones() {
        cmbInstitucion.setItems(FXCollections.observableArrayList(repositorio.listarInstituciones()));
    }

    private void actualizarPanelesTipo() {
        String tipo = cmbTipo.getValue();
        boolean esFoto = Fotografia.TIPO.equals(tipo);
        boolean esDoc = DocumentoEncuadernado.TIPO.equals(tipo);
        panelFotografia.setDisable(!esFoto);
        panelDocumento.setDisable(!esDoc);
        actualizarValorEstimado();
    }

    private void actualizarInstitucion() {
        boolean nueva = rbInstNueva.isSelected();
        cmbInstitucion.setDisable(nueva);
        txtCodInstitucion.setDisable(!nueva);
        txtNomInstitucion.setDisable(!nueva);
    }

    /** Vista previa del valor con los datos ingresados (usa la regla de cada clase del modelo). */
    private void actualizarValorEstimado() {
        String tipo = cmbTipo.getValue();
        try {
            int valor;
            if (Fotografia.TIPO.equals(tipo) && cmbResolucion.getValue() != null) {
                int imagenes = Integer.parseInt(txtImagenes.getText().trim());
                valor = Fotografia.valorPara(imagenes, cmbResolucion.getValue(), chkColor.isSelected());
            } else if (DocumentoEncuadernado.TIPO.equals(tipo) && cmbConservacion.getValue() != null) {
                int paginas = Integer.parseInt(txtPaginas.getText().trim());
                valor = DocumentoEncuadernado.valorPara(paginas, cmbConservacion.getValue());
            } else {
                lblValorEstimado.setText("Valor estimado: —");
                return;
            }
            lblValorEstimado.setText("Valor estimado: " + PrincipalController.formatearPesos(valor));
        } catch (NumberFormatException e) {
            lblValorEstimado.setText("Valor estimado: —");
        }
    }

    private void mostrar(Alert.AlertType tipo, String encabezado, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setHeaderText(encabezado);
        alerta.initOwner(txtCodigo.getScene().getWindow());
        alerta.getDialogPane().getStylesheets().add(getClass().getResource(App.HOJA_ESTILOS).toExternalForm());
        alerta.showAndWait();
    }

    private void cerrar() {
        ((Stage) txtCodigo.getScene().getWindow()).close();
    }
}
