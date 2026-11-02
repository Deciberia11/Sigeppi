package pe.deliciasdelvalle.sigeppi.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pe.deliciasdelvalle.sigeppi.modelo.Insumo;
import pe.deliciasdelvalle.sigeppi.modelo.InventarioFiltro;
import pe.deliciasdelvalle.sigeppi.modelo.Proveedor;
import pe.deliciasdelvalle.sigeppi.servicio.InventarioService;

/**
 * Stock de insumos y lotes con filtros. Los insumos bajo el mínimo se muestran siempre en una
 * alerta arriba (sin que el usuario tenga que buscarlos) y además salen primero en la tabla.
 */
@WebServlet(name = "StockServlet", urlPatterns = {"/stock"})
public class StockServlet extends HttpServlet {

    private final InventarioService inventarioService = new InventarioService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        InventarioFiltro filtro = FiltrosWeb.inventario(req, null, null);
        try {
            List<Insumo> todos = inventarioService.listarInsumos();
            List<Proveedor> proveedores = inventarioService.listarProveedores();
            req.setAttribute("insumos", inventarioService.buscarInsumos(filtro));
            req.setAttribute("lotes", inventarioService.buscarLotes(filtro));
            req.setAttribute("bajoMinimo", inventarioService.insumosBajoMinimo());
            req.setAttribute("listaInsumos", todos);
            req.setAttribute("proveedores", proveedores);
            req.setAttribute("chips", FiltrosWeb.chipsInventario(req, filtro, nombresInsumos(todos), nombresProveedores(proveedores), false));
        } catch (SQLException e) {
            throw new ServletException(e);
        }
        req.setAttribute("filtro", filtro);
        req.setAttribute("qsExport", FiltrosWeb.queryActual(req));
        req.getRequestDispatcher("/vista/inventario/stock.jsp").forward(req, resp);
    }

    static Map<Integer, String> nombresInsumos(List<Insumo> lista) {
        Map<Integer, String> m = new LinkedHashMap<>();
        lista.forEach(i -> m.put(i.getIdInsumo(), i.getNombre()));
        return m;
    }

    static Map<Integer, String> nombresProveedores(List<Proveedor> lista) {
        Map<Integer, String> m = new LinkedHashMap<>();
        lista.forEach(p -> m.put(p.getIdProveedor(), p.getRazonSocial()));
        return m;
    }
}
