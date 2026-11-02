package pe.deliciasdelvalle.sigeppi.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import pe.deliciasdelvalle.sigeppi.modelo.ConsumoInsumoDTO;
import pe.deliciasdelvalle.sigeppi.modelo.Insumo;
import pe.deliciasdelvalle.sigeppi.modelo.InventarioFiltro;
import pe.deliciasdelvalle.sigeppi.modelo.NegocioException;
import pe.deliciasdelvalle.sigeppi.modelo.ReporteVentas;
import pe.deliciasdelvalle.sigeppi.servicio.InventarioService;
import pe.deliciasdelvalle.sigeppi.servicio.ReporteService;

/**
 * CUS07 - Generar Reporte de Ventas y reporte de consumo histórico de insumos (PAQ05).
 * La exportación a Excel y PDF la hace {@link ExportarServlet} con los mismos filtros.
 */
@WebServlet(name = "ReporteServlet", urlPatterns = {"/reporte"})
public class ReporteServlet extends HttpServlet {

    private final ReporteService reporteService = new ReporteService();
    private final InventarioService inventarioService = new InventarioService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        boolean consumo = "consumo".equals(req.getParameter("tipo"));
        LocalDate hoy = LocalDate.now();
        LocalDate desde = Formulario.fecha(req, "desde", hoy.withDayOfMonth(1));
        LocalDate hasta = Formulario.fecha(req, "hasta", hoy);
        req.setAttribute("desde", desde);
        req.setAttribute("hasta", hasta);
        req.setAttribute("qsExport", FiltrosWeb.queryActual(req));
        try {
            if (consumo) {
                mostrarConsumo(req, resp, desde, hasta);
                return;
            }
            req.setAttribute("tiendas", reporteService.listarTiendas());
            if (req.getParameter("desde") != null) {
                int idTienda = Formulario.entero(req, "tienda", 0);   // 0 = todas
                ReporteVentas reporte = reporteService.generarReporteVentas(idTienda, desde, hasta);
                req.setAttribute("reporte", reporte);
                if (reporte.estaVacio()) {
                    req.setAttribute("mensaje", "No se encontraron ventas en el periodo seleccionado.");   // ESC19
                }
            }
        } catch (NegocioException e) {
            req.setAttribute("error", e.getMessage());                                             // ESC18
        } catch (SQLException e) {
            throw new ServletException(e);
        }
        req.getRequestDispatcher("/vista/reportes/reporteVentas.jsp").forward(req, resp);
    }

    /** Consumo histórico: se consulta al abrir (mes actual) para que el usuario vea datos de inmediato. */
    private void mostrarConsumo(HttpServletRequest req, HttpServletResponse resp, LocalDate desde, LocalDate hasta)
            throws ServletException, IOException, SQLException {
        LocalDate hoy = LocalDate.now();
        InventarioFiltro filtro = FiltrosWeb.inventario(req, hoy.withDayOfMonth(1), hoy);
        List<Insumo> insumos = inventarioService.listarInsumos();
        req.setAttribute("listaInsumos", insumos);
        req.setAttribute("filtro", filtro);
        req.setAttribute("chips", FiltrosWeb.chipsInventario(req, filtro, StockServlet.nombresInsumos(insumos), Map.of(), true));
        try {
            List<ConsumoInsumoDTO> filas = reporteService.consumoInsumos(filtro);
            req.setAttribute("filas", filas);
            req.setAttribute("costoTotal", filas.stream().mapToDouble(ConsumoInsumoDTO::getCosto).sum());
        } catch (NegocioException e) {
            req.setAttribute("error", e.getMessage());
        }
        req.getRequestDispatcher("/vista/reportes/consumoInsumos.jsp").forward(req, resp);
    }
}
