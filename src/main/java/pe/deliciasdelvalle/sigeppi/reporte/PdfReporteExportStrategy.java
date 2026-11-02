package pe.deliciasdelvalle.sigeppi.reporte;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Patrón Strategy: exporta el reporte a PDF.
 * <p>
 * El PDF se escribe directamente (fuentes estándar Helvetica, sin librerías externas) con:
 * encabezado de empresa, título, periodo, usuario y fecha de generación, filtros aplicados,
 * tabla con encabezado repetido en cada página, filas alternadas, fila de totales, resumen y
 * pie con "Página X de Y". Si la tabla es ancha la hoja sale en horizontal.
 */
public class PdfReporteExportStrategy implements ReporteExportStrategy {

    private static final Charset WIN1252 = Charset.forName("windows-1252");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // colores (RGB 0-1) de la paleta de SIGEPPI
    private static final String CAFE = "0.42 0.243 0.149";
    private static final String CAFE_OSC = "0.29 0.165 0.098";
    private static final String GRIS = "0.435 0.392 0.361";
    private static final String TEXTO = "0.165 0.141 0.125";
    private static final String CREMA = "0.953 0.922 0.894";
    private static final String CEBRA = "0.98 0.965 0.95";
    private static final String BORDE = "0.902 0.863 0.827";

    private static final float MARGEN = 36f;
    private static final float ALTO_FILA = 16f;
    private static final float TAM_TABLA = 8.5f;
    private static final float PIE = 34f;   // espacio reservado para el pie de página

    @Override
    public String getContentType() {
        return "application/pdf";
    }

    @Override
    public String getExtension() {
        return "pdf";
    }

    // ================================================================ armado de páginas
    @Override
    public void exportar(ReporteTabla r, OutputStream salida) throws IOException {
        List<ReporteTabla.Columna> cols = r.getColumnas();
        int sumaAnchos = cols.stream().mapToInt(ReporteTabla.Columna::getAncho).sum();
        boolean horizontal = sumaAnchos > 95 || cols.size() > 6;
        float anchoPag = horizontal ? 842f : 595f;
        float altoPag = horizontal ? 595f : 842f;
        float util = anchoPag - 2 * MARGEN;

        float[] anchos = new float[cols.size()];
        for (int i = 0; i < cols.size(); i++) {
            anchos[i] = util * cols.get(i).getAncho() / Math.max(sumaAnchos, 1);
        }

        List<StringBuilder> paginas = new ArrayList<>();
        StringBuilder pag = new StringBuilder();
        paginas.add(pag);
        float y = altoPag - MARGEN;

        // ---- encabezado del reporte (solo primera página)
        texto(pag, "F2", 9, CAFE, MARGEN, y - 9, ReporteTabla.EMPRESA.toUpperCase(Locale.ROOT));
        texto(pag, "F1", 8, GRIS, anchoPag - MARGEN - ancho(ReporteTabla.SISTEMA, 8, false), y - 9, ReporteTabla.SISTEMA);
        y -= 16;
        linea(pag, CAFE, 1.2f, MARGEN, y, anchoPag - MARGEN, y);
        y -= 24;
        texto(pag, "F2", 17, CAFE_OSC, MARGEN, y, r.getTitulo());
        y -= 16;
        if (!r.getSubtitulo().isEmpty()) {
            texto(pag, "F1", 10, TEXTO, MARGEN, y, r.getSubtitulo());
            y -= 14;
        }
        texto(pag, "F3", 8, GRIS, MARGEN, y, "Generado por " + r.getGeneradoPor() + " el " + r.getGeneradoEn().format(FECHA_HORA));
        y -= 14;

        if (!r.getFiltros().isEmpty()) {
            List<String> lineas = new ArrayList<>();
            StringBuilder actual = new StringBuilder();
            for (Map.Entry<String, String> e : r.getFiltros().entrySet()) {
                String parte = e.getKey() + ": " + e.getValue();
                String prueba = actual.length() == 0 ? parte : actual + "   |   " + parte;
                if (ancho(prueba, 8.5f, false) > util - 20 && actual.length() > 0) {
                    lineas.add(actual.toString());
                    actual = new StringBuilder(parte);
                } else {
                    actual = new StringBuilder(prueba);
                }
            }
            lineas.add(actual.toString());
            float altoCaja = 18 + lineas.size() * 12;
            rect(pag, CREMA, MARGEN, y - altoCaja, util, altoCaja);
            texto(pag, "F2", 8.5f, CAFE_OSC, MARGEN + 8, y - 13, "Filtros aplicados");
            float yl = y - 25;
            for (String l : lineas) {
                texto(pag, "F1", 8.5f, TEXTO, MARGEN + 8, yl, l);
                yl -= 12;
            }
            y -= altoCaja + 14;
        }

        // ---- tabla
        y = encabezadoTabla(pag, cols, anchos, y);
        float limite = MARGEN + PIE;
        if (r.getFilas().isEmpty()) {
            texto(pag, "F3", 9, GRIS, MARGEN + 6, y - 11, "No hay datos para los filtros seleccionados.");
            y -= ALTO_FILA;
        }
        int n = 0;
        for (Object[] fila : r.getFilas()) {
            if (y - ALTO_FILA < limite) {   // salto de página: se repite el encabezado de la tabla
                pag = new StringBuilder();
                paginas.add(pag);
                y = altoPag - MARGEN;
                texto(pag, "F2", 10, CAFE_OSC, MARGEN, y - 10, r.getTitulo() + " (continuación)");
                y -= 22;
                y = encabezadoTabla(pag, cols, anchos, y);
            }
            if (n++ % 2 == 1) {
                rect(pag, CEBRA, MARGEN, y - ALTO_FILA, util, ALTO_FILA);
            }
            filaTabla(pag, cols, anchos, fila, y, false);
            linea(pag, BORDE, 0.5f, MARGEN, y - ALTO_FILA, MARGEN + util, y - ALTO_FILA);
            y -= ALTO_FILA;
        }
        if (r.getTotales() != null) {
            if (y - ALTO_FILA < limite) {
                pag = new StringBuilder();
                paginas.add(pag);
                y = altoPag - MARGEN;
                y = encabezadoTabla(pag, cols, anchos, y);
            }
            rect(pag, CREMA, MARGEN, y - ALTO_FILA - 2, util, ALTO_FILA + 2);
            filaTabla(pag, cols, anchos, r.getTotales(), y - 1, true);
            linea(pag, CAFE, 1f, MARGEN, y, MARGEN + util, y);
            y -= ALTO_FILA + 2;
        }

        // ---- resumen
        if (!r.getResumen().isEmpty()) {
            float alto = 26 + r.getResumen().size() * 13;
            if (y - alto < limite) {
                pag = new StringBuilder();
                paginas.add(pag);
                y = altoPag - MARGEN;
            }
            y -= 22;
            texto(pag, "F2", 10, CAFE_OSC, MARGEN, y, "Resumen");
            y -= 14;
            for (String l : r.getResumen()) {
                texto(pag, "F1", 9, TEXTO, MARGEN + 6, y, "•  " + recortar(l, util - 10, 9, false));
                y -= 13;
            }
        }

        // ---- pie de página con "Página X de Y"
        int total = paginas.size();
        for (int i = 0; i < total; i++) {
            StringBuilder p = paginas.get(i);
            float yp = MARGEN - 4;
            linea(p, BORDE, 0.6f, MARGEN, yp + 12, anchoPag - MARGEN, yp + 12);
            texto(p, "F1", 7.5f, GRIS, MARGEN, yp, "SIGEPPI · Delicias del Valle · Documento de uso interno");
            String centro = r.getTitulo() + " · " + r.getGeneradoEn().format(FECHA_HORA);
            texto(p, "F1", 7.5f, GRIS, (anchoPag - ancho(centro, 7.5f, false)) / 2, yp, centro);
            String num = "Página " + (i + 1) + " de " + total;
            texto(p, "F2", 7.5f, GRIS, anchoPag - MARGEN - ancho(num, 7.5f, true), yp, num);
        }

        escribirPdf(r, paginas, anchoPag, altoPag, salida);
    }

    private float encabezadoTabla(StringBuilder pag, List<ReporteTabla.Columna> cols, float[] anchos, float y) {
        float util = 0;
        for (float a : anchos) {
            util += a;
        }
        float alto = ALTO_FILA + 4;
        rect(pag, CAFE, MARGEN, y - alto, util, alto);
        float x = MARGEN;
        for (int i = 0; i < cols.size(); i++) {
            String t = recortar(cols.get(i).getTitulo(), anchos[i] - 8, TAM_TABLA, true);
            float tx = cols.get(i).isNumerica() ? x + anchos[i] - 4 - ancho(t, TAM_TABLA, true) : x + 4;
            texto(pag, "F2", TAM_TABLA, "1 1 1", tx, y - alto + 7, t);
            x += anchos[i];
        }
        return y - alto;
    }

    private void filaTabla(StringBuilder pag, List<ReporteTabla.Columna> cols, float[] anchos, Object[] fila, float y, boolean negrita) {
        float x = MARGEN;
        for (int i = 0; i < cols.size(); i++) {
            Object v = i < fila.length ? fila[i] : null;
            String t = recortar(formatear(v, cols.get(i).getTipo()), anchos[i] - 8, TAM_TABLA, negrita);
            boolean derecha = cols.get(i).isNumerica() && v instanceof Number;
            float tx = derecha ? x + anchos[i] - 4 - ancho(t, TAM_TABLA, negrita) : x + 4;
            texto(pag, negrita ? "F2" : "F1", TAM_TABLA, TEXTO, tx, y - ALTO_FILA + 5, t);
            x += anchos[i];
        }
    }

    static String formatear(Object v, ReporteTabla.Tipo tipo) {
        if (v == null) {
            return "";
        }
        DecimalFormatSymbols s = DecimalFormatSymbols.getInstance(Locale.US);
        if (v instanceof Number) {
            double d = ((Number) v).doubleValue();
            switch (tipo) {
                case ENTERO: return new DecimalFormat("#,##0", s).format(d);
                case MONEDA: return "S/ " + new DecimalFormat("#,##0.00", s).format(d);
                default: return new DecimalFormat("#,##0.###", s).format(d);
            }
        }
        if (v instanceof LocalDateTime) {
            return ((LocalDateTime) v).format(FECHA_HORA);
        }
        if (v instanceof LocalDate) {
            return ((LocalDate) v).format(FECHA);
        }
        return v.toString();
    }

    // ================================================================ primitivas de dibujo
    private void texto(StringBuilder sb, String fuente, float tam, String color, float x, float y, String s) {
        sb.append("BT /").append(fuente).append(' ').append(f(tam)).append(" Tf ").append(color).append(" rg ")
          .append(f(x)).append(' ').append(f(y)).append(" Td (").append(literal(s)).append(") Tj ET\n");
    }

    private void rect(StringBuilder sb, String color, float x, float y, float w, float h) {
        sb.append(color).append(" rg ").append(f(x)).append(' ').append(f(y)).append(' ').append(f(w)).append(' ')
          .append(f(h)).append(" re f\n");
    }

    private void linea(StringBuilder sb, String color, float grosor, float x1, float y1, float x2, float y2) {
        sb.append(color).append(" RG ").append(f(grosor)).append(" w ").append(f(x1)).append(' ').append(f(y1))
          .append(" m ").append(f(x2)).append(' ').append(f(y2)).append(" l S\n");
    }

    private static String f(float v) {
        return String.format(Locale.US, "%.2f", v);
    }

    /** Recorta el texto con "…" para que quepa en el ancho dado. */
    static String recortar(String s, float max, float tam, boolean negrita) {
        if (s == null) {
            return "";
        }
        if (ancho(s, tam, negrita) <= max) {
            return s;
        }
        String r = s;
        while (r.length() > 1 && ancho(r + "…", tam, negrita) > max) {
            r = r.substring(0, r.length() - 1);
        }
        return r.trim() + "…";
    }

    /** Ancho del texto en puntos usando las métricas estándar de Helvetica. */
    static float ancho(String s, float tam, boolean negrita) {
        int[] w = negrita ? ANCHO_NEGRITA : ANCHO_NORMAL;
        int total = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 32 && c < 127) {
                total += w[c - 32];
            } else if (c == '…' || c == '—') {
                total += 1000;
            } else if (c == '·' || c == '•') {
                total += c == '•' ? 350 : 278;
            } else {
                String base = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD);
                char b = base.charAt(0);
                total += b >= 32 && b < 127 ? w[b - 32] : 556;
            }
        }
        return total * tam / 1000f;
    }

    /** Cadena literal de PDF en WinAnsiEncoding; los caracteres que no existen se cambian por "?". */
    private static String literal(String s) {
        CharsetEncoder enc = WIN1252.newEncoder().onUnmappableCharacter(CodingErrorAction.REPLACE)
                .onMalformedInput(CodingErrorAction.REPLACE).replaceWith(new byte[]{'?'});
        ByteBuffer bb;
        try {
            bb = enc.encode(CharBuffer.wrap(s));
        } catch (java.nio.charset.CharacterCodingException e) {
            bb = ByteBuffer.wrap(s.getBytes(StandardCharsets.US_ASCII));
        }
        StringBuilder out = new StringBuilder();
        while (bb.hasRemaining()) {
            int b = bb.get() & 0xFF;
            if (b == '(' || b == ')' || b == '\\') {
                out.append('\\').append((char) b);
            } else if (b < 32 || b > 126) {
                out.append('\\').append(String.format("%03o", b));
            } else {
                out.append((char) b);
            }
        }
        return out.toString();
    }

    // ================================================================ estructura del archivo PDF
    private void escribirPdf(ReporteTabla r, List<StringBuilder> paginas, float anchoPag, float altoPag, OutputStream salida)
            throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        int nPag = paginas.size();
        int primerPag = 7;   // objetos 1-6 fijos; luego por página: objeto página + objeto contenido
        out.write("%PDF-1.4\n%âãÏÓ\n".getBytes(StandardCharsets.ISO_8859_1));

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < nPag; i++) {
            kids.append(primerPag + i * 2).append(" 0 R ");
        }
        obj(out, offsets, 1, "<< /Type /Catalog /Pages 2 0 R >>");
        obj(out, offsets, 2, "<< /Type /Pages /Kids [" + kids + "] /Count " + nPag + " >>");
        obj(out, offsets, 3, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>");
        obj(out, offsets, 4, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>");
        obj(out, offsets, 5, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Oblique /Encoding /WinAnsiEncoding >>");
        String fecha = r.getGeneradoEn().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        obj(out, offsets, 6, "<< /Title (" + literal(r.getTitulo()) + ") /Author (" + literal(r.getGeneradoPor())
                + ") /Subject (" + literal(ReporteTabla.EMPRESA) + ") /Creator (SIGEPPI) /Producer (SIGEPPI)"
                + " /CreationDate (D:" + fecha + ") >>");
        for (int i = 0; i < nPag; i++) {
            int idPag = primerPag + i * 2;
            obj(out, offsets, idPag, "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + f(anchoPag) + " " + f(altoPag) + "]"
                    + " /Resources << /Font << /F1 3 0 R /F2 4 0 R /F3 5 0 R >> >> /Contents " + (idPag + 1) + " 0 R >>");
            byte[] contenido = paginas.get(i).toString().getBytes(StandardCharsets.ISO_8859_1);
            offsets.add(out.size());
            out.write(((idPag + 1) + " 0 obj\n<< /Length " + contenido.length + " >>\nstream\n").getBytes(StandardCharsets.ISO_8859_1));
            out.write(contenido);
            out.write("\nendstream\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
        }
        int inicioXref = out.size();
        int totalObjs = primerPag + nPag * 2;
        StringBuilder xref = new StringBuilder("xref\n0 " + totalObjs + "\n0000000000 65535 f \n");
        for (Integer off : offsets) {
            xref.append(String.format("%010d 00000 n \n", off));
        }
        xref.append("trailer\n<< /Size ").append(totalObjs).append(" /Root 1 0 R /Info 6 0 R >>\nstartxref\n")
            .append(inicioXref).append("\n%%EOF\n");
        out.write(xref.toString().getBytes(StandardCharsets.ISO_8859_1));
        out.writeTo(salida);
    }

    private void obj(ByteArrayOutputStream out, List<Integer> offsets, int id, String cuerpo) throws IOException {
        offsets.add(out.size());
        out.write((id + " 0 obj\n" + cuerpo + "\nendobj\n").getBytes(StandardCharsets.ISO_8859_1));
    }

    // métricas AFM de Helvetica y Helvetica-Bold para los caracteres 32..126
    private static final int[] ANCHO_NORMAL = {
        278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556,
        1015, 667, 667, 722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778,
        667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278, 278, 278, 469, 556,
        333, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556,
        556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584};
    private static final int[] ANCHO_NEGRITA = {
        278, 333, 474, 556, 556, 889, 722, 238, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 333, 333, 584, 584, 584, 611,
        975, 722, 722, 722, 722, 667, 611, 778, 722, 278, 556, 722, 611, 833, 722, 778,
        667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 333, 278, 333, 584, 556,
        333, 556, 611, 556, 611, 556, 333, 611, 611, 278, 278, 556, 278, 889, 611, 611,
        611, 611, 389, 556, 333, 611, 556, 778, 556, 556, 500, 389, 280, 389, 584};
}
