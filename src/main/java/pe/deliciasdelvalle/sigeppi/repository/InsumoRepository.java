package pe.deliciasdelvalle.sigeppi.repository;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import pe.deliciasdelvalle.sigeppi.modelo.Insumo;
import pe.deliciasdelvalle.sigeppi.modelo.InventarioFiltro;

public interface InsumoRepository {

    Insumo buscarPorId(Connection cn, int idInsumo) throws SQLException;
    void actualizarStock(Connection cn, int idInsumo, double delta) throws SQLException;
    List<Insumo> listar() throws SQLException;
    /** Insumos con filtros, primero los que están bajo el mínimo; incluye el valor del stock. */
    List<Insumo> buscar(InventarioFiltro filtro) throws SQLException;

    int insertar(Insumo insumo) throws SQLException;
    void actualizar(Insumo insumo) throws SQLException;
}
