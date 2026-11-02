package pe.deliciasdelvalle.sigeppi.repository.impl;

import pe.deliciasdelvalle.sigeppi.modelo.InventarioFiltro;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import pe.deliciasdelvalle.sigeppi.repository.MovimientoRepository;
import pe.deliciasdelvalle.sigeppi.modelo.MovimientoInsumo;
import pe.deliciasdelvalle.sigeppi.util.ConexionBDSingleton;

public class MovimientoRepositoryImpl implements MovimientoRepository {

    @Override
    public void insertar(Connection cn, MovimientoInsumo m) throws SQLException {
        String sql = "INSERT INTO tb_movimiento_insumo (mov_tipo, mov_cantidad, mov_motivo, lot_id, ord_id, usu_id) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, m.getTipo());
            ps.setDouble(2, m.getCantidad());
            ps.setString(3, m.getMotivo());
            ps.setInt(4, m.getIdLote());
            if (m.getIdOrden() == null) {
                ps.setNull(5, Types.INTEGER);
            } else {
                ps.setInt(5, m.getIdOrden());
            }
            ps.setInt(6, m.getIdUsuario());
            ps.executeUpdate();
        }
    }

    @Override
    public List<MovimientoInsumo> listarSalidas(LocalDate desde, LocalDate hasta) throws SQLException {
        String sql = "SELECT mov_id, mov_cantidad, mov_motivo, lot_id, ord_id, usu_id, mov_fecha "
                   + "FROM tb_movimiento_insumo WHERE mov_tipo = 'SALIDA' "
                   + "AND mov_fecha >= ? AND mov_fecha < ? ORDER BY mov_fecha DESC";
        List<MovimientoInsumo> lista = new ArrayList<>();
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(desde));
            ps.setDate(2, Date.valueOf(hasta.plusDays(1)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MovimientoInsumo m = new MovimientoInsumo();
                    m.setIdMovimiento(rs.getInt("mov_id"));
                    m.setTipo("SALIDA");
                    m.setCantidad(rs.getDouble("mov_cantidad"));
                    m.setMotivo(rs.getString("mov_motivo"));
                    m.setIdLote(rs.getInt("lot_id"));
                    int idOrden = rs.getInt("ord_id");
                    m.setIdOrden(rs.wasNull() ? null : idOrden);
                    m.setIdUsuario(rs.getInt("usu_id"));
                    m.setFecha(rs.getTimestamp("mov_fecha").toLocalDateTime());
                    lista.add(m);
                }
            }
        }
        return lista;
    }

    @Override
    public List<MovimientoInsumo> buscarSalidas(InventarioFiltro f) throws SQLException {
        ConsultaSqlBuilder q = new ConsultaSqlBuilder()
                .y(true, "m.mov_tipo = 'SALIDA'")
                .y(f.getDesde() != null, "m.mov_fecha >= ?", f.getDesde() == null ? null : Date.valueOf(f.getDesde()))
                .y(f.getHasta() != null, "m.mov_fecha < ?", f.getHasta() == null ? null : Date.valueOf(f.getHasta().plusDays(1)))
                .y(f.getIdInsumo() != null, "l.ins_id = ?", f.getIdInsumo())
                .y(f.getIdOrden() != null, "m.ord_id = ?", f.getIdOrden())
                .y(f.getPerecible() != null, "i.ins_perecible = ?", f.getPerecible())
                .like(f.getTexto(), "l.lot_codigo", "i.ins_nombre", "m.mov_motivo", "m.ord_id");
        String sql = "SELECT m.mov_id, m.mov_cantidad, m.mov_motivo, m.lot_id, m.ord_id, m.usu_id, m.mov_fecha, "
                   + "l.lot_codigo, l.lot_costo_unitario, i.ins_nombre, i.ins_unidad, "
                   + "(u.usu_nombres || ' ' || u.usu_apellidos) AS usuario "
                   + "FROM tb_movimiento_insumo m JOIN tb_lote_insumo l ON l.lot_id = m.lot_id "
                   + "JOIN tb_insumo i ON i.ins_id = l.ins_id JOIN tb_usuario u ON u.usu_id = m.usu_id"
                   + q.where() + "ORDER BY m.mov_fecha DESC, m.mov_id DESC LIMIT 1000";
        List<MovimientoInsumo> lista = new ArrayList<>();
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            q.asignar(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MovimientoInsumo m = new MovimientoInsumo();
                    m.setIdMovimiento(rs.getInt("mov_id"));
                    m.setTipo("SALIDA");
                    m.setCantidad(rs.getDouble("mov_cantidad"));
                    m.setMotivo(rs.getString("mov_motivo"));
                    m.setIdLote(rs.getInt("lot_id"));
                    int idOrden = rs.getInt("ord_id");
                    m.setIdOrden(rs.wasNull() ? null : idOrden);
                    m.setIdUsuario(rs.getInt("usu_id"));
                    m.setFecha(rs.getTimestamp("mov_fecha").toLocalDateTime());
                    m.setCodigoLote(rs.getString("lot_codigo"));
                    m.setCostoUnitario(rs.getDouble("lot_costo_unitario"));
                    m.setNombreInsumo(rs.getString("ins_nombre"));
                    m.setUnidad(rs.getString("ins_unidad"));
                    m.setNombreUsuario(rs.getString("usuario"));
                    lista.add(m);
                }
            }
        }
        return lista;
    }
}
