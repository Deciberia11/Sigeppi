package pe.deliciasdelvalle.sigeppi.modelo;

/** Insumo del almacén. */
public class Insumo {
    private int idInsumo;
    private String nombre;
    private String unidadMedida;
    private double stockActual;
    private double stockMinimo;
    private boolean perecible;

    /** Valor del stock (lo calcula la consulta con el costo de los lotes con saldo). */
    private double valorStock;

    public double getValorStock() { return valorStock; }
    public void setValorStock(double valorStock) { this.valorStock = valorStock; }
    public boolean isBajoMinimo() { return stockActual < stockMinimo; }
    public boolean isSinStock() { return stockActual <= 0; }
    /** Cobertura del stock respecto al mínimo, en % (máx. 200 para las barras). */
    public long getCobertura() {
        if (stockMinimo <= 0) {
            return stockActual > 0 ? 200 : 0;
        }
        return Math.min(200, Math.round(stockActual * 100 / stockMinimo));
    }
    /** Cantidad sugerida para volver al doble del mínimo (punto de reposición simple). */
    public double getSugeridoCompra() {
        return Math.max(0, stockMinimo * 2 - stockActual);
    }

    public int getIdInsumo() { return idInsumo; }
    public void setIdInsumo(int idInsumo) { this.idInsumo = idInsumo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getUnidadMedida() { return unidadMedida; }
    public void setUnidadMedida(String unidadMedida) { this.unidadMedida = unidadMedida; }
    public double getStockActual() { return stockActual; }
    public void setStockActual(double stockActual) { this.stockActual = stockActual; }
    public double getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(double stockMinimo) { this.stockMinimo = stockMinimo; }
    public boolean isPerecible() { return perecible; }
    public void setPerecible(boolean perecible) { this.perecible = perecible; }

    public boolean estaBajoMinimo() {
        return stockActual < stockMinimo;
    }
}
