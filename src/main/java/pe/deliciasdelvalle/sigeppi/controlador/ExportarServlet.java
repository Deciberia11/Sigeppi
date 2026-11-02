package pe.deliciasdelvalle.sigeppi.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import pe.deliciasdelvalle.sigeppi.modelo.InventarioFiltro;
import pe.deliciasdelvalle.sigeppi.modelo.NegocioException;
import pe.deliciasdelvalle.sigeppi.modelo.ProduccionFiltro;
import pe.deliciasdelvalle.sigeppi.modelo.Rol;
import pe.deliciasdelvalle.sigeppi.modelo.Tienda;
import pe.deliciasdelvalle.sigeppi.modelo.Usuario;
import pe.deliciasdelvalle.sigeppi.reporte.ReporteExportFactory;
import pe.deliciasdelvalle.sigeppi.reporte.ReporteExportStrategy;
import pe.deliciasdelvalle.sigeppi.reporte.ReporteTabla;
import pe.deliciasdelvalle.sigeppi.servicio.ExportacionService;
import pe.deliciasdelvalle.sigeppi.servicio.InventarioService;
import pe.deliciasdelvalle.sigeppi.servicio.ReporteService;

/**
 * Descarga de reportes en Excel o PDF: /exportar?reporte=stock&amp;formato=pdf&amp;(mismos filtros de la pantalla).
 * Usa el patrón Strategy: {@link ReporteExportFactory} entrega la estrategia del formato y el
 * servlet solo la ejecuta. Cada reporte valida el rol del usuario.
 */
@WebServlet(name = "ExportarServlet", urlPatterns = {"/exportar"})
public class ExportarServlet extends HttpServlet {

    private static final Map<String, Set<String>> PERMISOS = Map.of(
            "stock", Set.of(Rol.ENCARGADO_ALMACEN, Rol.JEFE_PRODUCCION, Rol.ADMINISTRADOR),
            "lotes", Set.of(Rol.ENCARGADO_ALMACEN, Rol.JEFE_PRODUCCION, Rol.ADMINISTRADOR),
            "salidas", Set.of(Rol.ENCARGADO_ALMACEN, Rol.ADMINISTRADOR),
            "consumo", Set.of(Rol.ADMINISTRADOR, Rol.ENCARGADO_ALMACEN),
            "ventas", Set.of(Rol.ADMINISTRADOR),
            "ordenes", Set.of(Rol.JEFE_PRODUCCION, Rol.ADMINISTRADOR));

    private final ExportacionService exportacion = new ExportacionService();
    private final InventarioService inventarioService = new InventarioService();
    private final ReporteService reporteService = new ReporteService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Usuario u = Formulario.usuario(req);
        String reporte = Formulario.texto(req, "reporte");
        Set<String> roles = PERMISOS.get(reporte);
        if (roles == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Reporte no encontrado.");
            return;
        }
        if (!roles.contains(u.getRol().getNombre())) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "No tiene permiso para exportar este reporte.");
            return;
        }
        ReporteExportStrategy estrategia;
        try {
            estrategia = ReporteExportFactory.crear(Formulario.texto(req, "formato"));
        } catch (IllegalArgumentException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Formato no válido. Use xlsx o pdf.");
            return;
        }
        LocalDate hoy = LocalDate.now();
        try {
            ReporteTabla r;
            switch (reporte) {
                case "stock":
                case "lotes": {
                    InventarioFiltro f = FiltrosWeb.inventario(req, null, null);
                    var chips = FiltrosWeb.chipsInventario(req, f, StockServlet.nombresInsumos(inventarioService.listarInsumos()),
                            StockServlet.nombresProveedores(inventarioService.listarProveedores()), false);
                    r = "stock".equals(reporte) ? exportacion.stock(f, chips, u) : exportacion.lotes(f, chips, u);
                    break;
                }
                case "salidas": {
                    InventarioFiltro f = FiltrosWeb.inventario(req, hoy.minusDays(29), hoy);
                    r = exportacion.salidas(f, FiltrosWeb.chipsInventario(req, f,
                            StockServlet.nombresInsumos(inventarioService.listarInsumos()), Map.of(), false), u);
                    break;
                }
                case "consumo": {
                    InventarioFiltro f = FiltrosWeb.inventario(req, hoy.withDayOfMonth(1), hoy);
                    r = exportacion.consumo(f, FiltrosWeb.chipsInventario(req, f,
                            StockServlet.nombresInsumos(inventarioService.listarInsumos()), Map.of(), false), u);
                    break;
                }
                case "ventas": {
                    int idTienda = Formulario.entero(req, "tienda", 0);
                    String nombre = "Todas";
                    for (Tienda t : reporteService.listarTiendas()) {
                        if (t.getIdTienda() == idTienda) {
                            nombre = t.getNombre();
                        }
                    }
                    r = exportacion.ventas(idTienda, nombre, Formulario.fecha(req, "desde", hoy.withDayOfMonth(1)),
                            Formulario.fecha(req, "hasta", hoy), u);
                    break;
                }
                default: {   // ordenes
                    ProduccionFiltro f = FiltrosWeb.produccion(req);
                    r = exportacion.ordenes(f, FiltrosWeb.chipsProduccion(req, f, Map.of(), "Fecha de producción"), u);
                }
            }
            // se arma en memoria para no enviar un archivo a medias si algo falla
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            estrategia.exportar(r, buffer);
            String archivo = r.getNombreArchivo() + "." + estrategia.getExtension();
            resp.setContentType(estrategia.getContentType());
            resp.setHeader("Content-Disposition", "attachment; filename=\"" + archivo + "\"; filename*=UTF-8''"
                    + URLEncoder.encode(archivo, StandardCharsets.UTF_8).replace("+", "%20"));
            resp.setHeader("Cache-Control", "no-store");
            resp.setContentLength(buffer.size());
            buffer.writeTo(resp.getOutputStream());
        } catch (NegocioException e) {
            // volver a la pantalla de origen con el mensaje (por ejemplo, rango de fechas inválido)
            req.getSession().setAttribute("flashError", "No se pudo exportar: " + e.getMessage());
            String origen = req.getHeader("Referer");
            String propio = req.getScheme() + "://" + req.getHeader("Host") + req.getContextPath() + "/";
            resp.sendRedirect(origen != null && origen.startsWith(propio) ? origen : req.getContextPath() + "/inicio");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
}
