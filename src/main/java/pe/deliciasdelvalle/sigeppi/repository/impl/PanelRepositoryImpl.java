package pe.deliciasdelvalle.sigeppi.repository.impl;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import pe.deliciasdelvalle.sigeppi.repository.PanelRepository;

/** Consultas del panel de inicio. idTienda = null significa todas las tiendas. */
public class PanelRepositoryImpl implements PanelRepository {

    private static final String FILTRO_TIENDA = " AND (CAST(? AS INTEGER) IS NULL OR p.tie_id = ?) ";

    @Override
    public Map<String, Object> ventasDelDia(Integer idTienda) throws SQLException {
        return JdbcUtil.uno("SELECT COALESCE(SUM(c.com_total), 0) AS total, COUNT(*) AS cantidad "
                + "FROM tb_comprobante c JOIN tb_pedido p ON p.ped_id = c.ped_id "
                + "WHERE c.com_fecha_emision >= CURRENT_DATE" + FILTRO_TIENDA, idTienda, idTienda);
    }

    @Override
    public Map<String, Object> ventasDelMes(Integer idTienda) throws SQLException {
        return JdbcUtil.uno("SELECT COALESCE(SUM(c.com_total), 0) AS total, COUNT(*) AS cantidad, "
                + "COALESCE(AVG(c.com_total), 0) AS promedio "
                + "FROM tb_comprobante c JOIN tb_pedido p ON p.ped_id = c.ped_id "
                + "WHERE c.com_fecha_emision >= DATE_TRUNC('month', CURRENT_DATE)" + FILTRO_TIENDA, idTienda, idTienda);
    }

    @Override
    public List<Map<String, Object>> pedidosPorEstado(Integer idTienda) throws SQLException {
        return JdbcUtil.lista("SELECT e.estado, COUNT(p.ped_id) AS cantidad "
                + "FROM (VALUES (1, 'REGISTRADO'), (2, 'EN_PRODUCCION'), (3, 'LISTO_ENTREGA'), (4, 'ENTREGADO')) AS e(orden, estado) "
                + "LEFT JOIN tb_pedido p ON p.ped_estado = e.estado" + FILTRO_TIENDA.replace(" AND", " AND")
                + "GROUP BY e.orden, e.estado ORDER BY e.orden", idTienda, idTienda);
    }

    @Override
    public List<Map<String, Object>> ventasPorTiendaMes() throws SQLException {
        return JdbcUtil.lista("SELECT t.tie_nombre AS tienda, COALESCE(SUM(c.com_total), 0) AS total, COUNT(c.com_id) AS cantidad "
                + "FROM tb_tienda t LEFT JOIN tb_pedido p ON p.tie_id = t.tie_id "
                + "LEFT JOIN tb_comprobante c ON c.ped_id = p.ped_id AND c.com_fecha_emision >= DATE_TRUNC('month', CURRENT_DATE) "
                + "WHERE t.tie_estado GROUP BY t.tie_nombre ORDER BY total DESC");
    }

    @Override
    public List<Map<String, Object>> ventasUltimosDias(int dias) throws SQLException {
        return JdbcUtil.lista("SELECT TO_CHAR(d.dia, 'DD/MM') AS dia, COALESCE(SUM(c.com_total), 0) AS total "
                + "FROM GENERATE_SERIES(CURRENT_DATE - (CAST(? AS INTEGER) - 1), CURRENT_DATE, INTERVAL '1 day') AS d(dia) "
                + "LEFT JOIN tb_comprobante c ON CAST(c.com_fecha_emision AS DATE) = CAST(d.dia AS DATE) "
                + "GROUP BY d.dia ORDER BY d.dia", dias);
    }

    @Override
    public List<Map<String, Object>> productosMasVendidosMes(int limite) throws SQLException {
        return JdbcUtil.lista("SELECT pr.pro_nombre AS producto, SUM(d.dpe_cantidad) AS unidades, SUM(d.dpe_subtotal) AS total "
                + "FROM tb_detalle_pedido d JOIN tb_pedido p ON p.ped_id = d.ped_id JOIN tb_producto pr ON pr.pro_id = d.pro_id "
                + "WHERE p.ped_fecha_registro >= DATE_TRUNC('month', CURRENT_DATE) "
                + "GROUP BY pr.pro_nombre ORDER BY unidades DESC LIMIT ?", limite);
    }

    @Override
    public List<Map<String, Object>> insumosBajoMinimo() throws SQLException {
        return JdbcUtil.lista("SELECT ins_nombre AS insumo, ins_unidad AS unidad, ins_stock_actual AS stock, "
                + "ins_stock_minimo AS minimo FROM tb_insumo WHERE ins_stock_actual < ins_stock_minimo ORDER BY ins_nombre");
    }

    @Override
    public List<Map<String, Object>> lotesPorVencer(int dias) throws SQLException {
        return JdbcUtil.lista("SELECT l.lot_codigo AS lote, i.ins_nombre AS insumo, i.ins_unidad AS unidad, "
                + "l.lot_cantidad_disponible AS disponible, TO_CHAR(l.lot_fecha_vencimiento, 'DD/MM/YYYY') AS vence, "
                + "(l.lot_fecha_vencimiento - CURRENT_DATE) AS dias "
                + "FROM tb_lote_insumo l JOIN tb_insumo i ON i.ins_id = l.ins_id "
                + "WHERE l.lot_cantidad_disponible > 0 AND l.lot_fecha_vencimiento <= CURRENT_DATE + CAST(? AS INTEGER) "
                + "ORDER BY l.lot_fecha_vencimiento", dias);
    }

    @Override
    public int solicitudesPendientes() throws SQLException {
        Object n = JdbcUtil.uno("SELECT COUNT(*) AS n FROM tb_solicitud_compra WHERE sol_estado = 'PENDIENTE'").get("n");
        return n == null ? 0 : ((Number) n).intValue();
    }

    @Override
    public List<Map<String, Object>> pedidosEspecialesProximos(Integer idTienda, int dias) throws SQLException {
        return JdbcUtil.lista("SELECT p.ped_id AS id, c.cli_nombres AS cliente, TO_CHAR(p.ped_fecha_entrega, 'DD/MM/YYYY') AS entrega, "
                + "p.ped_estado AS estado, t.tie_nombre AS tienda "
                + "FROM tb_pedido p JOIN tb_cliente c ON c.cli_id = p.cli_id JOIN tb_tienda t ON t.tie_id = p.tie_id "
                + "WHERE p.ped_tipo = 'ESPECIAL' AND p.ped_estado <> 'ENTREGADO' "
                + "AND p.ped_fecha_entrega <= CURRENT_DATE + CAST(? AS INTEGER)" + FILTRO_TIENDA
                + "ORDER BY p.ped_fecha_entrega", dias, idTienda, idTienda);
    }

    // ------------------------------------------------------------ dashboard de almacén
    @Override
    public List<Map<String, Object>> coberturaStock() throws SQLException {
        return JdbcUtil.lista("SELECT ins_nombre AS insumo, ins_unidad AS unidad, ins_stock_actual AS stock, "
                + "ins_stock_minimo AS minimo, "
                + "CASE WHEN ins_stock_minimo <= 0 THEN 200 "
                + "     ELSE LEAST(200, ROUND(ins_stock_actual * 100 / ins_stock_minimo)) END AS pct "
                + "FROM tb_insumo ORDER BY pct, ins_nombre");
    }

    @Override
    public Map<String, Object> valorInventario() throws SQLException {
        return JdbcUtil.uno("SELECT COALESCE(SUM(lot_cantidad_disponible * lot_costo_unitario), 0) AS total, "
                + "COUNT(*) AS lotes FROM tb_lote_insumo WHERE lot_cantidad_disponible > 0");
    }

    @Override
    public List<Map<String, Object>> movimientosPorDia(int dias) throws SQLException {
        return JdbcUtil.lista("SELECT TO_CHAR(d.dia, 'DD/MM') AS dia, "
                + "COALESCE(SUM(CASE WHEN m.mov_tipo = 'INGRESO' THEN m.mov_cantidad * l.lot_costo_unitario END), 0) AS ingresos, "
                + "COALESCE(SUM(CASE WHEN m.mov_tipo = 'SALIDA' THEN m.mov_cantidad * l.lot_costo_unitario END), 0) AS salidas "
                + "FROM GENERATE_SERIES(CURRENT_DATE - (CAST(? AS INTEGER) - 1), CURRENT_DATE, INTERVAL '1 day') AS d(dia) "
                + "LEFT JOIN tb_movimiento_insumo m ON CAST(m.mov_fecha AS DATE) = CAST(d.dia AS DATE) "
                + "LEFT JOIN tb_lote_insumo l ON l.lot_id = m.lot_id "
                + "GROUP BY d.dia ORDER BY d.dia", dias);
    }

    @Override
    public List<Map<String, Object>> lotesPorRangoVencimiento() throws SQLException {
        return JdbcUtil.lista("SELECT r.rango, r.clave, COUNT(l.lot_id) AS cantidad, "
                + "COALESCE(SUM(l.lot_cantidad_disponible * l.lot_costo_unitario), 0) AS valor "
                + "FROM (VALUES (1, 'VENCIDOS', 'Vencidos', -100000, -1), (2, 'PROX_7', 'Vencen en 7 días', 0, 7), "
                + "             (3, 'PROX_30', 'Vencen en 8 a 30 días', 8, 30), (4, 'VIGENTES', 'Más de 30 días', 31, 100000)) "
                + "     AS r(orden, clave, rango, desde, hasta) "
                + "LEFT JOIN tb_lote_insumo l ON l.lot_cantidad_disponible > 0 "
                + "     AND (l.lot_fecha_vencimiento - CURRENT_DATE) BETWEEN r.desde AND r.hasta "
                + "GROUP BY r.orden, r.clave, r.rango ORDER BY r.orden");
    }

    @Override
    public List<Map<String, Object>> insumosMasConsumidos(int dias, int limite) throws SQLException {
        return JdbcUtil.lista("SELECT i.ins_nombre AS insumo, i.ins_unidad AS unidad, SUM(m.mov_cantidad) AS cantidad, "
                + "SUM(m.mov_cantidad * l.lot_costo_unitario) AS costo "
                + "FROM tb_movimiento_insumo m JOIN tb_lote_insumo l ON l.lot_id = m.lot_id JOIN tb_insumo i ON i.ins_id = l.ins_id "
                + "WHERE m.mov_tipo = 'SALIDA' AND m.mov_fecha >= CURRENT_DATE - CAST(? AS INTEGER) "
                + "GROUP BY i.ins_nombre, i.ins_unidad ORDER BY costo DESC LIMIT ?", dias, limite);
    }

    // ------------------------------------------------------------ dashboard de producción
    @Override
    public Map<String, Object> resumenProduccion() throws SQLException {
        return JdbcUtil.uno("SELECT "
                + "(SELECT COUNT(*) FROM tb_orden_produccion WHERE ord_estado = 'EN_PROCESO') AS en_proceso, "
                + "(SELECT COUNT(*) FROM tb_orden_produccion WHERE ord_estado = 'TERMINADA' "
                + "    AND ord_fecha_produccion >= DATE_TRUNC('month', CURRENT_DATE)) AS terminadas_mes, "
                + "(SELECT COUNT(*) FROM tb_pedido WHERE ped_estado = 'REGISTRADO') AS por_planificar, "
                + "(SELECT COALESCE(SUM(d.dor_cantidad), 0) FROM tb_detalle_orden d "
                + "    JOIN tb_orden_produccion o ON o.ord_id = d.ord_id WHERE o.ord_estado = 'EN_PROCESO') AS unidades_en_proceso");
    }

    @Override
    public List<Map<String, Object>> ordenesPorDia(int dias) throws SQLException {
        return JdbcUtil.lista("SELECT TO_CHAR(d.dia, 'DD/MM') AS dia, COUNT(o.ord_id) AS total "
                + "FROM GENERATE_SERIES(CURRENT_DATE - (CAST(? AS INTEGER) - 1), CURRENT_DATE, INTERVAL '1 day') AS d(dia) "
                + "LEFT JOIN tb_orden_produccion o ON o.ord_fecha_produccion = CAST(d.dia AS DATE) "
                + "GROUP BY d.dia ORDER BY d.dia", dias);
    }
}
