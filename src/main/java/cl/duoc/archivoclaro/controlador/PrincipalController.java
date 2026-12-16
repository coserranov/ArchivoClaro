package cl.duoc.archivoclaro.controlador;

import cl.duoc.archivoclaro.App;
import cl.duoc.archivoclaro.config.ConfigVariante;
import cl.duoc.archivoclaro.dao.AccesoDatosException;
import cl.duoc.archivoclaro.modelo.DocumentoEncuadernado;
import cl.duoc.archivoclaro.modelo.EstadoTrabajo;
import cl.duoc.archivoclaro.modelo.Fotografia;
import cl.duoc.archivoclaro.modelo.TrabajoDigitalizacion;
import cl.duoc.archivoclaro.modelo.ValidacionException;
import cl.duoc.archivoclaro.repositorio.TrabajoRepository;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

/**
 * Controlador de la vista principal (MVC). Muestra la tabla de trabajos,
 * gestiona la busqueda en tiempo real, el filtro por tipo, los indicadores
 * y abre el formulario secundario. Solo se comunica con el Repository.
 */
public class PrincipalController {

    public static final String TODOS = "Todos";
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final NumberFormat FORMATO_PESOS = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"));

    @FXML private TextField txtBuscar;
    @FXML private ComboBox<String> cmbFiltroTipo;
    @FXML private TableView<TrabajoDigitalizacion> tblTrabajos;
    @FXML private TableColumn<TrabajoDigitalizacion, String> colCodigo;
    @FXML private TableColumn<TrabajoDigitalizacion, String> colTipo;
    @FXML private TableColumn<TrabajoDigitalizacion, String> colInstitucion;
    @FXML private TableColumn<TrabajoDigitalizacion, String> colDescripcion;
    @FXML private TableColumn<TrabajoDigitalizacion, String> colDetalle;
    @FXML private TableColumn<TrabajoDigitalizacion, LocalDate> colFecha;
    @FXML private TableColumn<TrabajoDigitalizacion, EstadoTrabajo> colEstado;
    @FXML private TableColumn<TrabajoDigitalizacion, Integer> colValor;
    @FXML private Label lblCantidad;
    @FXML private Label lblTotal;
    @FXML private Label lblMostrando;
    @FXML private Label lblRegla;
    @FXML private Button btnNuevo;
    @FXML private Button btnLimpiar;
    @FXML private Button btnEditar;
    @FXML private Button btnEliminar;
    @FXML private Button btnAvanzar;

    private TrabajoRepository repositorio;

    // Coleccion observable que respalda la tabla (IL 2.5)
    private final ObservableList<TrabajoDigitalizacion> datos = FXCollections.observableArrayList();
    private FilteredList<TrabajoDigitalizacion> datosFiltrados;

    /** Lo llama JavaFX al cargar el FXML: configura el estado inicial de la vista. */
    @FXML
    private void initialize() {
        FORMATO_PESOS.setMaximumFractionDigits(0);
        configurarColumnas();
        configurarFilasPorEstado();

        cmbFiltroTipo.setItems(FXCollections.observableArrayList(TODOS, Fotografia.TIPO, DocumentoEncuadernado.TIPO));
        cmbFiltroTipo.getSelectionModel().select(TODOS);

        datosFiltrados = new FilteredList<>(datos, t -> true);
        SortedList<TrabajoDigitalizacion> ordenados = new SortedList<>(datosFiltrados);
        ordenados.comparatorProperty().bind(tblTrabajos.comparatorProperty());
        tblTrabajos.setItems(ordenados);

        // Busqueda en tiempo real (RF3) combinada con el filtro por tipo (I3)
        txtBuscar.textProperty().addListener((obs, anterior, nuevo) -> aplicarFiltro());
        cmbFiltroTipo.valueProperty().addListener((obs, anterior, nuevo) -> aplicarFiltro());

        // Los botones que requieren seleccion parten deshabilitados
        tblTrabajos.getSelectionModel().selectedItemProperty().addListener((obs, anterior, nuevo) -> actualizarBotones());
        actualizarBotones();

        // Doble clic en una fila abre la edicion
        tblTrabajos.setOnMouseClicked(evento -> {
            if (evento.getButton() == MouseButton.PRIMARY && evento.getClickCount() == 2
                    && tblTrabajos.getSelectionModel().getSelectedItem() != null) {
                onEditar();
            }
        });

        lblRegla.setText("Regla asignada: " + ConfigVariante.REGLA_ASIGNADA.getDescripcion());
    }

    /** Recibe el Repository desde App y muestra los datos cargados. */
    public void setRepositorio(TrabajoRepository repositorio) {
        this.repositorio = repositorio;
        refrescarTabla();
    }

    private void configurarColumnas() {
        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodigo()));
        colTipo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTipo()));
        colInstitucion.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getInstitucion().getNombre()));
        colDescripcion.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescripcion()));
        colDetalle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDetalle()));
        colFecha.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getFechaRegistro()));
        colEstado.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getEstado()));
        colValor.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(repositorio.valorFinal(c.getValue())));

        colFecha.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate fecha, boolean vacia) {
                super.updateItem(fecha, vacia);
                setText(vacia || fecha == null ? null : FORMATO_FECHA.format(fecha));
            }
        });
        colValor.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Integer valor, boolean vacia) {
                super.updateItem(valor, vacia);
                if (vacia || valor == null) {
                    setText(null);
                    return;
                }
                TrabajoDigitalizacion t = getTableRow() == null ? null : getTableRow().getItem();
                boolean descuento = t != null && repositorio.tieneDescuento(t);
                setText(formatearPesos(valor) + (descuento ? "  (−10 %)" : ""));
            }
        });
    }

    /** I2: cada fila recibe una clase CSS segun el estado del trabajo. */
    private void configurarFilasPorEstado() {
        tblTrabajos.setRowFactory(tabla -> new TableRow<>() {
            @Override
            protected void updateItem(TrabajoDigitalizacion trabajo, boolean vacia) {
                super.updateItem(trabajo, vacia);
                getStyleClass().removeAll("estado-registrado", "estado-en-proceso", "estado-listo", "estado-cerrado");
                if (!vacia && trabajo != null) {
                    switch (trabajo.getEstado()) {
                        case REGISTRADO -> getStyleClass().add("estado-registrado");
                        case EN_PROCESO -> getStyleClass().add("estado-en-proceso");
                        case LISTO -> getStyleClass().add("estado-listo");
                        case CERRADO -> getStyleClass().add("estado-cerrado");
                    }
                }
            }
        });
    }

    private void aplicarFiltro() {
        String texto = txtBuscar.getText();
        String tipo = cmbFiltroTipo.getValue();
        datosFiltrados.setPredicate(t -> repositorio.coincide(t, texto, tipo));
        actualizarIndicadores();
    }

    /** Vuelve a copiar la coleccion del Repository a la lista observable. */
    private void refrescarTabla() {
        datos.setAll(repositorio.listarTrabajos());
        tblTrabajos.refresh();   // recalcula valores (R4) y estilos de fila (I2)
        aplicarFiltro();
        actualizarBotones();
    }

    /** I4: cantidad registrada y suma del valor calculado, siempre visibles. */
    private void actualizarIndicadores() {
        lblCantidad.setText(String.valueOf(repositorio.listarTrabajos().size()));
        lblTotal.setText(formatearPesos(repositorio.totalValor()));
        lblMostrando.setText("Mostrando " + datosFiltrados.size() + " de " + datos.size() + " trabajos");
    }

    private void actualizarBotones() {
        TrabajoDigitalizacion sel = tblTrabajos.getSelectionModel().getSelectedItem();
        boolean haySeleccion = sel != null;
        boolean bloqueadoR1 = haySeleccion && ConfigVariante.aplica(ConfigVariante.Regla.R1) && sel.getEstado().esUltimo();
        btnEditar.setDisable(!haySeleccion || bloqueadoR1);
        btnEliminar.setDisable(!haySeleccion || bloqueadoR1);
        btnAvanzar.setDisable(!haySeleccion || sel.getEstado().esUltimo());
    }

    // ============================================================ eventos

    @FXML
    private void onNuevo() {
        abrirFormulario(null);
    }

    @FXML
    private void onEditar() {
        TrabajoDigitalizacion sel = tblTrabajos.getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarAviso("Seleccione un trabajo de la tabla para editarlo.");
            return;
        }
        if (ConfigVariante.aplica(ConfigVariante.Regla.R1) && sel.getEstado().esUltimo()) {
            mostrarAviso("El trabajo " + sel.getCodigo() + " está Cerrado y no puede editarse (regla R1).");
            return;
        }
        abrirFormulario(sel);
    }

    @FXML
    private void onEliminar() {
        TrabajoDigitalizacion sel = tblTrabajos.getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarAviso("Seleccione un trabajo de la tabla para eliminarlo.");
            return;
        }
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar eliminación");
        confirmacion.setHeaderText("¿Eliminar el trabajo " + sel.getCodigo() + "?");
        confirmacion.setContentText(sel.getTipo() + " · " + sel.getInstitucion().getNombre()
                + "\nEsta acción no se puede deshacer.");
        aplicarEstilo(confirmacion);
        Optional<ButtonType> respuesta = confirmacion.showAndWait();
        if (respuesta.isEmpty() || respuesta.get() != ButtonType.OK) {
            return;
        }
        try {
            repositorio.eliminar(sel);
            refrescarTabla();
        } catch (ValidacionException e) {
            mostrarAviso(e.getMessage());
        } catch (AccesoDatosException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    private void onAvanzarEstado() {
        TrabajoDigitalizacion sel = tblTrabajos.getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarAviso("Seleccione un trabajo para avanzar su estado.");
            return;
        }
        try {
            repositorio.avanzarEstado(sel);
            refrescarTabla();
            tblTrabajos.getSelectionModel().select(sel);
        } catch (ValidacionException e) {
            mostrarAviso(e.getMessage());
        } catch (AccesoDatosException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    private void onLimpiarFiltros() {
        txtBuscar.clear();
        cmbFiltroTipo.getSelectionModel().select(TODOS);
    }

    // ============================================================ navegacion

    /**
     * Abre la vista secundaria como ventana modal. Si recibe un trabajo, la
     * abre en modo edicion; si recibe null, en modo registro.
     */
    private void abrirFormulario(TrabajoDigitalizacion trabajo) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/cl/duoc/archivoclaro/vistas/formulario.fxml"));
            Parent raiz = loader.load();
            FormularioController formulario = loader.getController();
            if (trabajo == null) {
                formulario.prepararRegistro(repositorio);
            } else {
                formulario.prepararEdicion(repositorio, trabajo);
            }

            Stage ventana = new Stage();
            ventana.initOwner(tblTrabajos.getScene().getWindow());
            ventana.initModality(Modality.WINDOW_MODAL);
            ventana.setTitle(trabajo == null ? "Registrar trabajo" : "Editar trabajo " + trabajo.getCodigo());
            Scene escena = new Scene(raiz);
            escena.getStylesheets().add(getClass().getResource(App.HOJA_ESTILOS).toExternalForm());
            ventana.setScene(escena);
            ventana.setResizable(false);
            ventana.showAndWait();

            // Dato devuelto por el controlador secundario
            TrabajoDigitalizacion resultado = formulario.getResultado();
            if (resultado != null) {
                refrescarTabla();
                tblTrabajos.getSelectionModel().select(resultado);
                tblTrabajos.scrollTo(resultado);
            }
        } catch (IOException e) {
            mostrarError("No se pudo abrir el formulario: " + e.getMessage());
        }
    }

    // ============================================================ auxiliares

    static String formatearPesos(long valor) {
        return FORMATO_PESOS.format(valor);
    }

    private void mostrarAviso(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.WARNING, mensaje);
        alerta.setHeaderText("No se puede realizar la acción");
        aplicarEstilo(alerta);
        alerta.showAndWait();
    }

    private void mostrarError(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR, mensaje);
        alerta.setHeaderText("Error de base de datos");
        aplicarEstilo(alerta);
        alerta.showAndWait();
    }

    private void aplicarEstilo(Alert alerta) {
        alerta.getDialogPane().getStylesheets().add(getClass().getResource(App.HOJA_ESTILOS).toExternalForm());
    }
}
