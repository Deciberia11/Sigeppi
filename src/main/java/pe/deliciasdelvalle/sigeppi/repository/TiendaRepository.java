package pe.deliciasdelvalle.sigeppi.repository;

import java.sql.SQLException;
import java.util.List;
import pe.deliciasdelvalle.sigeppi.modelo.Tienda;

public interface TiendaRepository {

    List<Tienda> listarActivas() throws SQLException;

    List<Tienda> listarTodas() throws SQLException;
    int insertar(Tienda t) throws SQLException;
    void actualizar(Tienda t) throws SQLException;
}
