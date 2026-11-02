package pe.deliciasdelvalle.sigeppi.repository.impl;

import pe.deliciasdelvalle.sigeppi.repository.RepositoryAbstractFactory;
import pe.deliciasdelvalle.sigeppi.repository.UsuarioRepository;
import pe.deliciasdelvalle.sigeppi.repository.AuditoriaRepository;
import pe.deliciasdelvalle.sigeppi.repository.ClienteRepository;
import pe.deliciasdelvalle.sigeppi.repository.ProductoRepository;
import pe.deliciasdelvalle.sigeppi.repository.PedidoRepository;
import pe.deliciasdelvalle.sigeppi.repository.ComprobanteRepository;
import pe.deliciasdelvalle.sigeppi.repository.RecetaRepository;
import pe.deliciasdelvalle.sigeppi.repository.OrdenProduccionRepository;
import pe.deliciasdelvalle.sigeppi.repository.SolicitudCompraRepository;
import pe.deliciasdelvalle.sigeppi.repository.InsumoRepository;
import pe.deliciasdelvalle.sigeppi.repository.LoteInsumoRepository;
import pe.deliciasdelvalle.sigeppi.repository.MovimientoRepository;
import pe.deliciasdelvalle.sigeppi.repository.ReporteRepository;
import pe.deliciasdelvalle.sigeppi.repository.TiendaRepository;
import pe.deliciasdelvalle.sigeppi.repository.ProveedorRepository;
import pe.deliciasdelvalle.sigeppi.repository.PanelRepository;

/** Patrón Abstract Factory: fábrica concreta que devuelve las implementaciones {@code *RepositoryImpl} para PostgreSQL. */
public class PostgresRepositoryFactory extends RepositoryAbstractFactory {

    @Override
    public UsuarioRepository getUsuarioRepository() {
        return new UsuarioRepositoryImpl();
    }

    @Override
    public AuditoriaRepository getAuditoriaRepository() {
        return new AuditoriaRepositoryImpl();
    }

    @Override
    public ClienteRepository getClienteRepository() {
        return new ClienteRepositoryImpl();
    }

    @Override
    public ProductoRepository getProductoRepository() {
        return new ProductoRepositoryImpl();
    }

    @Override
    public PedidoRepository getPedidoRepository() {
        return new PedidoRepositoryImpl();
    }

    @Override
    public ComprobanteRepository getComprobanteRepository() {
        return new ComprobanteRepositoryImpl();
    }

    @Override
    public RecetaRepository getRecetaRepository() {
        return new RecetaRepositoryImpl();
    }

    @Override
    public OrdenProduccionRepository getOrdenProduccionRepository() {
        return new OrdenProduccionRepositoryImpl();
    }

    @Override
    public SolicitudCompraRepository getSolicitudCompraRepository() {
        return new SolicitudCompraRepositoryImpl();
    }

    @Override
    public InsumoRepository getInsumoRepository() {
        return new InsumoRepositoryImpl();
    }

    @Override
    public LoteInsumoRepository getLoteInsumoRepository() {
        return new LoteInsumoRepositoryImpl();
    }

    @Override
    public MovimientoRepository getMovimientoRepository() {
        return new MovimientoRepositoryImpl();
    }

    @Override
    public ReporteRepository getReporteRepository() {
        return new ReporteRepositoryImpl();
    }
    @Override
    public TiendaRepository getTiendaRepository() {
        return new TiendaRepositoryImpl();
    }

    @Override
    public ProveedorRepository getProveedorRepository() {
        return new ProveedorRepositoryImpl();
    }

    @Override
    public PanelRepository getPanelRepository() {
        return new PanelRepositoryImpl();
    }
}
