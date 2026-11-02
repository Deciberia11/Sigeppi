package pe.deliciasdelvalle.sigeppi.modelo;

import java.time.LocalDate;

/**
 * Criterios de búsqueda del Jefe de Producción: órdenes de producción y pedidos pendientes de
 * planificar. Patrón <b>Builder</b>.
 */
public final class ProduccionFiltro {

    private final String texto;
    private final String estado;
    private final Integer idTienda;
    private final String tipoPedido;
    private final LocalDate desde;
    private final LocalDate hasta;

    private ProduccionFiltro(Builder b) {
        this.texto = b.texto;
        this.estado = b.estado;
        this.idTienda = b.idTienda;
        this.tipoPedido = b.tipoPedido;
        this.desde = b.desde;
        this.hasta = b.hasta;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getTexto() { return texto; }
    /** EN_PROCESO o TERMINADA (órdenes). */
    public String getEstado() { return estado; }
    public Integer getIdTienda() { return idTienda; }
    /** MOSTRADOR o ESPECIAL (pedidos). */
    public String getTipoPedido() { return tipoPedido; }
    public LocalDate getDesde() { return desde; }
    public LocalDate getHasta() { return hasta; }
    public String getDesdeTexto() { return desde == null ? "" : desde.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")); }
    public String getHastaTexto() { return hasta == null ? "" : hasta.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")); }

    public boolean isActivo() {
        return texto != null || estado != null || idTienda != null || tipoPedido != null || desde != null || hasta != null;
    }

    /** Patrón Builder. */
    public static final class Builder {
        private String texto;
        private String estado;
        private Integer idTienda;
        private String tipoPedido;
        private LocalDate desde;
        private LocalDate hasta;

        private Builder() {
        }

        public Builder texto(String v) { this.texto = v == null || v.isBlank() ? null : v.trim(); return this; }

        public Builder estado(String v) {
            this.estado = "EN_PROCESO".equals(v) || "TERMINADA".equals(v) ? v : null;   // solo valores válidos
            return this;
        }

        public Builder idTienda(Integer v) { this.idTienda = v == null || v <= 0 ? null : v; return this; }

        public Builder tipoPedido(String v) {
            this.tipoPedido = "MOSTRADOR".equals(v) || "ESPECIAL".equals(v) ? v : null;
            return this;
        }

        public Builder desde(LocalDate v) { this.desde = v; return this; }
        public Builder hasta(LocalDate v) { this.hasta = v; return this; }

        public ProduccionFiltro build() {
            if (desde != null && hasta != null && desde.isAfter(hasta)) {
                LocalDate x = desde;
                desde = hasta;
                hasta = x;
            }
            return new ProduccionFiltro(this);
        }
    }
}
