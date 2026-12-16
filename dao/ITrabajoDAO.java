package cl.duoc.archivoclaro.dao;

import cl.duoc.archivoclaro.modelo.EstadoTrabajo;
import cl.duoc.archivoclaro.modelo.TrabajoDigitalizacion;

import java.util.List;

/** Contrato de acceso a datos de los trabajos de digitalizacion (IL 2.7). */
public interface ITrabajoDAO {

    List<TrabajoDigitalizacion> listarTodos() throws AccesoDatosException;

    void insertar(TrabajoDigitalizacion trabajo) throws AccesoDatosException;

    void actualizar(TrabajoDigitalizacion trabajo) throws AccesoDatosException;

    void actualizarEstado(String codigo, EstadoTrabajo nuevoEstado) throws AccesoDatosException;

    void eliminar(String codigo) throws AccesoDatosException;
}
