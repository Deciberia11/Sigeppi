package pe.deliciasdelvalle.sigeppi.servicio;

import java.sql.Connection;
import pe.deliciasdelvalle.sigeppi.modelo.ProduccionFiltro;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import pe.deliciasdelvalle.sigeppi.repository.AuditoriaRepository;
import pe.deliciasdelvalle.sigeppi.repository.RepositoryAbstractFactory;
import pe.deliciasdelvalle.sigeppi.repository.OrdenProduccionRepository;
import pe.deliciasdelvalle.sigeppi.repository.PedidoRepository;
import pe.deliciasdelvalle.sigeppi.repository.RecetaRepository;
import pe.deliciasdelvalle.sigeppi.repository.SolicitudCompraRepository;
import pe.deliciasdelvalle.sigeppi.modelo.DetalleOrden;
import pe.deliciasdelvalle.sigeppi.modelo.EstadoPedido;
import pe.deliciasdelvalle.sigeppi.modelo.Faltante;
import pe.deliciasdelvalle.sigeppi.modelo.InsumosInsuficientesException;
import pe.deliciasdelvalle.sigeppi.modelo.NegocioException;
import pe.deliciasdelvalle.sigeppi.modelo.OrdenProduccion;
import pe.deliciasdelvalle.sigeppi.modelo.Pedido;
import pe.deliciasdelvalle.sigeppi.modelo.Rol;
import pe.deliciasdelvalle.sigeppi.modelo.SolicitudCompra;
import pe.deliciasdelvalle.sigeppi.modelo.Usuario;
import pe.deliciasdelvalle.sigeppi.util.ConexionBDSingleton;

/** CUS04 - Registrar Orden de Producción (incluye CUS05). */
public class ProduccionService {

    private final RecetaRepository recetaRepository;
    private final OrdenProduccionRepository ordenRepository;
    private final SolicitudCompraRepository solicitudRepository;
    private final PedidoRepository pedidoRepository;
    private final AuditoriaRepository auditoriaRepository;
    private final InventarioService inventarioService;

    public ProduccionService() {
        RepositoryAbstractFactory f = RepositoryAbstractFactory.getFactory(RepositoryAbstractFactory.POSTGRES);
        this.recetaRepository = f.getRecetaRepository();
        this.ordenRepository = f.getOrdenProduccionRepository();
        this.solicitudRepository = f.getSolicitudCompraRepository();
        this.pedidoRepository = f.getPedidoRepository();
        this.auditoriaRepository = f.getAuditoriaRepository();
        this.inventarioService = new InventarioService();
    }

    public List<Pedido> listarPedidosPendientes() throws SQLException {
        return pedidoRepository.listar(null, EstadoPedido.REGISTRADO);
    }

    /**
     * Pedidos REGISTRADOS por planificar, filtrados por tienda, tipo, texto (N.° o cliente) y fecha de
     * entrega. Son pocos (solo los pendientes), por eso se filtran en memoria. Los encargos con entrega
     * más cercana salen primero.
     */
    public List<Pedido> listarPedidosPendientes(ProduccionFiltro f) throws SQLException {
        String texto = f.getTexto() == null ? null : f.getTexto().toLowerCase();
        return listarPedidosPendientes().stream()
                .filter(p -> f.getIdTienda() == null || (p.getTienda() != null && p.getTienda().getIdTienda() == f.getIdTienda()))
                .filter(p -> f.getTipoPedido() == null || f.getTipoPedido().equals(p.getTipoPedido()))
                .filter(p -> texto == null || String.valueOf(p.getIdPedido()).equals(texto.replace("#", ""))
                        || (p.getCliente() != null && p.getCliente().getNombres() != null
                            && p.getCliente().getNombres().toLowerCase().contains(texto)))
                .filter(p -> f.getDesde() == null || (p.getFechaEntrega() != null && !p.getFechaEntrega().isBefore(f.getDesde())))
                .filter(p -> f.getHasta() == null || (p.getFechaEntrega() != null && !p.getFechaEntrega().isAfter(f.getHasta())))
                .sorted(java.util.Comparator.comparing((Pedido p) -> p.getFechaEntrega() == null ? LocalDate.MAX : p.getFechaEntrega())
                        .thenComparing(Pedido::getIdPedido))
                .collect(java.util.stream.Collectors.toList());
    }

    public List<OrdenProduccion> buscarOrdenes(ProduccionFiltro filtro) throws SQLException {
        return ordenRepository.buscar(filtro, 100);
    }

    /** Devuelve las alertas de stock mínimo que se generaron al descontar insumos. */
    public List<String> registrarOrden(List<Integer> idsPedidos, Usuario jefe, String ip) throws NegocioException, SQLException {
        if (!jefe.tieneRol(Rol.JEFE_PRODUCCION)) {                       // RN008
            throw new NegocioException("Solo el Jefe de Producción puede registrar órdenes de producción.");
        }
        if (idsPedidos == null || idsPedidos.isEmpty()) {
            throw new NegocioException("Seleccione al menos un pedido.");
        }
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion()) {
            cn.setAutoCommit(false);
            try {
                Map<Integer, Integer> cantidades = ordenRepository.consolidarCantidades(cn, idsPedidos);
                if (cantidades.isEmpty()) {
                    throw new NegocioException("Los pedidos seleccionados ya no están en estado 'Registrado'.");
                }
                Map<Integer, Double> consumo = recetaRepository.calcularConsumo(cn, cantidades);   // RN004

                // RN008: si falta algún insumo, debe existir una solicitud de compra pendiente
                List<Faltante> sinSolicitud = new ArrayList<>();
                for (Faltante f : inventarioService.obtenerFaltantes(cn, consumo)) {
                    if (!solicitudRepository.existePendiente(cn, f.getInsumo().getIdInsumo())) {
                        sinSolicitud.add(f);
                    }
                }
                if (!sinSolicitud.isEmpty()) {
                    throw new InsumosInsuficientesException(sinSolicitud);               // ESC11
                }

                OrdenProduccion orden = new OrdenProduccion();
                orden.setFechaProduccion(LocalDate.now());
                orden.setJefe(jefe);
                cantidades.forEach((idProducto, cant) -> {
                    DetalleOrden d = new DetalleOrden();
                    d.setIdProducto(idProducto);
                    d.setCantidad(cant);
                    orden.getDetalles().add(d);
                });
                int idOrden = ordenRepository.insertar(cn, orden);
                ordenRepository.asignarPedidos(cn, idOrden, idsPedidos);
                for (Integer idPedido : idsPedidos) {
                    pedidoRepository.insertarHistorial(cn, idPedido, EstadoPedido.REGISTRADO,
                            EstadoPedido.EN_PRODUCCION, jefe.getIdUsuario());
                }
                // <<include>> CUS05 - Registrar Salida de Insumos por Producción
                List<String> alertas = inventarioService.registrarSalidaPorProduccion(cn, idOrden, consumo, jefe, ip);
                auditoriaRepository.registrar(cn, jefe.getIdUsuario(), ip, "PRODUCCION", "ORDEN_REGISTRADA", "ord_id=" + idOrden);
                cn.commit();
                return alertas;
            } catch (SQLException | NegocioException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    /** Opción que se le ofrece al Jefe en el ESC11. */
    public void generarSolicitud(int idInsumo, double cantidad, Usuario usuario) throws NegocioException, SQLException {
        if (cantidad <= 0) {
            throw new NegocioException("La cantidad a solicitar debe ser mayor a 0 (RN005).");
        }
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion()) {
            SolicitudCompra s = new SolicitudCompra();
            s.setIdInsumo(idInsumo);
            s.setCantidad(cantidad);
            s.setMotivo("Faltante para orden de producción");
            s.setIdUsuario(usuario.getIdUsuario());
            solicitudRepository.insertar(cn, s);
        }
    }

    // ------------------------------------------------------------------ seguimiento de órdenes
    public List<OrdenProduccion> listarOrdenes() throws SQLException {
        return ordenRepository.listar(50);
    }

    /** Al terminar la producción, los pedidos de la orden pasan a LISTO_ENTREGA (RN007) con su historial. */
    public int terminarOrden(int idOrden, Usuario jefe, String ip) throws NegocioException, SQLException {
        if (!jefe.tieneRol(Rol.JEFE_PRODUCCION)) {
            throw new NegocioException("Solo el Jefe de Producción puede terminar una orden.");
        }
        OrdenProduccion orden = ordenRepository.buscarPorId(idOrden);
        if (orden == null || !"EN_PROCESO".equals(orden.getEstado())) {
            throw new NegocioException("La orden no existe o ya fue terminada.");
        }
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion()) {
            cn.setAutoCommit(false);
            try {
                List<Integer> pedidos = ordenRepository.pedidosEnProduccion(cn, idOrden);
                ordenRepository.terminar(cn, idOrden);
                for (Integer idPedido : pedidos) {
                    pedidoRepository.insertarHistorial(cn, idPedido, EstadoPedido.EN_PRODUCCION, EstadoPedido.LISTO_ENTREGA,
                            jefe.getIdUsuario());
                }
                auditoriaRepository.registrar(cn, jefe.getIdUsuario(), ip, "PRODUCCION", "ORDEN_TERMINADA", "ord_id=" + idOrden);
                cn.commit();
                return pedidos.size();
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }
}
