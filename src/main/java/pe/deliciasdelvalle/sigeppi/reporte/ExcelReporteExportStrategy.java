package pe.deliciasdelvalle.sigeppi.reporte;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Patrón Strategy: exporta el reporte a Excel (.xlsx, formato Office Open XML).
 * <p>
 * Se arma el archivo directamente (un .xlsx es un ZIP con varios XML), así no se necesita
 * ninguna librería extra. Incluye: encabezado de empresa, título, periodo, usuario y fecha de
 * generación, filtros aplicados, tabla con formato numérico/moneda/fecha, fila de totales,
 * filtro automático en los encabezados, paneles inmovilizados y configuración de impresión
 * (horizontal, ajustado al ancho, con número de página).
 */
public class ExcelReporteExportStrategy implements ReporteExportStrategy {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final LocalDate EPOCA_EXCEL = LocalDate.of(1899, 12, 30);

    // índices de estilos (cellXfs) definidos en styles()
    private static final int S_EMPRESA = 1, S_TITULO = 2, S_META = 3, S_ENCABEZADO = 4, S_TEXTO = 5, S_ENTERO = 6,
            S_DECIMAL = 7, S_MONEDA = 8, S_FECHA = 9, S_FECHA_HORA = 10, S_TOT_TEXTO = 11, S_TOT_ENTERO = 12,
            S_TOT_DECIMAL = 13, S_TOT_MONEDA = 14, S_NEGRITA = 15, S_NORMAL = 16;

    @Override
    public String getContentType() {
        return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    }

    @Override
    public String getExtension() {
        return "xlsx";
    }

    @Override
    public void exportar(ReporteTabla r, OutputStream salida) throws IOException {
        ZipOutputStream zip = new ZipOutputStream(salida, StandardCharsets.UTF_8);
        entrada(zip, "[Content_Types].xml", CONTENT_TYPES);
        entrada(zip, "_rels/.rels", RELS);
        entrada(zip, "docProps/core.xml", core(r));
        entrada(zip, "xl/workbook.xml", workbook(r));
        entrada(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS);
        entrada(zip, "xl/styles.xml", styles());
        entrada(zip, "xl/worksheets/sheet1.xml", hoja(r));
        zip.finish();   // no se cierra el OutputStream del servlet
    }

    // ================================================================ hoja
    private String hoja(ReporteTabla r) {
        List<ReporteTabla.Columna> cols = r.getColumnas();
        int n = Math.max(cols.size(), 1);
        String ultimaCol = letra(n - 1);
        StringBuilder filas = new StringBuilder();
        StringBuilder merges = new StringBuilder();
        int fila = 1;

        // ---- encabezado del reporte
        fila = celdaTitulo(filas, merges, fila, ReporteTabla.EMPRESA, S_EMPRESA, ultimaCol, 18);
        fila = celdaTitulo(filas, merges, fila, r.getTitulo(), S_TITULO, ultimaCol, 24);
        if (!r.getSubtitulo().isEmpty()) {
            fila = celdaTitulo(filas, merges, fila, r.getSubtitulo(), S_NORMAL, ultimaCol, 0);
        }
        fila = celdaTitulo(filas, merges, fila, "Generado por: " + r.getGeneradoPor() + "   ·   Fecha y hora: "
                + r.getGeneradoEn().format(FECHA_HORA) + "   ·   " + ReporteTabla.SISTEMA, S_META, ultimaCol, 0);
        fila++;

        // ---- filtros aplicados
        if (!r.getFiltros().isEmpty()) {
            filas.append("<row r=\"").append(fila).append("\">");
            celdaTexto(filas, "A" + fila, "Filtros aplicados", S_NEGRITA);
            filas.append("</row>");
            fila++;
            for (Map.Entry<String, String> e : r.getFiltros().entrySet()) {
                filas.append("<row r=\"").append(fila).append("\">");
                celdaTexto(filas, "A" + fila, e.getKey() + ":", S_NORMAL);
                celdaTexto(filas, "B" + fila, e.getValue(), S_NEGRITA);
                filas.append("</row>");
                if (n > 2) {
                    merges.append("<mergeCell ref=\"B").append(fila).append(':').append(ultimaCol).append(fila).append("\"/>");
                }
                fila++;
            }
            fila++;
        }

        // ---- tabla
        int filaEncabezado = fila;
        filas.append("<row r=\"").append(fila).append("\" ht=\"30\" customHeight=\"1\">");
        for (int c = 0; c < cols.size(); c++) {
            celdaTexto(filas, letra(c) + fila, cols.get(c).getTitulo(), S_ENCABEZADO);
        }
        filas.append("</row>");
        fila++;
        if (r.getFilas().isEmpty()) {
            filas.append("<row r=\"").append(fila).append("\">");
            celdaTexto(filas, "A" + fila, "No hay datos para los filtros seleccionados.", S_META);
            filas.append("</row>");
            fila++;
        }
        for (Object[] valores : r.getFilas()) {
            filas.append("<row r=\"").append(fila).append("\">");
            for (int c = 0; c < cols.size(); c++) {
                celda(filas, letra(c) + fila, valores[c], cols.get(c).getTipo(), false);
            }
            filas.append("</row>");
            fila++;
        }
        int ultimaFilaDatos = fila - 1;
        if (r.getTotales() != null) {
            filas.append("<row r=\"").append(fila).append("\">");
            for (int c = 0; c < cols.size(); c++) {
                Object v = c < r.getTotales().length ? r.getTotales()[c] : null;
                celda(filas, letra(c) + fila, v, v instanceof String ? ReporteTabla.Tipo.TEXTO : cols.get(c).getTipo(), true);
            }
            filas.append("</row>");
            fila++;
        }

        // ---- resumen
        if (!r.getResumen().isEmpty()) {
            fila++;
            filas.append("<row r=\"").append(fila).append("\">");
            celdaTexto(filas, "A" + fila, "Resumen", S_NEGRITA);
            filas.append("</row>");
            fila++;
            for (String linea : r.getResumen()) {
                fila = celdaTitulo(filas, merges, fila, "• " + linea, S_NORMAL, ultimaCol, 0);
            }
        }

        // ---- ensamblado
        StringBuilder x = new StringBuilder(XML);
        x.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
         .append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">");
        x.append("<sheetPr><pageSetUpPr fitToPage=\"1\"/></sheetPr>");
        x.append("<dimension ref=\"A1:").append(ultimaCol).append(Math.max(fila - 1, 1)).append("\"/>");
        x.append("<sheetViews><sheetView workbookViewId=\"0\" showGridLines=\"0\">")
         .append("<pane ySplit=\"").append(filaEncabezado).append("\" topLeftCell=\"A").append(filaEncabezado + 1)
         .append("\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>");
        x.append("<sheetFormatPr defaultRowHeight=\"15\"/>");
        x.append("<cols>");
        for (int c = 0; c < cols.size(); c++) {
            int ancho = Math.max(cols.get(c).getAncho(), Math.min(cols.get(c).getTitulo().length() + 2, 40));
            if (c == 0) {
                ancho = Math.max(ancho, 18);   // la columna A también lleva los nombres de los filtros
            }
            x.append("<col min=\"").append(c + 1).append("\" max=\"").append(c + 1).append("\" width=\"").append(ancho + 2)
             .append("\" customWidth=\"1\"/>");
        }
        x.append("</cols>");
        x.append("<sheetData>").append(filas).append("</sheetData>");
        if (!r.getFilas().isEmpty()) {
            x.append("<autoFilter ref=\"A").append(filaEncabezado).append(':').append(ultimaCol).append(ultimaFilaDatos).append("\"/>");
        }
        if (merges.length() > 0) {
            x.append("<mergeCells>").append(merges).append("</mergeCells>");
        }
        x.append("<pageMargins left=\"0.4\" right=\"0.4\" top=\"0.6\" bottom=\"0.6\" header=\"0.3\" footer=\"0.3\"/>");
        x.append("<pageSetup paperSize=\"9\" orientation=\"landscape\" fitToWidth=\"1\" fitToHeight=\"0\"/>");
        x.append("<headerFooter><oddFooter>&amp;L").append(esc(ReporteTabla.SISTEMA.substring(0, 7)))
         .append(" · ").append(esc(r.getTitulo())).append("&amp;RPágina &amp;P de &amp;N</oddFooter></headerFooter>");
        x.append("</worksheet>");
        return x.toString();
    }

    private int celdaTitulo(StringBuilder filas, StringBuilder merges, int fila, String texto, int estilo, String ultimaCol, int alto) {
        filas.append("<row r=\"").append(fila).append('"');
        if (alto > 0) {
            filas.append(" ht=\"").append(alto).append("\" customHeight=\"1\"");
        }
        filas.append('>');
        celdaTexto(filas, "A" + fila, texto, estilo);
        filas.append("</row>");
        if (!"A".equals(ultimaCol)) {
            merges.append("<mergeCell ref=\"A").append(fila).append(':').append(ultimaCol).append(fila).append("\"/>");
        }
        return fila + 1;
    }

    private void celda(StringBuilder sb, String ref, Object v, ReporteTabla.Tipo tipo, boolean total) {
        if (v == null) {
            sb.append("<c r=\"").append(ref).append("\" s=\"").append(total ? S_TOT_TEXTO : S_TEXTO).append("\"/>");
            return;
        }
        switch (tipo) {
            case ENTERO:
            case DECIMAL:
            case MONEDA: {
                if (!(v instanceof Number)) {
                    celdaTexto(sb, ref, v.toString(), total ? S_TOT_TEXTO : S_TEXTO);
                    return;
                }
                int s = tipo == ReporteTabla.Tipo.ENTERO ? (total ? S_TOT_ENTERO : S_ENTERO)
                        : tipo == ReporteTabla.Tipo.DECIMAL ? (total ? S_TOT_DECIMAL : S_DECIMAL)
                        : (total ? S_TOT_MONEDA : S_MONEDA);
                sb.append("<c r=\"").append(ref).append("\" s=\"").append(s).append("\"><v>")
                  .append(numero(((Number) v).doubleValue())).append("</v></c>");
                return;
            }
            case FECHA:
                if (v instanceof LocalDate) {
                    sb.append("<c r=\"").append(ref).append("\" s=\"").append(S_FECHA).append("\"><v>")
                      .append(ChronoUnit.DAYS.between(EPOCA_EXCEL, (LocalDate) v)).append("</v></c>");
                    return;
                }
                break;
            case FECHA_HORA:
                if (v instanceof LocalDateTime) {
                    LocalDateTime t = (LocalDateTime) v;
                    double serial = ChronoUnit.DAYS.between(EPOCA_EXCEL, t.toLocalDate()) + t.toLocalTime().toSecondOfDay() / 86400.0;
                    sb.append("<c r=\"").append(ref).append("\" s=\"").append(S_FECHA_HORA).append("\"><v>")
                      .append(numero(serial)).append("</v></c>");
                    return;
                }
                break;
            default:
                break;
        }
        celdaTexto(sb, ref, v.toString(), total ? S_TOT_TEXTO : S_TEXTO);
    }

    private void celdaTexto(StringBuilder sb, String ref, String texto, int estilo) {
        sb.append("<c r=\"").append(ref).append("\" s=\"").append(estilo).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
          .append(esc(texto)).append("</t></is></c>");
    }

    private static String numero(double d) {
        if (d == Math.rint(d) && Math.abs(d) < 1e15) {
            return Long.toString((long) d);
        }
        return Double.toString(d);
    }

    /** 0 → A, 25 → Z, 26 → AA. */
    static String letra(int indice) {
        StringBuilder s = new StringBuilder();
        int i = indice + 1;
        while (i > 0) {
            int m = (i - 1) % 26;
            s.insert(0, (char) ('A' + m));
            i = (i - 1) / 26;
        }
        return s.toString();
    }

    static String esc(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '&': b.append("&amp;"); break;
                case '<': b.append("&lt;"); break;
                case '>': b.append("&gt;"); break;
                case '"': b.append("&quot;"); break;
                default:
                    if (ch >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') {   // XML no admite otros caracteres de control
                        b.append(ch);
                    }
            }
        }
        return b.toString();
    }

    // ================================================================ partes fijas del paquete
    private static final String XML = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n";

    private static final String CONTENT_TYPES = XML
            + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
            + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
            + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
            + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
            + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
            + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
            + "<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>"
            + "</Types>";

    private static final String RELS = XML
            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
            + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
            + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/>"
            + "</Relationships>";

    private static final String WORKBOOK_RELS = XML
            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
            + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
            + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
            + "</Relationships>";

    private String workbook(ReporteTabla r) {
        // el nombre de hoja admite máx. 31 caracteres y no puede tener : \ / ? * [ ]
        String hoja = r.getTitulo().replaceAll("[:\\\\/?*\\[\\]]", " ");
        if (hoja.length() > 31) {
            hoja = hoja.substring(0, 31);
        }
        return XML + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                + "<sheets><sheet name=\"" + esc(hoja.trim()) + "\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
                + "</workbook>";
    }

    private String core(ReporteTabla r) {
        String ahora = java.time.Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
        return XML + "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\" "
                + "xmlns:dc=\"http://purl.org/dc/elements/1.1/\" xmlns:dcterms=\"http://purl.org/dc/terms/\" "
                + "xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">"
                + "<dc:title>" + esc(r.getTitulo()) + "</dc:title>"
                + "<dc:creator>" + esc(r.getGeneradoPor()) + "</dc:creator>"
                + "<dc:description>" + esc(ReporteTabla.SISTEMA) + "</dc:description>"
                + "<dcterms:created xsi:type=\"dcterms:W3CDTF\">" + ahora + "</dcterms:created>"
                + "</cp:coreProperties>";
    }

    private String styles() {
        String borde = "<border><left style=\"thin\"><color rgb=\"FFE6DCD3\"/></left><right style=\"thin\"><color rgb=\"FFE6DCD3\"/></right>"
                + "<top style=\"thin\"><color rgb=\"FFE6DCD3\"/></top><bottom style=\"thin\"><color rgb=\"FFE6DCD3\"/></bottom><diagonal/></border>";
        return XML + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<numFmts count=\"4\">"
                + "<numFmt numFmtId=\"164\" formatCode=\"#,##0.000\"/>"
                + "<numFmt numFmtId=\"165\" formatCode=\"&quot;S/ &quot;#,##0.00\"/>"
                + "<numFmt numFmtId=\"166\" formatCode=\"dd/mm/yyyy\"/>"
                + "<numFmt numFmtId=\"167\" formatCode=\"dd/mm/yyyy hh:mm\"/>"
                + "</numFmts>"
                + "<fonts count=\"6\">"
                + "<font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                + "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                + "<font><b/><sz val=\"16\"/><color rgb=\"FF4A2A19\"/><name val=\"Calibri\"/></font>"
                + "<font><b/><sz val=\"11\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font>"
                + "<font><i/><sz val=\"10\"/><color rgb=\"FF6F645C\"/><name val=\"Calibri\"/></font>"
                + "<font><b/><sz val=\"12\"/><color rgb=\"FF6B3E26\"/><name val=\"Calibri\"/></font>"
                + "</fonts>"
                + "<fills count=\"4\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>"
                + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF6B3E26\"/><bgColor indexed=\"64\"/></patternFill></fill>"
                + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFF3EBE4\"/><bgColor indexed=\"64\"/></patternFill></fill></fills>"
                + "<borders count=\"2\"><border><left/><right/><top/><bottom/><diagonal/></border>" + borde + "</borders>"
                + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                + "<cellXfs count=\"17\">"
                + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"                                         // 0
                + "<xf numFmtId=\"0\" fontId=\"5\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"                          // 1 empresa
                + "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"                          // 2 título
                + "<xf numFmtId=\"0\" fontId=\"4\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"                          // 3 meta
                + "<xf numFmtId=\"0\" fontId=\"3\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\">"
                +   "<alignment horizontal=\"center\" vertical=\"center\" wrapText=\"1\"/></xf>"                                       // 4 encabezado
                + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\"/>"                        // 5 texto
                + "<xf numFmtId=\"3\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\"/>"  // 6 entero
                + "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\"/>"// 7 decimal
                + "<xf numFmtId=\"165\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\"/>"// 8 moneda
                + "<xf numFmtId=\"166\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\"/></xf>" // 9 fecha
                + "<xf numFmtId=\"167\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\"/></xf>" // 10 fecha-hora
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\"/>"   // 11 total texto
                + "<xf numFmtId=\"3\" fontId=\"1\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\"/>"   // 12
                + "<xf numFmtId=\"164\" fontId=\"1\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\"/>" // 13
                + "<xf numFmtId=\"165\" fontId=\"1\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\"/>" // 14
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"                          // 15 negrita
                + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"                                          // 16 normal
                + "</cellXfs>"
                + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
                + "</styleSheet>";
    }

    private void entrada(ZipOutputStream zip, String nombre, String contenido) throws IOException {
        zip.putNextEntry(new ZipEntry(nombre));
        zip.write(contenido.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
