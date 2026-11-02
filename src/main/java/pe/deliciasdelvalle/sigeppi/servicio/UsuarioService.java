package pe.deliciasdelvalle.sigeppi.servicio;

import pe.deliciasdelvalle.sigeppi.modelo.Rol;
import java.sql.SQLException;
import pe.deliciasdelvalle.sigeppi.repository.AuditoriaRepository;
import pe.deliciasdelvalle.sigeppi.repository.RepositoryAbstractFactory;
import pe.deliciasdelvalle.sigeppi.repository.UsuarioRepository;
import pe.deliciasdelvalle.sigeppi.modelo.FotoPerfilDTO;
import pe.deliciasdelvalle.sigeppi.modelo.NegocioException;
import pe.deliciasdelvalle.sigeppi.modelo.PaginaDTO;
import pe.deliciasdelvalle.sigeppi.modelo.Usuario;
import pe.deliciasdelvalle.sigeppi.modelo.UsuarioFiltro;
import pe.deliciasdelvalle.sigeppi.util.PasswordUtil;

/**
 * Capa de servicio (Service Layer) de usuarios: CUS01 Iniciar sesión, Mi perfil y la
 * administración de usuarios. Obtiene sus repositorios de la {@link RepositoryAbstractFactory}.
 */
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final AuditoriaRepository auditoriaRepository;

    public UsuarioService() {
        RepositoryAbstractFactory fabrica = RepositoryAbstractFactory.getFactory(RepositoryAbstractFactory.POSTGRES);
        this.usuarioRepository = fabrica.getUsuarioRepository();
        this.auditoriaRepository = fabrica.getAuditoriaRepository();
    }

    public Usuario autenticar(String nombreUsuario, String contrasena, String ip) throws NegocioException, SQLException {
        // REQ-2: campos obligatorios (también se valida en el servlet)
        if (nombreUsuario == null || nombreUsuario.isBlank() || contrasena == null || contrasena.isBlank()) {
            throw new NegocioException("Complete los campos obligatorios: usuario y contraseña.");
        }
        Usuario usuario = usuarioRepository.buscarPorUsuario(nombreUsuario.trim());

        // REQ-3: mismo mensaje si no existe o si la clave no coincide (no damos pistas)
        if (usuario == null || !usuario.isEstado() || !PasswordUtil.verificar(contrasena, usuario.getContrasena())) {
            auditoriaRepository.registrar(usuario == null ? null : usuario.getIdUsuario(), ip,
                    "SEGURIDAD", "LOGIN_FALLIDO", "usuario=" + nombreUsuario);
            throw new NegocioException("Usuario o contraseña incorrectos.");
        }
        usuarioRepository.actualizarUltimoAcceso(usuario.getIdUsuario());
        auditoriaRepository.registrar(usuario.getIdUsuario(), ip, "SEGURIDAD", "LOGIN_OK", null);
        usuario.setContrasena(null); // el hash no viaja a la sesión
        usuario.setVersionFoto(System.currentTimeMillis());
        return usuario;
    }

    // ------------------------------------------------------------------ cuenta propia
    /** Caso de uso "Cambiar contraseña" (<<extend>> de Login en el diagrama de la ES). */
    public void cambiarContrasena(Usuario usuario, String actual, String nueva, String confirmar, String ip)
            throws NegocioException, SQLException {
        Usuario bd = usuarioRepository.buscarPorId(usuario.getIdUsuario());
        if (bd == null || !PasswordUtil.verificar(actual, bd.getContrasena())) {
            throw new NegocioException("La contraseña actual no es correcta.");
        }
        validarClave(nueva, confirmar);
        usuarioRepository.actualizarContrasena(usuario.getIdUsuario(), PasswordUtil.encriptar(nueva));
        auditoriaRepository.registrar(usuario.getIdUsuario(), ip, "SEGURIDAD", "CAMBIO_CONTRASENA", null);
    }

    private void validarClave(String nueva, String confirmar) throws NegocioException {
        if (nueva == null || nueva.length() < 8 || !nueva.matches(".*[A-Za-z].*") || !nueva.matches(".*\\d.*")) {
            throw new NegocioException("La nueva contraseña debe tener al menos 8 caracteres, con letras y números.");
        }
        if (confirmar != null && !nueva.equals(confirmar)) {
            throw new NegocioException("La confirmación no coincide con la nueva contraseña.");
        }
    }

    // ------------------------------------------------------------------ mi perfil
    public static final int FOTO_MAX_BYTES = 2 * 1024 * 1024;

    /**
     * El propio usuario actualiza sus datos personales. El usuario, el rol y la tienda solo los
     * cambia el administrador. Devuelve el usuario actualizado para refrescar la sesión.
     */
    public Usuario actualizarPerfil(Usuario sesion, String nombres, String apellidos, String correo, String telefono, String ip)
            throws NegocioException, SQLException {
        nombres = limpiar(nombres);
        apellidos = limpiar(apellidos);
        correo = limpiar(correo);
        telefono = limpiar(telefono);
        if (nombres == null || apellidos == null) {
            throw new NegocioException("Ingrese sus nombres y apellidos.");
        }
        if (nombres.length() > 60 || apellidos.length() > 60) {
            throw new NegocioException("Los nombres y apellidos no pueden pasar de 60 caracteres.");
        }
        if (correo != null && (correo.length() > 100 || !correo.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))) {
            throw new NegocioException("Ingrese un correo válido (ej. nombre@deliciasdelvalle.pe).");
        }
        if (telefono != null && !telefono.matches("\\+?[0-9 ]{6,15}")) {
            throw new NegocioException("El teléfono solo puede tener números (6 a 15 dígitos).");
        }
        Usuario u = new Usuario();
        u.setIdUsuario(sesion.getIdUsuario());
        u.setNombres(nombres);
        u.setApellidos(apellidos);
        u.setCorreo(correo);
        u.setTelefono(telefono);
        usuarioRepository.actualizarPerfil(u);
        auditoriaRepository.registrar(sesion.getIdUsuario(), ip, "SEGURIDAD", "PERFIL_ACTUALIZADO", null);
        return recargar(sesion);
    }

    /** Guarda la foto de perfil. Solo JPG, PNG o WEBP de hasta 2 MB (se revisa el contenido, no solo la extensión). */
    public Usuario cambiarFoto(Usuario sesion, byte[] contenido, String ip) throws NegocioException, SQLException {
        if (contenido == null || contenido.length == 0) {
            throw new NegocioException("Seleccione una imagen.");
        }
        if (contenido.length > FOTO_MAX_BYTES) {
            throw new NegocioException("La foto no puede pesar más de 2 MB.");
        }
        String tipo = tipoImagen(contenido);
        if (tipo == null) {
            throw new NegocioException("La foto debe ser una imagen JPG, PNG o WEBP.");
        }
        usuarioRepository.actualizarFoto(sesion.getIdUsuario(), contenido, tipo);
        auditoriaRepository.registrar(sesion.getIdUsuario(), ip, "SEGURIDAD", "FOTO_ACTUALIZADA", null);
        return recargar(sesion);
    }

    public Usuario eliminarFoto(Usuario sesion, String ip) throws SQLException {
        usuarioRepository.eliminarFoto(sesion.getIdUsuario());
        auditoriaRepository.registrar(sesion.getIdUsuario(), ip, "SEGURIDAD", "FOTO_ELIMINADA", null);
        return recargar(sesion);
    }

    public FotoPerfilDTO foto(int idUsuario) throws SQLException {
        return usuarioRepository.buscarFoto(idUsuario);
    }

    private Usuario recargar(Usuario sesion) throws SQLException {
        Usuario u = usuarioRepository.buscarPorId(sesion.getIdUsuario());
        u.setContrasena(null);
        u.setUltimoAcceso(sesion.getUltimoAcceso());  // se mantiene el "último acceso anterior" del login
        u.setVersionFoto(System.currentTimeMillis());
        return u;
    }

    private static String limpiar(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Reconoce la imagen por sus primeros bytes ("firma" del archivo). */
    private static String tipoImagen(byte[] b) {
        if (b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "image/png";
        }
        if (b.length > 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    // ------------------------------------------------------------------ administración de usuarios (RNF-10, RNF-16)
    /** Búsqueda paginada con filtros: la BD solo devuelve la página pedida. */
    public PaginaDTO<Usuario> buscar(UsuarioFiltro filtro) throws SQLException {
        return usuarioRepository.buscar(filtro);
    }

    public Usuario buscar(int idUsuario) throws SQLException {
        Usuario u = usuarioRepository.buscarPorId(idUsuario);
        if (u != null) {
            u.setContrasena(null);
        }
        return u;
    }

    public void guardar(Usuario u, String claveInicial, Usuario admin, String ip) throws NegocioException, SQLException {
        if (u.getNombreUsuario() == null || !u.getNombreUsuario().matches("[A-Za-z0-9._]{4,30}")) {
            throw new NegocioException("El usuario debe tener entre 4 y 30 caracteres (letras, números, punto o guion bajo).");
        }
        if (u.getNombres() == null || u.getNombres().isBlank() || u.getApellidos() == null || u.getApellidos().isBlank()) {
            throw new NegocioException("Ingrese los nombres y apellidos del trabajador.");
        }
        if (usuarioRepository.existeNombreUsuario(u.getNombreUsuario(), u.getIdUsuario())) {
            throw new NegocioException("Ya existe otro usuario con ese nombre de usuario.");
        }
        if (Rol.VENDEDOR.equals(u.getRol().getNombre()) && (u.getTienda() == null || u.getTienda().getIdTienda() == 0)) {
            throw new NegocioException("Un vendedor debe tener una tienda asignada.");
        }
        if (!Rol.VENDEDOR.equals(u.getRol().getNombre())) {
            u.setTienda(null);
        }
        if (u.getIdUsuario() == 0) {
            validarClave(claveInicial, null);
            u.setContrasena(PasswordUtil.encriptar(claveInicial));
            u.setEstado(true);
            int id = usuarioRepository.insertar(u);
            auditoriaRepository.registrar(admin.getIdUsuario(), ip, "SEGURIDAD", "USUARIO_CREADO", "usu_id=" + id);
        } else {
            usuarioRepository.actualizar(u);
            auditoriaRepository.registrar(admin.getIdUsuario(), ip, "SEGURIDAD", "USUARIO_EDITADO", "usu_id=" + u.getIdUsuario());
        }
    }

    public void cambiarEstado(int idUsuario, boolean activo, Usuario admin, String ip) throws NegocioException, SQLException {
        if (idUsuario == admin.getIdUsuario() && !activo) {
            throw new NegocioException("No puede desactivar su propio usuario.");
        }
        usuarioRepository.cambiarEstado(idUsuario, activo);
        auditoriaRepository.registrar(admin.getIdUsuario(), ip, "SEGURIDAD", activo ? "USUARIO_ACTIVADO" : "USUARIO_DESACTIVADO",
                "usu_id=" + idUsuario);
    }

    public void resetearContrasena(int idUsuario, String nueva, Usuario admin, String ip) throws NegocioException, SQLException {
        validarClave(nueva, null);
        usuarioRepository.actualizarContrasena(idUsuario, PasswordUtil.encriptar(nueva));
        auditoriaRepository.registrar(admin.getIdUsuario(), ip, "SEGURIDAD", "CONTRASENA_RESETEADA", "usu_id=" + idUsuario);
    }
}
