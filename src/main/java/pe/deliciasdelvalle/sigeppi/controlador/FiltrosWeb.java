package pe.deliciasdelvalle.sigeppi.controlador;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pe.deliciasdelvalle.sigeppi.modelo.InventarioFiltro;
import pe.deliciasdelvalle.sigeppi.modelo.ProduccionFiltro;

/**
 * Lee los filtros de la URL y prepara los "chips" de filtros activos que se muestran sobre la
 * tabla (Nielsen 1 y 3: el usuario ve qué está filtrando y puede quitar cada filtro con un clic).
 * Los mismos textos van al encabezado de los reportes exportados.
 * <p>
 * Cada chip es {@code String[]{nombre, valor, urlParaQuitarlo}}.
 */
final class FiltrosWeb {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private FiltrosWeb() {
    }

    // ------------------------------------------------------------------ almacén
    static InventarioFiltro inventario(HttpServletRequest req, LocalDate desdePorDefecto, LocalDate hastaPorDefecto) {
        String tipo = Formulario.texto(req, "clase");
        String estado = Formulario.texto(req, "estado");
        String venc = Formulario.texto(req, "venc");
        return InventarioFiltro.builder()
                .texto(Formulario.texto(req, "q"))
                .perecible("perecible".equals(tipo) ? Boolean.TRUE : "seco".equals(tipo) ? Boolean.FALSE : null)
                .estadoStock("bajo".equals(estado) ? InventarioFiltro.EstadoStock.BAJO_MINIMO
                        : "sin".equals(estado) ? InventarioFiltro.EstadoStock.SIN_STOCK
                        : "normal".equals(estado) ? InventarioFiltro.EstadoStock.NORMAL : null)
                .vencimiento("vencidos".equals(venc) ? InventarioFiltro.Vencimiento.VENCIDOS
                        : "7".equals(venc) ? InventarioFiltro.Vencimiento.PROX_7
                        : "30".equals(venc) ? InventarioFiltro.Vencimiento.PROX_30
                        : "vigentes".equals(venc) ? InventarioFiltro.Vencimiento.VIGENTES : null)
                .idInsumo(Formulario.entero(req, "insumo", 0))
                .idProveedor(Formulario.entero(req, "proveedor", 0))
                .idOrden(Formulario.entero(req, "orden", 0))
                .desde(Formulario.fecha(req, "desde", desdePorDefecto))
                .hasta(Formulario.fecha(req, "hasta", hastaPorDefecto))
                .build();
    }

    /** Chips de los filtros de almacén. {@code nombres} traduce ids de insumo/proveedor a su nombre. */
    static List<String[]> chipsInventario(HttpServletRequest req, InventarioFiltro f, Map<Integer, String> insumos,
                                         Map<Integer, String> proveedores, boolean conFechas) {
        Map<String, String[]> m = new LinkedHashMap<>();
        if (conFechas && f.getDesde() != null && f.getHasta() != null) {
            m.put("desde", new String[]{"Periodo", f.getDesde().format(DMY) + " al " + f.getHasta().format(DMY)});
        }
        if (f.getTexto() != null) {
            m.put("q", new String[]{"Búsqueda", "\"" + f.getTexto() + "\""});
        }
        if (f.getIdInsumo() != null) {
            m.put("insumo", new String[]{"Insumo", insumos.getOrDefault(f.getIdInsumo(), "N.° " + f.getIdInsumo())});
        }
        if (f.getPerecible() != null) {
            m.put("clase", new String[]{"Tipo", f.getPerecible() ? "Perecible" : "Seco"});
        }
        if (f.getEstadoStock() != null) {
            m.put("estado", new String[]{"Estado", f.getEstadoStock() == InventarioFiltro.EstadoStock.BAJO_MINIMO ? "Bajo el mínimo"
                    : f.getEstadoStock() == InventarioFiltro.EstadoStock.SIN_STOCK ? "Sin stock" : "Stock normal"});
        }
        if (f.getVencimiento() != null) {
            m.put("venc", new String[]{"Vencimiento", f.getVencimiento() == InventarioFiltro.Vencimiento.VENCIDOS ? "Vencidos"
                    : f.getVencimiento() == InventarioFiltro.Vencimiento.PROX_7 ? "Vencen en 7 días"
                    : f.getVencimiento() == InventarioFiltro.Vencimiento.PROX_30 ? "Vencen en 30 días" : "Vigentes"});
        }
        if (f.getIdProveedor() != null) {
            m.put("proveedor", new String[]{"Proveedor", proveedores.getOrDefault(f.getIdProveedor(), "N.° " + f.getIdProveedor())});
        }
        if (f.getIdOrden() != null) {
            m.put("orden", new String[]{"Orden", "N.° " + f.getIdOrden()});
        }
        return armar(req, m);
    }

    // ------------------------------------------------------------------ producción
    static ProduccionFiltro produccion(HttpServletRequest req) {
        return ProduccionFiltro.builder()
                .texto(Formulario.texto(req, "q"))
                .estado(Formulario.texto(req, "estado"))
                .idTienda(Formulario.entero(req, "tienda", 0))
                .tipoPedido(Formulario.texto(req, "tipoPedido"))
                .desde(Formulario.fecha(req, "desde", null))
                .hasta(Formulario.fecha(req, "hasta", null))
                .build();
    }

    static List<String[]> chipsProduccion(HttpServletRequest req, ProduccionFiltro f, Map<Integer, String> tiendas, String nombreFechas) {
        Map<String, String[]> m = new LinkedHashMap<>();
        if (f.getTexto() != null) {
            m.put("q", new String[]{"Búsqueda", "\"" + f.getTexto() + "\""});
        }
        if (f.getEstado() != null) {
            m.put("estado", new String[]{"Estado", "EN_PROCESO".equals(f.getEstado()) ? "En proceso" : "Terminada"});
        }
        if (f.getIdTienda() != null) {
            m.put("tienda", new String[]{"Tienda", tiendas.getOrDefault(f.getIdTienda(), "N.° " + f.getIdTienda())});
        }
        if (f.getTipoPedido() != null) {
            m.put("tipoPedido", new String[]{"Tipo", "ESPECIAL".equals(f.getTipoPedido()) ? "Encargo especial" : "Mostrador"});
        }
        if (f.getDesde() != null || f.getHasta() != null) {
            String v = (f.getDesde() == null ? "…" : f.getDesde().format(DMY)) + " al " + (f.getHasta() == null ? "…" : f.getHasta().format(DMY));
            m.put("desde", new String[]{nombreFechas, v});
        }
        return armar(req, m);
    }

    // ------------------------------------------------------------------ ayudas
    /** Agrega a cada chip la URL actual sin ese parámetro (el de fechas quita desde y hasta). */
    private static List<String[]> armar(HttpServletRequest req, Map<String, String[]> m) {
        List<String[]> chips = new ArrayList<>();
        for (Map.Entry<String, String[]> e : m.entrySet()) {
            String quitar = e.getKey().equals("desde") ? "desde,hasta" : e.getKey();
            chips.add(new String[]{e.getValue()[0], e.getValue()[1], urlSin(req, quitar)});
        }
        return chips;
    }

    /** URL de la página actual con los mismos parámetros, menos los indicados (y sin página ni formato). */
    static String urlSin(HttpServletRequest req, String quitar) {
        List<String> fuera = new ArrayList<>(List.of(quitar.split(",")));
        fuera.add("p");
        fuera.add("formato");
        StringBuilder q = new StringBuilder();
        for (Map.Entry<String, String[]> e : req.getParameterMap().entrySet()) {
            if (fuera.contains(e.getKey())) {
                continue;
            }
            for (String v : e.getValue()) {
                if (v == null || v.isEmpty()) {
                    continue;
                }
                q.append(q.length() == 0 ? "?" : "&").append(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8))
                 .append('=').append(URLEncoder.encode(v, StandardCharsets.UTF_8));
            }
        }
        return req.getContextPath() + req.getServletPath() + q;
    }

    /** Parámetros actuales como query string (para armar los enlaces de exportación). */
    static String queryActual(HttpServletRequest req) {
        String url = urlSin(req, "");
        int i = url.indexOf('?');
        return i < 0 ? "" : url.substring(i + 1);
    }
}
