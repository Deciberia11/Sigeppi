package pe.deliciasdelvalle.sigeppi.repository.impl;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import pe.deliciasdelvalle.sigeppi.modelo.FotoPerfilDTO;
import pe.deliciasdelvalle.sigeppi.modelo.PaginaDTO;
import pe.deliciasdelvalle.sigeppi.modelo.Rol;
import pe.deliciasdelvalle.sigeppi.modelo.Tienda;
import pe.deliciasdelvalle.sigeppi.modelo.Usuario;
import pe.deliciasdelvalle.sigeppi.modelo.UsuarioFiltro;
import pe.deliciasdelvalle.sigeppi.repository.UsuarioRepository;
import pe.deliciasdelvalle.sigeppi.util.ConexionBDSingleton;

/** Patrón Repository: implementación de {@link UsuarioRepository} con JDBC y PostgreSQL. */
public class UsuarioRepositoryImpl implements UsuarioRepository {

    /** Columnas comunes. La foto (BYTEA) no se trae en las listas: solo se indica si existe. */
    private static final String SQL_BASE =
            "SELECT u.usu_id, u.usu_usuario, u.usu_contrasena, u.usu_nombres, u.usu_apellidos, u.usu_estado, "
          + "       u.usu_ultimo_acceso, u.usu_correo, u.usu_telefono, u.usu_fecha_registro, "
          + "       (u.usu_foto IS NOT NULL) AS tiene_foto, "
          + "       r.rol_id, r.rol_nombre, t.tie_id, t.tie_nombre "
          + "FROM tb_usuario u "
          + "JOIN tb_rol r ON r.rol_id = u.rol_id "
          + "LEFT JOIN tb_tienda t ON t.tie_id = u.tie_id ";

    @Override
    public Usuario buscarPorUsuario(String nombreUsuario) throws SQLException {
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion();
             PreparedStatement ps = cn.prepareStatement(SQL_BASE + "WHERE u.usu_usuario = ?")) {
            ps.setString(1, nombreUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    @Override
    public void actualizarUltimoAcceso(int idUsuario) throws SQLException {
        JdbcUtil.ejecutar("UPDATE tb_usuario SET usu_ultimo_acceso = NOW() WHERE usu_id = ?", idUsuario);
    }

    @Override
    public Usuario buscarPorId(int idUsuario) throws SQLException {
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion();
             PreparedStatement ps = cn.prepareStatement(SQL_BASE + "WHERE u.usu_id = ?")) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    @Override
    public PaginaDTO<Usuario> buscar(UsuarioFiltro f) throws SQLException {
        // el WHERE se arma solo con los criterios que vienen llenos; los valores van como parámetros (?)
        StringBuilder where = new StringBuilder("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (f.getTexto() != null) {
            where.append("AND (u.usu_usuario ILIKE ? OR u.usu_nombres ILIKE ? OR u.usu_apellidos ILIKE ? ")
                 .append("OR (u.usu_nombres || ' ' || u.usu_apellidos) ILIKE ? OR u.usu_correo ILIKE ?) ");
            String like = "%" + f.getTexto().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            for (int i = 0; i < 5; i++) {
                params.add(like);
            }
        }
        if (f.getIdRol() != null) {
            where.append("AND u.rol_id = ? ");
            params.add(f.getIdRol());
        }
        if (f.getIdTienda() != null) {
            where.append("AND u.tie_id = ? ");
            params.add(f.getIdTienda());
        }
        if (f.getEstado() != null) {
            where.append("AND u.usu_estado = ? ");
            params.add(f.getEstado());
        }
        String columnaFecha = f.getCampoFecha() == UsuarioFiltro.CampoFecha.ULTIMO_ACCESO
                ? "u.usu_ultimo_acceso" : "u.usu_fecha_registro";   // valor fijo, no viene del usuario
        if (f.getDesde() != null) {
            where.append("AND ").append(columnaFecha).append(" >= ? ");
            params.add(Date.valueOf(f.getDesde()));
        }
        if (f.getHasta() != null) {   // hasta inclusive: < día siguiente
            where.append("AND ").append(columnaFecha).append(" < ? ");
            params.add(Date.valueOf(f.getHasta().plusDays(1)));
        }

        long total;
        List<Usuario> lista = new ArrayList<>();
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion()) {
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT COUNT(*) FROM tb_usuario u " + where)) {
                setParams(ps, params);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    total = rs.getLong(1);
                }
            }
            try (PreparedStatement ps = cn.prepareStatement(
                    SQL_BASE + where + "ORDER BY u.usu_estado DESC, r.rol_id, u.usu_usuario LIMIT ? OFFSET ?")) {
                setParams(ps, params);
                ps.setInt(params.size() + 1, f.getTamanoPagina());
                ps.setInt(params.size() + 2, f.getOffset());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Usuario u = mapear(rs);
                        u.setContrasena(null);
                        lista.add(u);
                    }
                }
            }
        }
        return new PaginaDTO<>(lista, f.getPagina(), f.getTamanoPagina(), total);
    }

    @Override
    public boolean existeNombreUsuario(String nombreUsuario, int excluirId) throws SQLException {
        return !JdbcUtil.lista("SELECT 1 FROM tb_usuario WHERE LOWER(usu_usuario) = LOWER(?) AND usu_id <> ?",
                nombreUsuario, excluirId).isEmpty();
    }

    @Override
    public int insertar(Usuario u) throws SQLException {
        String sql = "INSERT INTO tb_usuario (usu_usuario, usu_contrasena, usu_nombres, usu_apellidos, usu_estado, rol_id, tie_id) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING usu_id";
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, u.getNombreUsuario());
            ps.setString(2, u.getContrasena());
            ps.setString(3, u.getNombres());
            ps.setString(4, u.getApellidos());
            ps.setBoolean(5, u.isEstado());
            ps.setInt(6, u.getRol().getIdRol());
            setTienda(ps, 7, u);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    @Override
    public void actualizar(Usuario u) throws SQLException {
        String sql = "UPDATE tb_usuario SET usu_usuario = ?, usu_nombres = ?, usu_apellidos = ?, rol_id = ?, tie_id = ? WHERE usu_id = ?";
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, u.getNombreUsuario());
            ps.setString(2, u.getNombres());
            ps.setString(3, u.getApellidos());
            ps.setInt(4, u.getRol().getIdRol());
            setTienda(ps, 5, u);
            ps.setInt(6, u.getIdUsuario());
            ps.executeUpdate();
        }
    }

    @Override
    public void cambiarEstado(int idUsuario, boolean activo) throws SQLException {
        JdbcUtil.ejecutar("UPDATE tb_usuario SET usu_estado = ? WHERE usu_id = ?", activo, idUsuario);
    }

    @Override
    public void actualizarContrasena(int idUsuario, String hash) throws SQLException {
        JdbcUtil.ejecutar("UPDATE tb_usuario SET usu_contrasena = ? WHERE usu_id = ?", hash, idUsuario);
    }

    // ---------------------------------------------------------------- perfil propio
    @Override
    public void actualizarPerfil(Usuario u) throws SQLException {
        JdbcUtil.ejecutar("UPDATE tb_usuario SET usu_nombres = ?, usu_apellidos = ?, usu_correo = ?, usu_telefono = ? "
                        + "WHERE usu_id = ?",
                u.getNombres(), u.getApellidos(), u.getCorreo(), u.getTelefono(), u.getIdUsuario());
    }

    @Override
    public void actualizarFoto(int idUsuario, byte[] contenido, String tipo) throws SQLException {
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion();
             PreparedStatement ps = cn.prepareStatement(
                     "UPDATE tb_usuario SET usu_foto = ?, usu_foto_tipo = ? WHERE usu_id = ?")) {
            ps.setBytes(1, contenido);
            ps.setString(2, tipo);
            ps.setInt(3, idUsuario);
            ps.executeUpdate();
        }
    }

    @Override
    public void eliminarFoto(int idUsuario) throws SQLException {
        JdbcUtil.ejecutar("UPDATE tb_usuario SET usu_foto = NULL, usu_foto_tipo = NULL WHERE usu_id = ?", idUsuario);
    }

    @Override
    public FotoPerfilDTO buscarFoto(int idUsuario) throws SQLException {
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion();
             PreparedStatement ps = cn.prepareStatement(
                     "SELECT usu_foto, usu_foto_tipo FROM tb_usuario WHERE usu_id = ? AND usu_foto IS NOT NULL")) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new FotoPerfilDTO(rs.getBytes(1), rs.getString(2)) : null;
            }
        }
    }

    // ---------------------------------------------------------------- ayudas
    private static void setParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private void setTienda(PreparedStatement ps, int idx, Usuario u) throws SQLException {
        if (u.getTienda() == null || u.getTienda().getIdTienda() == 0) {
            ps.setNull(idx, Types.INTEGER);
        } else {
            ps.setInt(idx, u.getTienda().getIdTienda());
        }
    }

    private Usuario mapear(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.setIdUsuario(rs.getInt("usu_id"));
        u.setNombreUsuario(rs.getString("usu_usuario"));
        u.setContrasena(rs.getString("usu_contrasena"));
        u.setNombres(rs.getString("usu_nombres"));
        u.setApellidos(rs.getString("usu_apellidos"));
        u.setEstado(rs.getBoolean("usu_estado"));
        Timestamp ts = rs.getTimestamp("usu_ultimo_acceso");
        u.setUltimoAcceso(ts == null ? null : ts.toLocalDateTime());
        u.setCorreo(rs.getString("usu_correo"));
        u.setTelefono(rs.getString("usu_telefono"));
        Timestamp reg = rs.getTimestamp("usu_fecha_registro");
        u.setFechaRegistro(reg == null ? null : reg.toLocalDateTime());
        u.setTieneFoto(rs.getBoolean("tiene_foto"));
        Rol rol = new Rol();
        rol.setIdRol(rs.getInt("rol_id"));
        rol.setNombre(rs.getString("rol_nombre"));
        u.setRol(rol);
        int idTienda = rs.getInt("tie_id");
        if (!rs.wasNull()) {
            Tienda t = new Tienda();
            t.setIdTienda(idTienda);
            t.setNombre(rs.getString("tie_nombre"));
            u.setTienda(t);
        }
        return u;
    }
}
