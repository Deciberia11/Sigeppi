package pe.deliciasdelvalle.sigeppi.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Patrón Singleton: una sola instancia administra el pool de conexiones (HikariCP)
 * para soportar 50 a 100 usuarios concurrentes (RNF-05).
 * Los datos de conexión se leen del archivo db.properties (src/main/resources) y,
 * si existen, las variables de entorno SIGEPPI_DB_* tienen prioridad (RNF-18).
 */
public final class ConexionBDSingleton {

    private static ConexionBDSingleton instancia;
    private static final Properties CONFIG = cargarConfig();
    private final HikariDataSource dataSource;

    private ConexionBDSingleton() {
        HikariConfig config = new HikariConfig();
        config.setDriverClassName("org.postgresql.Driver");
        config.setJdbcUrl(env("SIGEPPI_DB_URL", "jdbc:postgresql://localhost:5432/sigeppi_db"));
        config.setUsername(env("SIGEPPI_DB_USER", "sigeppi_app"));
        config.setPassword(env("SIGEPPI_DB_PASS", ""));
        config.setPoolName("SIGEPPI");
        config.setMaximumPoolSize(20);
        // Ajustes para PostgreSQL en la nube (Neon / Azure): el servidor cierra las conexiones
        // inactivas y "duerme" la BD tras unos minutos. Si el pool guarda conexiones muertas,
        // la siguiente petición se queda esperando ("Connection is not available, request timed out").
        config.setMinimumIdle(0);              // no retener conexiones ociosas: la BD puede suspenderse
        config.setIdleTimeout(60_000);         // una conexión ociosa se cierra al minuto
        config.setMaxLifetime(240_000);        // se renueva antes de los 5 min en que Neon la cortaría
        config.setKeepaliveTime(30_000);       // comprueba cada 30 s las conexiones que siguen en el pool
        config.setValidationTimeout(3_000);    // una conexión que no responde en 3 s se descarta
        config.setConnectionTimeout(20_000);   // tiempo para "despertar" la BD (arranque en frío)
        config.setLeakDetectionThreshold(30_000); // avisa en el log si un método no cierra su conexión
        config.addDataSourceProperty("tcpKeepAlive", "true");
        config.addDataSourceProperty("connectTimeout", "15");
        dataSource = new HikariDataSource(config);
    }

    public static synchronized ConexionBDSingleton getInstancia() {
        if (instancia == null) {
            instancia = new ConexionBDSingleton();
        }
        return instancia;
    }

    /** Cierra el pool. Lo llama {@code AppContextListener} al detener o redesplegar la aplicación. */
    public static synchronized void cerrar() {
        if (instancia != null) {
            instancia.dataSource.close();
            instancia = null;
        }
    }

    public Connection getConexion() throws SQLException {
        return dataSource.getConnection();
    }

    private static String env(String clave, String porDefecto) {
        String valor = System.getenv(clave);
        if (valor == null || valor.isBlank()) {
            valor = CONFIG.getProperty(clave);
        }
        return (valor == null || valor.isBlank()) ? porDefecto : valor.trim();
    }

    private static Properties cargarConfig() {
        Properties p = new Properties();
        try (InputStream in = ConexionBDSingleton.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                p.load(in);
            }
        } catch (Exception e) {
            // si no hay archivo se usan los valores por defecto
        }
        return p;
    }
}
