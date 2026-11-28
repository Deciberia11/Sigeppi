package pe.deliciasdelvalle.sigeppi.servicio;

import pe.deliciasdelvalle.sigeppi.modelo.SolicitudCompra;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import pe.deliciasdelvalle.sigeppi.repository.AuditoriaRepository;
import pe.deliciasdelvalle.sigeppi.repository.RepositoryAbstractFactory;
import pe.deliciasdelvalle.sigeppi.repository.InsumoRepository;
import pe.deliciasdelvalle.sigeppi.repository.LoteInsumoRepository;
import pe.deliciasdelvalle.sigeppi.repository.MovimientoRepository;
import pe.deliciasdelvalle.sigeppi.repository.ProveedorRepository;
import pe.deliciasdelvalle.sigeppi.repository.SolicitudCompraRepository;
import pe.deliciasdelvalle.sigeppi.modelo.Faltante;
import pe.deliciasdelvalle.sigeppi.modelo.Insumo;
import pe.deliciasdelvalle.sigeppi.modelo.InventarioFiltro;
import pe.deliciasdelvalle.sigeppi.modelo.LoteInsumo;
import pe.deliciasdelvalle.sigeppi.modelo.MovimientoInsumo;
import pe.deliciasdelvalle.sigeppi.modelo.NegocioException;
import pe.deliciasdelvalle.sigeppi.modelo.Proveedor;
import pe.deliciasdelvalle.sigeppi.modelo.Usuario;
import pe.deliciasdelvalle.sigeppi.util.ConexionBDSingleton;

/** CUS05 - Registrar Salida de Insumos por Producción y CUS06 - Registrar Ingreso de Insumos. */
public class InventarioService {

    private final InsumoRepository insumoRepository;
    private final LoteInsumoRepository loteRepository;
    private final MovimientoRepository movimientoRepository;
    private final SolicitudCompraRepository solicitudRepository;
    private final AuditoriaRepository auditoriaRepository;
    private final ProveedorRepository proveedorRepository;

    public InventarioService() {
        RepositoryAbstractFactory f = RepositoryAbstractFactory.getFactory(RepositoryAbstractFactory.POSTGRES);
        this.insumoRepository = f.getInsumoRepository();
        this.loteRepository = f.getLoteInsumoRepository();
        this.movimientoRepository = f.getMovimientoRepository();
        this.solicitudRepository = f.getSolicitudCompraRepository();
        this.auditoriaRepository = f.getAuditoriaRepository();
        this.proveedorRepository = f.getProveedorRepository();
    }

    public List<Insumo> listarInsumos() throws SQLException {
        return insumoRepository.listar();
    }

    public List<Proveedor> listarProveedores() throws SQLException {
        return proveedorRepository.listar();
    }

    public List<Faltante> obtenerFaltantes(Connection cn, Map<Integer, Double> consumo) throws SQLException {
        List<Faltante> faltantes = new ArrayList<>();
        for (Map.Entry<Integer, Double> e : consumo.entrySet()) {
            Insumo insumo = insumoRepository.buscarPorId(cn, e.getKey());
            if (insumo.getStockActual() < e.getValue()) {
                Faltante f = new Faltante();
                f.setInsumo(insumo);
                f.setRequerido(e.getValue());
                f.setDisponible(insumo.getStockActual());
                faltantes.add(f);
            }
        }
        return faltantes;
    }

    // ------------------------------------------------------------------ CUS05
    /**
     * Se ejecuta dentro de la transacción de la orden. Descuenta por lotes FEFO (primero vence, primero sale).
     * Si un insumo queda bajo el mínimo y no tiene una compra pendiente, genera la solicitud de compra.
     */
    public List<String> registrarSalidaPorProduccion(Connection cn, int idOrden, Map<Integer, Double> consumo,
                                                     Usuario usuario, String ip) throws SQLException {
        List<String> alertas = new ArrayList<>();
        for (Map.Entry<Integer, Double> e : consumo.entrySet()) {
            int idInsumo = e.getKey();
            double pendiente = e.getValue();
            double descontado = 0;
            for (LoteInsumo lote : loteRepository.listarDisponiblesPorVencimiento(cn, idInsumo)) {
                if (pendiente <= 0) {
                    break;
                }
                double aDescontar = Math.min(pendiente, lote.getCantidadDisponible());
                loteRepository.descontar(cn, lote.getIdLote(), aDescontar);

                MovimientoInsumo mov = new MovimientoInsumo();
                mov.setTipo("SALIDA");
                mov.setIdLote(lote.getIdLote());
                mov.setIdOrden(idOrden);
                mov.setIdUsuario(usuario.getIdUsuario());
                mov.setCantidad(aDescontar);
                mov.setMotivo("Producción - orden " + idOrden);
                movimientoRepository.insertar(cn, mov);

                pendiente -= aDescontar;
                descontado += aDescontar;
            }
            // ESC10: si no alcanzó, se descuenta solo lo disponible (la compra ya está pendiente)
            insumoRepository.actualizarStock(cn, idInsumo, -descontado);

            Insumo insumo = insumoRepository.buscarPorId(cn, idInsumo);
            if (insumo.estaBajoMinimo()) {                                             // ESC13
                String alerta = "El insumo " + insumo.getNombre() + " quedó por debajo del stock mínimo ("
                        + insumo.getStockActual() + " " + insumo.getUnidadMedida() + ").";
                if (!solicitudRepository.existePendiente(cn, idInsumo)) {              // Tabla 18: compra automática
                    SolicitudCompra s = new SolicitudCompra();
                    s.setIdInsumo(idInsumo);
                    s.setCantidad(cantidadAReponer(insumo));
                    s.setMotivo("Automática: stock bajo el mínimo tras la orden " + idOrden);
                    s.setIdUsuario(usuario.getIdUsuario());
                    int idSolicitud = solicitudRepository.insertar(cn, s);
                    auditoriaRepository.registrar(cn, usuario.getIdUsuario(), ip, "INVENTARIO", "SOLICITUD_AUTOMATICA",
                            "sol_id=" + idSolicitud);
                    alerta += " Se generó la solicitud de compra N.° " + idSolicitud + ".";
                }
                alertas.add(alerta);
            }
        }
        return alertas;
    }

    /** Factor de la solicitud automática: se pide lo necesario para volver a tener el doble del stock mínimo. */
    static final int FACTOR_REPOSICION = 2;

    static double cantidadAReponer(Insumo insumo) {
        double cantidad = insumo.getStockMinimo() * FACTOR_REPOSICION - insumo.getStockActual();
        return Math.round(cantidad * 1000) / 1000.0;                                   // 3 decimales, como NUMERIC(12,3)
    }

    public List<MovimientoInsumo> listarSalidas(LocalDate desde, LocalDate hasta) throws SQLException {
        return movimientoRepository.listarSalidas(desde, hasta);
    }

    // ------------------------------------------------------------------ CUS06
    public int registrarIngreso(LoteInsumo lote, Usuario usuario, String ip) throws NegocioException, SQLException {
        validar(lote);
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion()) {
            cn.setAutoCommit(false);
            try {
                int idLote = loteRepository.insertar(cn, lote);

                MovimientoInsumo mov = new MovimientoInsumo();
                mov.setTipo("INGRESO");
                mov.setIdLote(idLote);
                mov.setIdUsuario(usuario.getIdUsuario());
                mov.setCantidad(lote.getCantidadInicial());
                mov.setMotivo("Compra a proveedor");
                movimientoRepository.insertar(cn, mov);

                insumoRepository.actualizarStock(cn, lote.getInsumo().getIdInsumo(), lote.getCantidadInicial());
                solicitudRepository.marcarAtendidas(cn, lote.getInsumo().getIdInsumo());
                auditoriaRepository.registrar(cn, usuario.getIdUsuario(), ip, "INVENTARIO", "INGRESO_STOCK", "lot_id=" + idLote);
                cn.commit();
                return idLote;
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    void validar(LoteInsumo lote) throws NegocioException {
        if (lote.getInsumo() == null || lote.getProveedor() == null) {
            throw new NegocioException("Seleccione el insumo y el proveedor.");
        }
        if (lote.getCantidadInicial() <= 0 || lote.getCostoUnitario() < 0) {                   // RN005 - ESC16
            throw new NegocioException("La cantidad debe ser mayor a 0 y el costo no puede ser negativo (RN005).");
        }
        if (lote.getFechaIngreso() == null || lote.getFechaVencimiento() == null
                || !lote.getFechaVencimiento().isAfter(lote.getFechaIngreso())) {             // RN006 - ESC15
            throw new NegocioException("La fecha de vencimiento debe ser posterior a la fecha de ingreso (RN006).");
        }
    }

    // ------------------------------------------------------------------ stock y lotes (control de stock)
    public List<LoteInsumo> listarLotesConSaldo() throws SQLException {
        return loteRepository.listarConSaldo();
    }

    /** Insumos filtrados; los que están bajo el mínimo salen primero. */
    public List<Insumo> buscarInsumos(InventarioFiltro filtro) throws SQLException {
        return insumoRepository.buscar(filtro);
    }

    public List<LoteInsumo> buscarLotes(InventarioFiltro filtro) throws SQLException {
        return loteRepository.buscarConSaldo(filtro);
    }

    /** Salidas por producción; el rango de fechas es obligatorio y como máximo de un año. */
    public List<MovimientoInsumo> buscarSalidas(InventarioFiltro filtro) throws NegocioException, SQLException {
        validarRango(filtro.getDesde(), filtro.getHasta());
        return movimientoRepository.buscarSalidas(filtro);
    }

    /** Insumos bajo el mínimo (alerta automática de la pantalla de stock). */
    public List<Insumo> insumosBajoMinimo() throws SQLException {
        return insumoRepository.buscar(InventarioFiltro.builder().estadoStock(InventarioFiltro.EstadoStock.BAJO_MINIMO).build());
    }

    static void validarRango(LocalDate desde, LocalDate hasta) throws NegocioException {
        if (desde == null || hasta == null) {
            throw new NegocioException("Seleccione la fecha inicial y la fecha final.");
        }
        if (desde.isAfter(hasta)) {
            throw new NegocioException("La fecha inicial no puede ser mayor a la fecha final.");
        }
        if (desde.plusYears(1).isBefore(hasta)) {
            throw new NegocioException("El rango de fechas no puede ser mayor a un año. Acorte el periodo.");
        }
    }

    // ------------------------------------------------------------------ solicitudes de compra (gestión de abastecimiento)
    public List<SolicitudCompra> listarSolicitudes(String estado) throws SQLException {
        return solicitudRepository.listar(estado);
    }

    public void crearSolicitud(SolicitudCompra s, Usuario usuario, String ip) throws NegocioException, SQLException {
        if (s.getCantidad() <= 0) {
            throw new NegocioException("La cantidad a solicitar debe ser mayor a 0 (RN005).");
        }
        s.setIdUsuario(usuario.getIdUsuario());
        if (s.getMotivo() == null || s.getMotivo().isBlank()) {
            s.setMotivo("Reposición de stock");
        }
        try (Connection cn = ConexionBDSingleton.getInstancia().getConexion()) {
            int id = solicitudRepository.insertar(cn, s);
            auditoriaRepository.registrar(cn, usuario.getIdUsuario(), ip, "INVENTARIO", "SOLICITUD_CREADA", "sol_id=" + id);
            avisarAlProveedor(cn, s, id, usuario);
        }
    }

    /** Tabla 25: avisa por correo al proveedor elegido; si no hay proveedor o correo, solo queda la solicitud. */
    private void avisarAlProveedor(Connection cn, SolicitudCompra s, int idSolicitud, Usuario usuario) throws SQLException {
        if (s.getIdProveedor() == null) {
            return;
        }
        Proveedor proveedor = proveedorRepository.listar().stream()
                .filter(p -> p.getIdProveedor() == s.getIdProveedor()).findFirst().orElse(null);
        if (proveedor == null || proveedor.getCorreo() == null || proveedor.getCorreo().isBlank()) {
            return;
        }
        Insumo insumo = insumoRepository.buscarPorId(cn, s.getIdInsumo());
        s.setIdSolicitud(idSolicitud);
        s.setNombreInsumo(insumo.getNombre());
        s.setUnidad(insumo.getUnidadMedida());
        s.setNombreProveedor(proveedor.getRazonSocial());
        s.setCorreoProveedor(proveedor.getCorreo().trim());
        CorreoService.enviarSolicitudCompra(s, usuario.getNombreCompleto());
    }

    public void cambiarEstadoSolicitud(int idSolicitud, String estado, Usuario usuario, String ip)
            throws NegocioException, SQLException {
        if (!"ATENDIDA".equals(estado) && !"ANULADA".equals(estado)) {
            throw new NegocioException("Estado de solicitud no válido.");
        }
        solicitudRepository.cambiarEstado(idSolicitud, estado);
        auditoriaRepository.registrar(usuario.getIdUsuario(), ip, "INVENTARIO", "SOLICITUD_" + estado, "sol_id=" + idSolicitud);
    }
}
