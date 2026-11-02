package pe.deliciasdelvalle.sigeppi.reporte;

/** Patrón Factory: devuelve la estrategia de exportación según el formato pedido ("xlsx" o "pdf"). */
public final class ReporteExportFactory {

    private static final ReporteExportStrategy EXCEL = new ExcelReporteExportStrategy();
    private static final ReporteExportStrategy PDF = new PdfReporteExportStrategy();

    private ReporteExportFactory() {
    }

    public static ReporteExportStrategy crear(String formato) {
        if ("pdf".equalsIgnoreCase(formato)) {
            return PDF;
        }
        if ("xlsx".equalsIgnoreCase(formato) || "excel".equalsIgnoreCase(formato)) {
            return EXCEL;
        }
        throw new IllegalArgumentException("Formato de exportación no soportado: " + formato);
    }
}
