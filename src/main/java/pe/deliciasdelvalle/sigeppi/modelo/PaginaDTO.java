package pe.deliciasdelvalle.sigeppi.modelo;

import java.util.Collections;
import java.util.List;

/**
 * DTO con una página de resultados y los datos para dibujar la paginación.
 * La base de datos devuelve solo las filas de la página (LIMIT/OFFSET), así la
 * pantalla sigue rápida aunque haya miles de registros.
 */
public class PaginaDTO<T> {

    private final List<T> elementos;
    private final int pagina;
    private final int tamanoPagina;
    private final long totalElementos;

    public PaginaDTO(List<T> elementos, int pagina, int tamanoPagina, long totalElementos) {
        this.elementos = elementos == null ? Collections.emptyList() : elementos;
        this.pagina = pagina;
        this.tamanoPagina = tamanoPagina;
        this.totalElementos = totalElementos;
    }

    public List<T> getElementos() { return elementos; }
    public int getPagina() { return pagina; }
    public int getTamanoPagina() { return tamanoPagina; }
    public long getTotalElementos() { return totalElementos; }

    public int getTotalPaginas() {
        return totalElementos == 0 ? 1 : (int) ((totalElementos + tamanoPagina - 1) / tamanoPagina);
    }

    public boolean isTieneAnterior() { return pagina > 1; }
    public boolean isTieneSiguiente() { return pagina < getTotalPaginas(); }

    /** Número del primer registro mostrado (ej. "Mostrando 11–20 de 57"). */
    public long getDesde() { return totalElementos == 0 ? 0 : (long) (pagina - 1) * tamanoPagina + 1; }
    public long getHasta() { return Math.min((long) pagina * tamanoPagina, totalElementos); }
}
