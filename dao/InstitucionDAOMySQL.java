package cl.duoc.archivoclaro.dao;

import cl.duoc.archivoclaro.modelo.Institucion;
import cl.duoc.archivoclaro.modelo.ValidacionException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Implementacion concreta del DAO de instituciones sobre MySQL. */
public class InstitucionDAOMySQL implements IInstitucionDAO {

    private static final String SQL_LISTAR =
            "SELECT codigo, nombre FROM institucion ORDER BY nombre";
    private static final String SQL_INSERTAR =
            "INSERT INTO institucion (codigo, nombre) VALUES (?, ?)";

    @Override
    public List<Institucion> listarTodas() throws AccesoDatosException {
        List<Institucion> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Institucion(rs.getString("codigo"), rs.getString("nombre")));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron leer las instituciones: " + e.getMessage(), e);
        } catch (ValidacionException e) {
            throw new AccesoDatosException("La base de datos contiene una institución inválida: " + e.getMessage(), e);
        }
        return lista;
    }

    @Override
    public void insertar(Institucion institucion) throws AccesoDatosException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
            ps.setString(1, institucion.getCodigo());
            ps.setString(2, institucion.getNombre());
            int filas = ps.executeUpdate();
            if (filas != 1) {
                throw new AccesoDatosException("No se registró la institución " + institucion.getCodigo() + ".");
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo registrar la institución: " + e.getMessage(), e);
        }
    }
}
