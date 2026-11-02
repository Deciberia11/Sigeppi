package pe.deliciasdelvalle.sigeppi.repository;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import pe.deliciasdelvalle.sigeppi.modelo.InventarioFiltro;
import pe.deliciasdelvalle.sigeppi.modelo.MovimientoInsumo;

public interface MovimientoRepository {

    void insertar(Connection cn, MovimientoInsumo movimiento) throws SQLException;
    List<MovimientoInsumo> listarSalidas(LocalDate desde, LocalDate hasta) throws SQLException;
    /** Salidas por producción con lote, insumo, usuario y costo; filtros por fechas, insumo, orden y texto. */
    List<MovimientoInsumo> buscarSalidas(InventarioFiltro filtro) throws SQLException;
}
