package cl.duoc.archivoclaro.modelo;

/**
 * Excepcion de negocio: se lanza cuando un dato no cumple una regla
 * (vacio, fuera de rango, formato incorrecto, limite superado, etc.).
 * El mensaje siempre indica que debe corregir el usuario.
 */
public class ValidacionException extends Exception {

    public ValidacionException(String mensaje) {
        super(mensaje);
    }
}
