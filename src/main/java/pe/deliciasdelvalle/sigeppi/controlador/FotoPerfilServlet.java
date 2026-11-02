package pe.deliciasdelvalle.sigeppi.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import pe.deliciasdelvalle.sigeppi.modelo.FotoPerfilDTO;
import pe.deliciasdelvalle.sigeppi.servicio.UsuarioService;

/**
 * Devuelve la foto de perfil guardada en la BD: /foto?id=5.
 * Solo para usuarios con sesión (lo controla AutenticacionFilter). Si no hay foto responde 404
 * y la página muestra las iniciales.
 */
@WebServlet(name = "FotoPerfilServlet", urlPatterns = {"/foto"})
public class FotoPerfilServlet extends HttpServlet {

    private final UsuarioService usuarioService = new UsuarioService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        int id = Formulario.entero(req, "id", 0);
        try {
            FotoPerfilDTO foto = id > 0 ? usuarioService.foto(id) : null;
            if (foto == null) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            resp.setContentType(foto.getTipo());
            resp.setContentLength(foto.getContenido().length);
            resp.setHeader("Cache-Control", "private, max-age=86400");   // la URL lleva ?v=... al cambiarla
            resp.setHeader("X-Content-Type-Options", "nosniff");
            resp.getOutputStream().write(foto.getContenido());
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}
