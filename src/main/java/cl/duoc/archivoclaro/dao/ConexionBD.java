package cl.duoc.archivoclaro.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Clase centralizada de conexion (IL 3.2). Todos los parametros de acceso
 * a MySQL estan aqui y en ningun otro lugar del proyecto.
 */
public final class ConexionBD {

    private static final String HOST = "localhost";
    private static final int PUERTO = 3306;
    private static final String BASE_DATOS = "archivo_claro";
    private static final String USUARIO = "root";
    private static final String CLAVE = "";   // cambiar por la clave local de MySQL

    private static final String URL = "jdbc:mysql://" + HOST + ":" + PUERTO + "/" + BASE_DATOS
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Santiago&characterEncoding=UTF-8";

    private ConexionBD() {
    }

    /** Abre una nueva conexion. Quien la pide es responsable de cerrarla. */
    public static Connection obtenerConexion() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, CLAVE);
    }

    /** Cierra la conexion si esta abierta; se usa en bloques finally. */
    public static void cerrar(Connection conexion) {
        if (conexion != null) {
            try {
                conexion.close();
            } catch (SQLException e) {
                System.err.println("No se pudo cerrar la conexión: " + e.getMessage());
            }
        }
    }

    /** Verifica al iniciar la aplicacion que la base de datos responde. */
    public static void probarConexion() throws AccesoDatosException {
        try (Connection con = obtenerConexion()) {
            if (!con.isValid(3)) {
                throw new AccesoDatosException("La conexión con MySQL no es válida.");
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo conectar a la base de datos '" + BASE_DATOS
                    + "' en " + HOST + ":" + PUERTO + ".\nRevise que MySQL esté iniciado, que se haya ejecutado "
                    + "sql/archivo_claro.sql y que el usuario y la clave de ConexionBD sean correctos.\n\nDetalle: "
                    + e.getMessage(), e);
        }
    }
}
