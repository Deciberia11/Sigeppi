package pe.deliciasdelvalle.sigeppi.reporte;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Datos de un reporte tabular, independientes del formato de salida. Las estrategias
 * {@link ReporteExportStrategy} (Excel, PDF) lo convierten en el archivo final.
 * <p>
 * Todo reporte lleva: empresa, título, subtítulo/periodo, quién lo generó y cuándo, los filtros
 * aplicados, la tabla con encabezados, fila de totales y un resumen. El PDF agrega número de página.
 */
public class ReporteTabla {

    public static final String EMPRESA = "Panadería y Pastelería Delicias del Valle S.A.C.";
    public static final String SISTEMA = "SIGEPPI - Sistema de Gestión de Pedidos, Producción e Inventario";

    /** Tipo de dato de una columna: define alineación y formato numérico. */
    public enum Tipo { TEXTO, ENTERO, DECIMAL, MONEDA, FECHA, FECHA_HORA }

    /** Columna del reporte. {@code ancho} es el ancho aproximado en caracteres. */
    public static final class Columna {
        private final String titulo;
        private final Tipo tipo;
        private final int ancho;

        public Columna(String titulo, Tipo tipo, int ancho) {
            this.titulo = titulo;
            this.tipo = tipo;
            this.ancho = ancho;
        }

        public String getTitulo() { return titulo; }
        public Tipo getTipo() { return tipo; }
        public int getAncho() { return ancho; }
        public boolean isNumerica() { return tipo == Tipo.ENTERO || tipo == Tipo.DECIMAL || tipo == Tipo.MONEDA; }
    }

    private final String titulo;
    private String subtitulo = "";
    private String generadoPor = "";
    private LocalDateTime generadoEn = LocalDateTime.now();
    private String nombreArchivo = "reporte";
    private final Map<String, String> filtros = new LinkedHashMap<>();
    private final List<Columna> columnas = new ArrayList<>();
    private final List<Object[]> filas = new ArrayList<>();
    private Object[] totales;
    private final List<String> resumen = new ArrayList<>();

    public ReporteTabla(String titulo) {
        this.titulo = titulo;
    }

    // ------------------------------------------------------------ armado fluido
    public ReporteTabla subtitulo(String s) { this.subtitulo = s == null ? "" : s; return this; }
    public ReporteTabla generadoPor(String s) { this.generadoPor = s == null ? "" : s; return this; }
    public ReporteTabla generadoEn(LocalDateTime t) { this.generadoEn = t; return this; }
    public ReporteTabla nombreArchivo(String s) { this.nombreArchivo = s; return this; }

    /** Agrega un filtro aplicado; los vacíos se muestran como "Todos". */
    public ReporteTabla filtro(String nombre, String valor) {
        filtros.put(nombre, valor == null || valor.isBlank() ? "Todos" : valor);
        return this;
    }

    public ReporteTabla columna(String titulo, Tipo tipo, int ancho) {
        columnas.add(new Columna(titulo, tipo, ancho));
        return this;
    }

    public ReporteTabla fila(Object... valores) {
        if (valores.length != columnas.size()) {
            throw new IllegalArgumentException("La fila tiene " + valores.length + " valores y hay " + columnas.size() + " columnas");
        }
        filas.add(valores);
        return this;
    }

    /** Fila de totales (null en las columnas que no se suman). */
    public ReporteTabla totales(Object... valores) {
        this.totales = valores;
        return this;
    }

    public ReporteTabla resumen(String linea) {
        resumen.add(linea);
        return this;
    }

    // ------------------------------------------------------------ lectura
    public String getTitulo() { return titulo; }
    public String getSubtitulo() { return subtitulo; }
    public String getGeneradoPor() { return generadoPor; }
    public LocalDateTime getGeneradoEn() { return generadoEn; }
    public String getNombreArchivo() { return nombreArchivo; }
    public Map<String, String> getFiltros() { return Collections.unmodifiableMap(filtros); }
    public List<Columna> getColumnas() { return Collections.unmodifiableList(columnas); }
    public List<Object[]> getFilas() { return Collections.unmodifiableList(filas); }
    public Object[] getTotales() { return totales; }
    public List<String> getResumen() { return Collections.unmodifiableList(resumen); }
}
