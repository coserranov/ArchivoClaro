package cl.duoc.archivoclaro.dao;

/**
 * Error de la capa de persistencia. Envuelve la SQLException para que
 * el controlador no dependa de clases de JDBC.
 */
public class AccesoDatosException extends Exception {

    public AccesoDatosException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }

    public AccesoDatosException(String mensaje) {
        super(mensaje);
    }
}
