package cl.duoc.archivoclaro.dao;

import cl.duoc.archivoclaro.modelo.Conservacion;
import cl.duoc.archivoclaro.modelo.DocumentoEncuadernado;
import cl.duoc.archivoclaro.modelo.EstadoTrabajo;
import cl.duoc.archivoclaro.modelo.Fotografia;
import cl.duoc.archivoclaro.modelo.Institucion;
import cl.duoc.archivoclaro.modelo.Resolucion;
import cl.duoc.archivoclaro.modelo.TrabajoDigitalizacion;
import cl.duoc.archivoclaro.modelo.ValidacionException;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementacion concreta del DAO de trabajos sobre MySQL (IL 3.3 / 3.4).
 * Cada trabajo ocupa una fila en "trabajo" y una fila en la tabla de su tipo
 * ("fotografia" o "documento_encuadernado"). Todas las sentencias son
 * parametrizadas y las escrituras verifican las filas afectadas.
 */
public class TrabajoDAOMySQL implements ITrabajoDAO {

    private static final String SQL_LISTAR =
            "SELECT t.codigo, t.descripcion, t.fecha_registro, e.nombre AS estado, "
            + "       i.codigo AS cod_institucion, i.nombre AS nom_institucion, "
            + "       f.cantidad_imagenes, f.resolucion_dpi, f.color, "
            + "       d.paginas, d.conservacion "
            + "FROM trabajo t "
            + "JOIN estado e ON e.id_estado = t.id_estado "
            + "JOIN institucion i ON i.codigo = t.codigo_institucion "
            + "LEFT JOIN fotografia f ON f.codigo_trabajo = t.codigo "
            + "LEFT JOIN documento_encuadernado d ON d.codigo_trabajo = t.codigo "
            + "ORDER BY t.codigo";

    private static final String SQL_INSERTAR_TRABAJO =
            "INSERT INTO trabajo (codigo, descripcion, fecha_registro, id_estado, codigo_institucion) "
            + "VALUES (?, ?, ?, ?, ?)";
    private static final String SQL_INSERTAR_FOTO =
            "INSERT INTO fotografia (codigo_trabajo, cantidad_imagenes, resolucion_dpi, color) VALUES (?, ?, ?, ?)";
    private static final String SQL_INSERTAR_DOC =
            "INSERT INTO documento_encuadernado (codigo_trabajo, paginas, conservacion) VALUES (?, ?, ?)";

    private static final String SQL_ACTUALIZAR_TRABAJO =
            "UPDATE trabajo SET descripcion = ?, fecha_registro = ?, id_estado = ?, codigo_institucion = ? "
            + "WHERE codigo = ?";
    private static final String SQL_ACTUALIZAR_FOTO =
            "UPDATE fotografia SET cantidad_imagenes = ?, resolucion_dpi = ?, color = ? WHERE codigo_trabajo = ?";
    private static final String SQL_ACTUALIZAR_DOC =
            "UPDATE documento_encuadernado SET paginas = ?, conservacion = ? WHERE codigo_trabajo = ?";

    private static final String SQL_ACTUALIZAR_ESTADO =
            "UPDATE trabajo SET id_estado = ? WHERE codigo = ?";

    // fotografia y documento_encuadernado se eliminan en cascada (ON DELETE CASCADE)
    private static final String SQL_ELIMINAR =
            "DELETE FROM trabajo WHERE codigo = ?";

    // ------------------------------------------------------------------ consulta

    @Override
    public List<TrabajoDigitalizacion> listarTodos() throws AccesoDatosException {
        List<TrabajoDigitalizacion> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron leer los trabajos: " + e.getMessage(), e);
        } catch (ValidacionException e) {
            throw new AccesoDatosException("La base de datos contiene un trabajo inválido: " + e.getMessage(), e);
        }
        return lista;
    }

    /** Convierte la fila actual del ResultSet en el objeto del subtipo que corresponde. */
    private TrabajoDigitalizacion mapear(ResultSet rs) throws SQLException, ValidacionException {
        String codigo = rs.getString("codigo");
        String descripcion = rs.getString("descripcion");
        java.time.LocalDate fecha = rs.getDate("fecha_registro").toLocalDate();
        EstadoTrabajo estado = EstadoTrabajo.desdeEtiqueta(rs.getString("estado"));
        Institucion institucion = new Institucion(rs.getString("cod_institucion"), rs.getString("nom_institucion"));

        int dpi = rs.getInt("resolucion_dpi");
        if (!rs.wasNull()) {
            return new Fotografia(codigo, descripcion, fecha, estado, institucion,
                    rs.getInt("cantidad_imagenes"), Resolucion.desdeDpi(dpi), rs.getBoolean("color"));
        }
        String conservacion = rs.getString("conservacion");
        if (conservacion != null) {
            return new DocumentoEncuadernado(codigo, descripcion, fecha, estado, institucion,
                    rs.getInt("paginas"), Conservacion.desdeEtiqueta(conservacion));
        }
        throw new ValidacionException("El trabajo " + codigo + " no tiene datos de tipo.");
    }

    // ------------------------------------------------------------------ insercion

    @Override
    public void insertar(TrabajoDigitalizacion trabajo) throws AccesoDatosException {
        Connection con = null;
        try {
            con = ConexionBD.obtenerConexion();
            con.setAutoCommit(false);   // trabajo + tipo se guardan juntos o no se guarda nada

            try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR_TRABAJO)) {
                ps.setString(1, trabajo.getCodigo());
                ps.setString(2, trabajo.getDescripcion());
                ps.setDate(3, Date.valueOf(trabajo.getFechaRegistro()));
                ps.setInt(4, idEstado(trabajo.getEstado()));
                ps.setString(5, trabajo.getInstitucion().getCodigo());
                verificarFilas(ps.executeUpdate(), "registrar el trabajo " + trabajo.getCodigo());
            }

            if (trabajo instanceof Fotografia foto) {
                try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR_FOTO)) {
                    ps.setString(1, foto.getCodigo());
                    ps.setInt(2, foto.getCantidadImagenes());
                    ps.setInt(3, foto.getResolucion().getDpi());
                    ps.setBoolean(4, foto.isColor());
                    verificarFilas(ps.executeUpdate(), "registrar los datos de la fotografía");
                }
            } else if (trabajo instanceof DocumentoEncuadernado doc) {
                try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR_DOC)) {
                    ps.setString(1, doc.getCodigo());
                    ps.setInt(2, doc.getPaginas());
                    ps.setString(3, doc.getConservacion().getEtiqueta());
                    verificarFilas(ps.executeUpdate(), "registrar los datos del documento");
                }
            }
            con.commit();
        } catch (SQLException e) {
            deshacer(con);
            throw new AccesoDatosException("No se pudo registrar el trabajo: " + e.getMessage(), e);
        } catch (AccesoDatosException e) {
            deshacer(con);
            throw e;
        } finally {
            ConexionBD.cerrar(con);
        }
    }

    // ------------------------------------------------------------------ actualizacion

    @Override
    public void actualizar(TrabajoDigitalizacion trabajo) throws AccesoDatosException {
        Connection con = null;
        try {
            con = ConexionBD.obtenerConexion();
            con.setAutoCommit(false);

            try (PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_TRABAJO)) {
                ps.setString(1, trabajo.getDescripcion());
                ps.setDate(2, Date.valueOf(trabajo.getFechaRegistro()));
                ps.setInt(3, idEstado(trabajo.getEstado()));
                ps.setString(4, trabajo.getInstitucion().getCodigo());
                ps.setString(5, trabajo.getCodigo());
                verificarFilas(ps.executeUpdate(), "actualizar el trabajo " + trabajo.getCodigo());
            }

            if (trabajo instanceof Fotografia foto) {
                try (PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_FOTO)) {
                    ps.setInt(1, foto.getCantidadImagenes());
                    ps.setInt(2, foto.getResolucion().getDpi());
                    ps.setBoolean(3, foto.isColor());
                    ps.setString(4, foto.getCodigo());
                    verificarFilas(ps.executeUpdate(), "actualizar los datos de la fotografía");
                }
            } else if (trabajo instanceof DocumentoEncuadernado doc) {
                try (PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_DOC)) {
                    ps.setInt(1, doc.getPaginas());
                    ps.setString(2, doc.getConservacion().getEtiqueta());
                    ps.setString(3, doc.getCodigo());
                    verificarFilas(ps.executeUpdate(), "actualizar los datos del documento");
                }
            }
            con.commit();
        } catch (SQLException e) {
            deshacer(con);
            throw new AccesoDatosException("No se pudo actualizar el trabajo: " + e.getMessage(), e);
        } catch (AccesoDatosException e) {
            deshacer(con);
            throw e;
        } finally {
            ConexionBD.cerrar(con);
        }
    }

    @Override
    public void actualizarEstado(String codigo, EstadoTrabajo nuevoEstado) throws AccesoDatosException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_ESTADO)) {
            ps.setInt(1, idEstado(nuevoEstado));
            ps.setString(2, codigo);
            verificarFilas(ps.executeUpdate(), "cambiar el estado del trabajo " + codigo);
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo cambiar el estado: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ eliminacion

    @Override
    public void eliminar(String codigo) throws AccesoDatosException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ELIMINAR)) {
            ps.setString(1, codigo);
            verificarFilas(ps.executeUpdate(), "eliminar el trabajo " + codigo);
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo eliminar el trabajo: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ auxiliares

    /** En la tabla estado, id_estado coincide con el orden (1 = Registrado ... 4 = Cerrado). */
    private int idEstado(EstadoTrabajo estado) {
        return estado.ordinal() + 1;
    }

    private void verificarFilas(int filas, String accion) throws AccesoDatosException {
        if (filas != 1) {
            throw new AccesoDatosException("No fue posible " + accion + " (filas afectadas: " + filas + ").");
        }
    }

    private void deshacer(Connection con) {
        if (con != null) {
            try {
                con.rollback();
            } catch (SQLException e) {
                System.err.println("No se pudo deshacer la transacción: " + e.getMessage());
            }
        }
    }
}
