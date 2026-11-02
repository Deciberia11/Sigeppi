package pe.deliciasdelvalle.sigeppi.modelo;

import java.time.LocalDate;

/**
 * Criterios de búsqueda de usuarios (pantalla de Administración &gt; Usuarios).
 * <p>
 * Se construye con el patrón <b>Builder</b> ({@link UsuarioFiltro.Builder}) porque casi todos los
 * criterios son opcionales: así no hace falta un constructor con 9 parámetros y el objeto queda
 * inmutable una vez creado. Los valores fuera de rango se corrigen en {@link Builder#build()}.
 * <pre>
 * UsuarioFiltro f = UsuarioFiltro.builder()
 *         .texto("rosa").idRol(1).estado(true)
 *         .campoFecha(UsuarioFiltro.CampoFecha.REGISTRO).desde(hoy.minusDays(30))
 *         .pagina(1).tamanoPagina(10)
 *         .build();
 * </pre>
 */
public final class UsuarioFiltro {

    /** Sobre qué fecha se aplica el rango desde/hasta. */
    public enum CampoFecha { REGISTRO, ULTIMO_ACCESO }

    public static final int TAMANO_POR_DEFECTO = 10;
    public static final int TAMANO_MAXIMO = 50;

    private final String texto;
    private final Integer idRol;
    private final Integer idTienda;
    private final Boolean estado;
    private final CampoFecha campoFecha;
    private final LocalDate desde;
    private final LocalDate hasta;
    private final int pagina;
    private final int tamanoPagina;

    private UsuarioFiltro(Builder b) {
        this.texto = b.texto;
        this.idRol = b.idRol;
        this.idTienda = b.idTienda;
        this.estado = b.estado;
        this.campoFecha = b.campoFecha;
        this.desde = b.desde;
        this.hasta = b.hasta;
        this.pagina = b.pagina;
        this.tamanoPagina = b.tamanoPagina;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getTexto() { return texto; }
    public Integer getIdRol() { return idRol; }
    public Integer getIdTienda() { return idTienda; }
    public Boolean getEstado() { return estado; }
    public CampoFecha getCampoFecha() { return campoFecha; }
    public LocalDate getDesde() { return desde; }
    public LocalDate getHasta() { return hasta; }
    public int getPagina() { return pagina; }
    public int getTamanoPagina() { return tamanoPagina; }
    public int getOffset() { return (pagina - 1) * tamanoPagina; }

    /** Patrón Builder: arma el filtro paso a paso; los criterios vacíos simplemente no se aplican. */
    public static final class Builder {
        private String texto;
        private Integer idRol;
        private Integer idTienda;
        private Boolean estado;
        private CampoFecha campoFecha = CampoFecha.REGISTRO;
        private LocalDate desde;
        private LocalDate hasta;
        private int pagina = 1;
        private int tamanoPagina = TAMANO_POR_DEFECTO;

        private Builder() {
        }

        public Builder texto(String texto) {
            this.texto = texto == null || texto.isBlank() ? null : texto.trim();
            return this;
        }

        public Builder idRol(Integer idRol) {
            this.idRol = idRol == null || idRol <= 0 ? null : idRol;
            return this;
        }

        public Builder idTienda(Integer idTienda) {
            this.idTienda = idTienda == null || idTienda <= 0 ? null : idTienda;
            return this;
        }

        public Builder estado(Boolean estado) {
            this.estado = estado;
            return this;
        }

        public Builder campoFecha(CampoFecha campoFecha) {
            this.campoFecha = campoFecha == null ? CampoFecha.REGISTRO : campoFecha;
            return this;
        }

        public Builder desde(LocalDate desde) {
            this.desde = desde;
            return this;
        }

        public Builder hasta(LocalDate hasta) {
            this.hasta = hasta;
            return this;
        }

        public Builder pagina(int pagina) {
            this.pagina = pagina;
            return this;
        }

        public Builder tamanoPagina(int tamanoPagina) {
            this.tamanoPagina = tamanoPagina;
            return this;
        }

        public UsuarioFiltro build() {
            if (pagina < 1) {
                pagina = 1;
            }
            if (tamanoPagina < 1 || tamanoPagina > TAMANO_MAXIMO) {
                tamanoPagina = TAMANO_POR_DEFECTO;
            }
            if (desde != null && hasta != null && desde.isAfter(hasta)) { // si vienen al revés se intercambian
                LocalDate x = desde;
                desde = hasta;
                hasta = x;
            }
            return new UsuarioFiltro(this);
        }
    }
}
