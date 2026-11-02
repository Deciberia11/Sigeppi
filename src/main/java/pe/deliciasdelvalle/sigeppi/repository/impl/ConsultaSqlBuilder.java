package pe.deliciasdelvalle.sigeppi.repository.impl;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Patrón <b>Builder</b> para armar el WHERE de las búsquedas con filtros opcionales.
 * Cada condición se agrega solo si el filtro viene lleno, y los valores siempre van como
 * parámetros (?) para evitar inyección SQL.
 * <pre>
 * ConsultaSqlBuilder q = new ConsultaSqlBuilder()
 *         .y(f.getIdInsumo() != null, "i.ins_id = ?", f.getIdInsumo())
 *         .like(f.getTexto(), "i.ins_nombre", "l.lot_codigo");
 * </pre>
 */
final class ConsultaSqlBuilder {

    private final StringBuilder where = new StringBuilder(" WHERE 1 = 1");
    private final List<Object> params = new ArrayList<>();

    /** Agrega "AND condicion" si {@code aplicar} es verdadero. */
    ConsultaSqlBuilder y(boolean aplicar, String condicion, Object... valores) {
        if (aplicar) {
            where.append(" AND ").append(condicion);
            for (Object v : valores) {
                params.add(v);
            }
        }
        return this;
    }

    /** Búsqueda de texto (sin distinguir mayúsculas) en varias columnas. */
    ConsultaSqlBuilder like(String texto, String... columnas) {
        if (texto == null || texto.isBlank()) {
            return this;
        }
        String patron = "%" + texto.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        where.append(" AND (");
        for (int i = 0; i < columnas.length; i++) {
            where.append(i == 0 ? "" : " OR ").append("CAST(").append(columnas[i]).append(" AS TEXT) ILIKE ?");
            params.add(patron);
        }
        where.append(')');
        return this;
    }

    String where() {
        return where.toString() + " ";
    }

    /** Asigna los parámetros acumulados empezando en la posición 1; devuelve la siguiente posición libre. */
    int asignar(PreparedStatement ps) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
        return params.size() + 1;
    }
}
