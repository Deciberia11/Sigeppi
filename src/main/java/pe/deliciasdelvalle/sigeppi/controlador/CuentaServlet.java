package pe.deliciasdelvalle.sigeppi.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.sql.SQLException;
import pe.deliciasdelvalle.sigeppi.modelo.NegocioException;
import pe.deliciasdelvalle.sigeppi.modelo.Usuario;
import pe.deliciasdelvalle.sigeppi.servicio.UsuarioService;

/**
 * Mi cuenta (todos los roles): datos personales, foto de perfil y cambio de contraseña.
 * Usa Post/Redirect/Get: después de guardar redirige, así al recargar no se reenvía el formulario.
 */
@WebServlet(name = "CuentaServlet", urlPatterns = {"/cuenta"})
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 6 * 1024 * 1024, fileSizeThreshold = 512 * 1024)
public class CuentaServlet extends HttpServlet {

    private final UsuarioService usuarioService = new UsuarioService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/vista/seguridad/cuenta.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession sesion = req.getSession();
        Usuario actual = Formulario.usuario(req);
        String ip = req.getRemoteAddr();
        String seccion = "datos";
        try {
            String accion = Formulario.texto(req, "accion");
            switch (accion) {
                case "perfil":
                    sesion.setAttribute("usuario", usuarioService.actualizarPerfil(actual,
                            req.getParameter("nombres"), req.getParameter("apellidos"),
                            req.getParameter("correo"), req.getParameter("telefono"), ip));
                    sesion.setAttribute("flashMensaje", "Sus datos se actualizaron correctamente.");
                    break;
                case "foto":
                    sesion.setAttribute("usuario", usuarioService.cambiarFoto(actual, leerArchivo(req, "foto"), ip));
                    sesion.setAttribute("flashMensaje", "Su foto de perfil se actualizó.");
                    break;
                case "quitarFoto":
                    sesion.setAttribute("usuario", usuarioService.eliminarFoto(actual, ip));
                    sesion.setAttribute("flashMensaje", "Se quitó su foto de perfil.");
                    break;
                case "clave":
                    seccion = "seguridad";
                    usuarioService.cambiarContrasena(actual, req.getParameter("actual"),
                            req.getParameter("nueva"), req.getParameter("confirmar"), ip);
                    sesion.setAttribute("flashMensaje", "Su contraseña se cambió correctamente.");
                    break;
                default:
                    throw new NegocioException("Acción no válida.");
            }
        } catch (NegocioException e) {
            sesion.setAttribute("flashError", e.getMessage());
        } catch (SQLException e) {
            throw new ServletException(e);
        }
        resp.sendRedirect(req.getContextPath() + "/cuenta#" + seccion);
    }

    private byte[] leerArchivo(HttpServletRequest req, String nombre) throws NegocioException, IOException, ServletException {
        Part parte;
        try {
            parte = req.getPart(nombre);
        } catch (IllegalStateException e) {   // superó maxFileSize
            throw new NegocioException("La foto no puede pesar más de 2 MB.");
        }
        if (parte == null || parte.getSize() == 0) {
            throw new NegocioException("Seleccione una imagen.");
        }
        if (parte.getSize() > UsuarioService.FOTO_MAX_BYTES) {
            throw new NegocioException("La foto no puede pesar más de 2 MB.");
        }
        try (InputStream in = parte.getInputStream()) {
            return in.readAllBytes();
        }
    }
}
