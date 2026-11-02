package pe.deliciasdelvalle.sigeppi.servicio;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import pe.deliciasdelvalle.sigeppi.modelo.ConsumoInsumoDTO;
import pe.deliciasdelvalle.sigeppi.modelo.Insumo;
import pe.deliciasdelvalle.sigeppi.modelo.InventarioFiltro;
import pe.deliciasdelvalle.sigeppi.modelo.LoteInsumo;
import pe.deliciasdelvalle.sigeppi.modelo.MovimientoInsumo;
import pe.deliciasdelvalle.sigeppi.modelo.NegocioException;
import pe.deliciasdelvalle.sigeppi.modelo.OrdenProduccion;
import pe.deliciasdelvalle.sigeppi.modelo.ProduccionFiltro;
import pe.deliciasdelvalle.sigeppi.modelo.ReporteVentaDTO;
import pe.deliciasdelvalle.sigeppi.modelo.ReporteVentas;
import pe.deliciasdelvalle.sigeppi.modelo.Usuario;
import pe.deliciasdelvalle.sigeppi.reporte.ReporteTabla;
import pe.deliciasdelvalle.sigeppi.reporte.ReporteTabla.Tipo;

/**
 * Arma los reportes exportables ({@link ReporteTabla}) con los mismos filtros que la pantalla.
 * El formato (Excel o PDF) lo decide después la estrategia elegida; aquí solo van los datos,
 * los filtros aplicados, los totales y el resumen.
 */
public class ExportacionService {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final InventarioService inventarioService = new InventarioService();
    private final ReporteService reporteService = new ReporteService();
    private final ProduccionService produccionService = new ProduccionService();

    // ------------------------------------------------------------------ stock de insumos
    public ReporteTabla stock(InventarioFiltro f, List<String[]> filtrosTexto, Usuario u) throws SQLException {
        List<Insumo> insumos = inventarioService.buscarInsumos(f);
        ReporteTabla r = base("Stock de insumos", "stock_insumos", u)
                .subtitulo("Situación al " + LocalDate.now().format(DMY) + " · ordenado con los insumos bajo el mínimo primero");
        filtros(r, filtrosTexto);
        r.columna("Insumo", Tipo.TEXTO, 28).columna("Tipo", Tipo.TEXTO, 10)
         .columna("Stock actual", Tipo.DECIMAL, 12).columna("Stock mínimo", Tipo.DECIMAL, 12).columna("Unidad", Tipo.TEXTO, 7)
         .columna("Cobertura %", Tipo.ENTERO, 10).columna("Sugerido comprar", Tipo.DECIMAL, 13)
         .columna("Valor en stock", Tipo.MONEDA, 13).columna("Estado", Tipo.TEXTO, 14);
        double valor = 0;
        int bajo = 0;
        int sin = 0;
        for (Insumo i : insumos) {
            valor += i.getValorStock();
            bajo += i.isBajoMinimo() ? 1 : 0;
            sin += i.isSinStock() ? 1 : 0;
            r.fila(i.getNombre(), i.isPerecible() ? "Perecible" : "Seco", i.getStockActual(), i.getStockMinimo(),
                    i.getUnidadMedida(), i.getCobertura(), i.isBajoMinimo() ? i.getSugeridoCompra() : null, i.getValorStock(),
                    i.isSinStock() ? "Sin stock" : i.isBajoMinimo() ? "Bajo el mínimo" : "Normal");
        }
        r.totales("Total (" + insumos.size() + " insumos)", null, null, null, null, null, null, valor, null);
        r.resumen("Insumos bajo el mínimo: " + bajo + " de " + insumos.size() + (sin > 0 ? " (" + sin + " sin stock)" : "") + ".");
        r.resumen("Valor del inventario listado: S/ " + String.format(java.util.Locale.US, "%,.2f", valor) + ".");
        if (bajo > 0) {
            r.resumen("\"Sugerido comprar\" = cantidad para llegar al doble del stock mínimo. Genere la solicitud de compra en SIGEPPI.");
        }
        return r;
    }

    // ------------------------------------------------------------------ lotes con saldo
    public ReporteTabla lotes(InventarioFiltro f, List<String[]> filtrosTexto, Usuario u) throws SQLException {
        List<LoteInsumo> lotes = inventarioService.buscarLotes(f);
        ReporteTabla r = base("Lotes de insumos con saldo", "lotes_insumos", u)
                .subtitulo("Situación al " + LocalDate.now().format(DMY) + " · orden FEFO (primero vence, primero sale)");
        filtros(r, filtrosTexto);
        r.columna("Lote", Tipo.TEXTO, 12).columna("Insumo", Tipo.TEXTO, 22).columna("Proveedor", Tipo.TEXTO, 22)
         .columna("Ingreso", Tipo.FECHA, 10).columna("Vencimiento", Tipo.FECHA, 11).columna("Días", Tipo.ENTERO, 6)
         .columna("Inicial", Tipo.DECIMAL, 10).columna("Disponible", Tipo.DECIMAL, 10).columna("Unidad", Tipo.TEXTO, 6)
         .columna("Costo unit.", Tipo.MONEDA, 10).columna("Valor saldo", Tipo.MONEDA, 11);
        double valor = 0;
        int vencidos = 0;
        int prox = 0;
        for (LoteInsumo l : lotes) {
            valor += l.getValorDisponible();
            vencidos += l.getDiasParaVencer() < 0 ? 1 : 0;
            prox += l.getDiasParaVencer() >= 0 && l.getDiasParaVencer() <= 7 ? 1 : 0;
            r.fila(l.getCodigo(), l.getInsumo().getNombre(), l.getProveedor().getRazonSocial(), l.getFechaIngreso(),
                    l.getFechaVencimiento(), l.getDiasParaVencer(), l.getCantidadInicial(), l.getCantidadDisponible(),
                    l.getInsumo().getUnidadMedida(), l.getCostoUnitario(), l.getValorDisponible());
        }
        r.totales("Total (" + lotes.size() + " lotes)", null, null, null, null, null, null, null, null, null, valor);
        r.resumen("Lotes vencidos: " + vencidos + ". Lotes que vencen en 7 días: " + prox + ".");
        r.resumen("Valor del saldo listado: S/ " + String.format(java.util.Locale.US, "%,.2f", valor) + ".");
        return r;
    }

    // ------------------------------------------------------------------ salidas por producción (kardex)
    public ReporteTabla salidas(InventarioFiltro f, List<String[]> filtrosTexto, Usuario u) throws NegocioException, SQLException {
        List<MovimientoInsumo> salidas = inventarioService.buscarSalidas(f);
        ReporteTabla r = base("Salidas de insumos por producción", "salidas_insumos", u)
                .subtitulo("Periodo: " + f.getDesde().format(DMY) + " al " + f.getHasta().format(DMY) + " · descontadas por lote (FEFO)");
        filtros(r, filtrosTexto);
        r.columna("Fecha y hora", Tipo.FECHA_HORA, 15).columna("Insumo", Tipo.TEXTO, 22).columna("Lote", Tipo.TEXTO, 12)
         .columna("Orden", Tipo.TEXTO, 8).columna("Cantidad", Tipo.DECIMAL, 10).columna("Unidad", Tipo.TEXTO, 6)
         .columna("Costo unit.", Tipo.MONEDA, 10).columna("Costo total", Tipo.MONEDA, 11).columna("Registró", Tipo.TEXTO, 18);
        double costo = 0;
        java.util.Set<Integer> ordenes = new java.util.HashSet<>();
        for (MovimientoInsumo m : salidas) {
            costo += m.getCostoTotal();
            if (m.getIdOrden() != null) {
                ordenes.add(m.getIdOrden());
            }
            r.fila(m.getFecha(), m.getNombreInsumo(), m.getCodigoLote(), m.getIdOrden() == null ? "—" : "N.° " + m.getIdOrden(),
                    m.getCantidad(), m.getUnidad(), m.getCostoUnitario(), m.getCostoTotal(), m.getNombreUsuario());
        }
        r.totales("Total (" + salidas.size() + " movimientos)", null, null, null, null, null, null, costo, null);
        r.resumen("Órdenes de producción involucradas: " + ordenes.size() + ".");
        r.resumen("Costo total de insumos consumidos: S/ " + String.format(java.util.Locale.US, "%,.2f", costo) + ".");
        return r;
    }

    // ------------------------------------------------------------------ consumo histórico de insumos
    public ReporteTabla consumo(InventarioFiltro f, List<String[]> filtrosTexto, Usuario u) throws NegocioException, SQLException {
        List<ConsumoInsumoDTO> filas = reporteService.consumoInsumos(f);
        ReporteTabla r = base("Consumo histórico de insumos", "consumo_insumos", u)
                .subtitulo("Periodo: " + f.getDesde().format(DMY) + " al " + f.getHasta().format(DMY) + " · salidas por órdenes de producción");
        filtros(r, filtrosTexto);
        r.columna("Insumo", Tipo.TEXTO, 28).columna("Unidad", Tipo.TEXTO, 8).columna("Cantidad consumida", Tipo.DECIMAL, 16)
         .columna("N.° de órdenes", Tipo.ENTERO, 12).columna("Costo", Tipo.MONEDA, 14).columna("% del costo", Tipo.DECIMAL, 11);
        double total = filas.stream().mapToDouble(ConsumoInsumoDTO::getCosto).sum();
        for (ConsumoInsumoDTO c : filas) {
            r.fila(c.getInsumo(), c.getUnidad(), c.getCantidad(), c.getNroOrdenes(), c.getCosto(),
                    total == 0 ? 0 : Math.round(c.getCosto() * 1000 / total) / 10.0);
        }
        r.totales("Total (" + filas.size() + " insumos)", null, null, null, total, total == 0 ? null : 100);
        if (!filas.isEmpty()) {
            r.resumen("Insumo de mayor costo: " + filas.get(0).getInsumo() + " (S/ "
                    + String.format(java.util.Locale.US, "%,.2f", filas.get(0).getCosto()) + ").");
        }
        r.resumen("Costo total consumido en el periodo: S/ " + String.format(java.util.Locale.US, "%,.2f", total) + ".");
        return r;
    }

    // ------------------------------------------------------------------ ventas (CUS07)
    public ReporteTabla ventas(int idTienda, String nombreTienda, LocalDate desde, LocalDate hasta, Usuario u)
            throws NegocioException, SQLException {
        ReporteVentas rv = reporteService.generarReporteVentas(idTienda, desde, hasta);
        ReporteTabla r = base("Reporte de ventas", "ventas", u)
                .subtitulo("Periodo: " + desde.format(DMY) + " al " + hasta.format(DMY))
                .filtro("Tienda", nombreTienda);
        r.columna("Fecha", Tipo.FECHA, 12).columna("Tienda", Tipo.TEXTO, 26).columna("N.° de ventas", Tipo.ENTERO, 12)
         .columna("Total vendido", Tipo.MONEDA, 16);
        int n = 0;
        for (ReporteVentaDTO f : rv.getFilas()) {
            n += f.getNroPedidos();
            r.fila(f.getFecha(), f.getTienda(), f.getNroPedidos(), f.getTotalVendido());
        }
        r.totales("Total general", null, n, rv.getTotalGeneral());
        r.resumen("Ticket promedio: S/ " + String.format(java.util.Locale.US, "%,.2f", n == 0 ? 0 : rv.getTotalGeneral() / n) + ".");
        return r;
    }

    // ------------------------------------------------------------------ órdenes de producción
    public ReporteTabla ordenes(ProduccionFiltro f, List<String[]> filtrosTexto, Usuario u) throws SQLException {
        List<OrdenProduccion> ordenes = produccionService.buscarOrdenes(f);
        ReporteTabla r = base("Órdenes de producción", "ordenes_produccion", u)
                .subtitulo("Situación al " + LocalDate.now().format(DMY));
        filtros(r, filtrosTexto);
        r.columna("N.° orden", Tipo.ENTERO, 9).columna("Fecha producción", Tipo.FECHA, 12).columna("Estado", Tipo.TEXTO, 12)
         .columna("Productos a elaborar", Tipo.TEXTO, 46).columna("Unidades", Tipo.ENTERO, 9).columna("Pedidos", Tipo.ENTERO, 8)
         .columna("Jefe de producción", Tipo.TEXTO, 18);
        int unidades = 0;
        int enProceso = 0;
        for (OrdenProduccion o : ordenes) {
            unidades += o.getTotalUnidades();
            enProceso += o.isEnProceso() ? 1 : 0;
            StringBuilder prods = new StringBuilder();
            o.getDetalles().forEach(d -> prods.append(prods.length() == 0 ? "" : ", ").append(d.getCantidad()).append(" ").append(d.getNombreProducto()));
            r.fila(o.getIdOrden(), o.getFechaProduccion(), o.isEnProceso() ? "En proceso" : "Terminada", prods.toString(),
                    o.getTotalUnidades(), o.getNroPedidos(), o.getJefe().getNombreCompleto().trim());
        }
        r.totales("Total (" + ordenes.size() + " órdenes)", null, null, null, unidades, null, null);
        r.resumen("En proceso: " + enProceso + ". Terminadas: " + (ordenes.size() - enProceso) + ".");
        return r;
    }

    // ------------------------------------------------------------------ ayudas
    private ReporteTabla base(String titulo, String archivo, Usuario u) {
        return new ReporteTabla(titulo)
                .nombreArchivo(archivo + "_" + LocalDate.now())
                .generadoPor(u.getNombreCompleto().trim() + " (" + u.getNombreUsuario() + ")");
    }

    /** Filtros aplicados tal como se muestran en pantalla: {nombre, valor, ...}. Sin filtros se indica "Ninguno". */
    private void filtros(ReporteTabla r, List<String[]> filtrosTexto) {
        if (filtrosTexto.isEmpty()) {
            r.filtro("Filtros", "Ninguno (todos los registros)");
        }
        for (String[] f : filtrosTexto) {
            r.filtro(f[0], f[1]);
        }
    }
}
