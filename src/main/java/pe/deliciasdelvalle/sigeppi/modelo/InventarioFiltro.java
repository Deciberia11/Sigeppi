package pe.deliciasdelvalle.sigeppi.modelo;

import java.time.LocalDate;

/**
 * Criterios de búsqueda de las pantallas de almacén: stock de insumos, lotes, salidas por
 * producción y consumo de insumos. Patrón <b>Builder</b>: todos los criterios son opcionales y
 * el objeto queda inmutable.
 */
public final class InventarioFiltro {

    /** Estado del stock de un insumo respecto a su mínimo. */
    public enum EstadoStock { BAJO_MINIMO, SIN_STOCK, NORMAL }

    /** Situación de vencimiento de un lote. */
    public enum Vencimiento { VENCIDOS, PROX_7, PROX_30, VIGENTES }

    private final String texto;
    private final Boolean perecible;
    private final EstadoStock estadoStock;
    private final Vencimiento vencimiento;
    private final Integer idInsumo;
    private final Integer idProveedor;
    private final Integer idOrden;
    private final LocalDate desde;
    private final LocalDate hasta;

    private InventarioFiltro(Builder b) {
        this.texto = b.texto;
        this.perecible = b.perecible;
        this.estadoStock = b.estadoStock;
        this.vencimiento = b.vencimiento;
        this.idInsumo = b.idInsumo;
        this.idProveedor = b.idProveedor;
        this.idOrden = b.idOrden;
        this.desde = b.desde;
        this.hasta = b.hasta;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Filtro sin criterios: trae todo. */
    public static InventarioFiltro todos() {
        return new Builder().build();
    }

    public String getTexto() { return texto; }
    public Boolean getPerecible() { return perecible; }
    public EstadoStock getEstadoStock() { return estadoStock; }
    public Vencimiento getVencimiento() { return vencimiento; }
    public Integer getIdInsumo() { return idInsumo; }
    public Integer getIdProveedor() { return idProveedor; }
    public Integer getIdOrden() { return idOrden; }
    public LocalDate getDesde() { return desde; }
    public LocalDate getHasta() { return hasta; }
    public String getDesdeTexto() { return desde == null ? "" : desde.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")); }
    public String getHastaTexto() { return hasta == null ? "" : hasta.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")); }

    /** true si el usuario aplicó al menos un criterio (para mostrar "Limpiar filtros"). */
    public boolean isActivo() {
        return texto != null || perecible != null || estadoStock != null || vencimiento != null
                || idInsumo != null || idProveedor != null || idOrden != null;
    }

    /** Patrón Builder. */
    public static final class Builder {
        private String texto;
        private Boolean perecible;
        private EstadoStock estadoStock;
        private Vencimiento vencimiento;
        private Integer idInsumo;
        private Integer idProveedor;
        private Integer idOrden;
        private LocalDate desde;
        private LocalDate hasta;

        private Builder() {
        }

        public Builder texto(String v) { this.texto = v == null || v.isBlank() ? null : v.trim(); return this; }
        public Builder perecible(Boolean v) { this.perecible = v; return this; }
        public Builder estadoStock(EstadoStock v) { this.estadoStock = v; return this; }
        public Builder vencimiento(Vencimiento v) { this.vencimiento = v; return this; }
        public Builder idInsumo(Integer v) { this.idInsumo = v == null || v <= 0 ? null : v; return this; }
        public Builder idProveedor(Integer v) { this.idProveedor = v == null || v <= 0 ? null : v; return this; }
        public Builder idOrden(Integer v) { this.idOrden = v == null || v <= 0 ? null : v; return this; }
        public Builder desde(LocalDate v) { this.desde = v; return this; }
        public Builder hasta(LocalDate v) { this.hasta = v; return this; }

        public InventarioFiltro build() {
            if (desde != null && hasta != null && desde.isAfter(hasta)) {   // si vienen al revés se intercambian
                LocalDate x = desde;
                desde = hasta;
                hasta = x;
            }
            return new InventarioFiltro(this);
        }
    }
}
