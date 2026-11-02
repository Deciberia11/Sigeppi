package pe.deliciasdelvalle.sigeppi.repository;

import pe.deliciasdelvalle.sigeppi.modelo.ConsumoInsumoDTO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import pe.deliciasdelvalle.sigeppi.modelo.InventarioFiltro;
import pe.deliciasdelvalle.sigeppi.modelo.ReporteVentaDTO;

public interface ReporteRepository {

    /** idTienda = 0 significa todas las tiendas. */
    List<ReporteVentaDTO> ventasPorTiendaYFechas(int idTienda, LocalDate desde, LocalDate hasta) throws SQLException;

    /** Consumo por insumo en el periodo (desde/hasta obligatorios); filtros opcionales por insumo y tipo. */
    List<ConsumoInsumoDTO> consumoInsumos(InventarioFiltro filtro) throws SQLException;
}
