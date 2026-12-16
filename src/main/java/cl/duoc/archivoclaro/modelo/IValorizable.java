package cl.duoc.archivoclaro.modelo;

/**
 * Contrato comun (C3): todo trabajo que pueda valorizarse
 * debe saber calcular su valor en pesos.
 */
public interface IValorizable {

    /** Valor del trabajo en pesos chilenos, segun la regla propia de cada tipo. */
    int calcularValor();
}
