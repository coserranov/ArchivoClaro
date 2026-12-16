package cl.duoc.archivoclaro.dao;

import cl.duoc.archivoclaro.modelo.Institucion;

import java.util.List;

/** Contrato de acceso a datos de las instituciones solicitantes. */
public interface IInstitucionDAO {

    List<Institucion> listarTodas() throws AccesoDatosException;

    void insertar(Institucion institucion) throws AccesoDatosException;
}
