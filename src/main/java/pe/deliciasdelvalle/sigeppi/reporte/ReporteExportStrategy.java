package pe.deliciasdelvalle.sigeppi.reporte;

import java.io.IOException;
import java.io.OutputStream;

/**
 * Patrón <b>Strategy</b>: cada formato de exportación (Excel, PDF) es una estrategia
 * intercambiable. El servlet no sabe cómo se arma cada archivo; solo elige la estrategia
 * con {@link ReporteExportFactory} y la ejecuta.
 */
public interface ReporteExportStrategy {

    /** Tipo MIME para la cabecera Content-Type. */
    String getContentType();

    /** Extensión del archivo sin punto (xlsx, pdf). */
    String getExtension();

    void exportar(ReporteTabla reporte, OutputStream salida) throws IOException;
}
