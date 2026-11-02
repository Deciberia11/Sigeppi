package pe.deliciasdelvalle.sigeppi.repository;

import pe.deliciasdelvalle.sigeppi.repository.impl.PostgresRepositoryFactory;

/**
 * Patrón <b>Abstract Factory</b> (fábrica de repositorios).
 * <p>
 * Los servicios piden cada {@code *Repository} a esta fábrica y no saben qué base de datos hay
 * detrás: solo conocen las interfaces del paquete {@code repository}. La fábrica concreta
 * ({@code PostgresRepositoryFactory}) devuelve las clases {@code *RepositoryImpl} del paquete
 * {@code repository.impl}. Si mañana se cambia de motor, solo se agrega otra fábrica (RNF-10).
 * <p>
 * La fábrica concreta se crea una sola vez y se reutiliza (no guarda estado).
 */
public abstract class RepositoryAbstractFactory {

    public static final int POSTGRES = 1;

    private static volatile RepositoryAbstractFactory postgres;

    public static RepositoryAbstractFactory getFactory(int tipo) {
        if (tipo == POSTGRES) {
            if (postgres == null) {
                synchronized (RepositoryAbstractFactory.class) {
                    if (postgres == null) {
                        postgres = new PostgresRepositoryFactory();
                    }
                }
            }
            return postgres;
        }
        throw new IllegalArgumentException("Tipo de base de datos no soportado: " + tipo);
    }

    public abstract UsuarioRepository getUsuarioRepository();
    public abstract AuditoriaRepository getAuditoriaRepository();
    public abstract ClienteRepository getClienteRepository();
    public abstract ProductoRepository getProductoRepository();
    public abstract PedidoRepository getPedidoRepository();
    public abstract ComprobanteRepository getComprobanteRepository();
    public abstract RecetaRepository getRecetaRepository();
    public abstract OrdenProduccionRepository getOrdenProduccionRepository();
    public abstract SolicitudCompraRepository getSolicitudCompraRepository();
    public abstract InsumoRepository getInsumoRepository();
    public abstract LoteInsumoRepository getLoteInsumoRepository();
    public abstract MovimientoRepository getMovimientoRepository();
    public abstract ReporteRepository getReporteRepository();
    public abstract TiendaRepository getTiendaRepository();
    public abstract ProveedorRepository getProveedorRepository();
    public abstract PanelRepository getPanelRepository();
}
