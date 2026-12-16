package cl.duoc.archivoclaro;

import cl.duoc.archivoclaro.controlador.PrincipalController;
import cl.duoc.archivoclaro.dao.AccesoDatosException;
import cl.duoc.archivoclaro.dao.ConexionBD;
import cl.duoc.archivoclaro.dao.InstitucionDAOMySQL;
import cl.duoc.archivoclaro.dao.TrabajoDAOMySQL;
import cl.duoc.archivoclaro.repositorio.TrabajoRepository;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Clase de inicio de JavaFX (IL 2.1). Arma las capas (DAO -> Repository),
 * carga la vista principal y le entrega el Repository a su controlador.
 */
public class App extends Application {

    public static final String HOJA_ESTILOS = "/cl/duoc/archivoclaro/css/estilos.css";

    @Override
    public void start(Stage escenario) {
        try {
            ConexionBD.probarConexion();

            // Las implementaciones concretas se crean solo aqui y se inyectan al Repository
            TrabajoRepository repositorio = new TrabajoRepository(new TrabajoDAOMySQL(), new InstitucionDAOMySQL());
            repositorio.cargar();

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/cl/duoc/archivoclaro/vistas/principal.fxml"));
            Parent raiz = loader.load();
            PrincipalController controlador = loader.getController();
            controlador.setRepositorio(repositorio);

            Scene escena = new Scene(raiz, 1280, 680);
            escena.getStylesheets().add(getClass().getResource(HOJA_ESTILOS).toExternalForm());
            escenario.setTitle("Archivo Claro · Gestión de trabajos de digitalización");
            escenario.setMinWidth(900);
            escenario.setMinHeight(520);
            escenario.setScene(escena);
            escenario.show();
        } catch (AccesoDatosException e) {
            mostrarErrorInicio("No se pudo conectar con la base de datos", e.getMessage());
        } catch (IOException e) {
            mostrarErrorInicio("No se pudo cargar la vista principal", e.getMessage());
        }
    }

    private void mostrarErrorInicio(String titulo, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle("Archivo Claro");
        alerta.setHeaderText(titulo);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
        Platform.exit();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
