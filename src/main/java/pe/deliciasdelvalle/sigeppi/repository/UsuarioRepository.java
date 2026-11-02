package pe.deliciasdelvalle.sigeppi.repository;

import java.sql.SQLException;
import pe.deliciasdelvalle.sigeppi.modelo.FotoPerfilDTO;
import pe.deliciasdelvalle.sigeppi.modelo.PaginaDTO;
import pe.deliciasdelvalle.sigeppi.modelo.Usuario;
import pe.deliciasdelvalle.sigeppi.modelo.UsuarioFiltro;

/**
 * Patrón Repository: contrato de acceso a los datos de {@link Usuario}.
 * La capa de servicio solo conoce esta interfaz; la implementación con JDBC/PostgreSQL
 * está en {@code repository.impl.UsuarioRepositoryImpl}.
 */
public interface UsuarioRepository {

    Usuario buscarPorUsuario(String nombreUsuario) throws SQLException;
    void actualizarUltimoAcceso(int idUsuario) throws SQLException;

    Usuario buscarPorId(int idUsuario) throws SQLException;

    /** Búsqueda con filtros y paginada en la BD (solo trae las filas de la página pedida). */
    PaginaDTO<Usuario> buscar(UsuarioFiltro filtro) throws SQLException;

    boolean existeNombreUsuario(String nombreUsuario, int excluirId) throws SQLException;
    int insertar(Usuario usuario) throws SQLException;
    void actualizar(Usuario usuario) throws SQLException;
    void cambiarEstado(int idUsuario, boolean activo) throws SQLException;
    void actualizarContrasena(int idUsuario, String hash) throws SQLException;

    // ---------------------------------------------------------------- perfil propio
    /** Actualiza solo los datos que el propio usuario puede cambiar (nombres, apellidos, correo, teléfono). */
    void actualizarPerfil(Usuario usuario) throws SQLException;
    void actualizarFoto(int idUsuario, byte[] contenido, String tipo) throws SQLException;
    void eliminarFoto(int idUsuario) throws SQLException;
    FotoPerfilDTO buscarFoto(int idUsuario) throws SQLException;
}
