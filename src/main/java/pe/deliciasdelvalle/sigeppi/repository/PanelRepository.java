package pe.deliciasdelvalle.sigeppi.repository;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/** Consultas de resumen para el panel de inicio de cada rol (panel de control gerencial). */
public interface PanelRepository {

    /** idTienda null = todas las tiendas. Devuelve total y cantidad de ventas. */
    Map<String, Object> ventasDelDia(Integer idTienda) throws SQLException;
    Map<String, Object> ventasDelMes(Integer idTienda) throws SQLException;
    List<Map<String, Object>> pedidosPorEstado(Integer idTienda) throws SQLException;
    List<Map<String, Object>> ventasPorTiendaMes() throws SQLException;
    List<Map<String, Object>> ventasUltimosDias(int dias) throws SQLException;
    List<Map<String, Object>> productosMasVendidosMes(int limite) throws SQLException;
    List<Map<String, Object>> insumosBajoMinimo() throws SQLException;
    List<Map<String, Object>> lotesPorVencer(int dias) throws SQLException;
    int solicitudesPendientes() throws SQLException;
    List<Map<String, Object>> pedidosEspecialesProximos(Integer idTienda, int dias) throws SQLException;

    // ------------------------------------------------------------ dashboard de almacén
    /** Insumos con stock, mínimo y % de cobertura (stock / mínimo). */
    List<Map<String, Object>> coberturaStock() throws SQLException;
    /** Valor del inventario (S/) y número de lotes con saldo. */
    Map<String, Object> valorInventario() throws SQLException;
    /** Ingresos y salidas valorizados (S/) por día. */
    List<Map<String, Object>> movimientosPorDia(int dias) throws SQLException;
    /** Lotes con saldo agrupados por situación de vencimiento. */
    List<Map<String, Object>> lotesPorRangoVencimiento() throws SQLException;
    /** Insumos más consumidos en los últimos días (cantidad y costo). */
    List<Map<String, Object>> insumosMasConsumidos(int dias, int limite) throws SQLException;

    // ------------------------------------------------------------ dashboard de producción
    /** Órdenes en proceso, terminadas en el mes, pedidos por planificar y unidades por elaborar. */
    Map<String, Object> resumenProduccion() throws SQLException;
    /** Órdenes registradas por día en los últimos días. */
    List<Map<String, Object>> ordenesPorDia(int dias) throws SQLException;
}
