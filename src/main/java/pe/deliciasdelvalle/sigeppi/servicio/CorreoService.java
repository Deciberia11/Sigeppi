package pe.deliciasdelvalle.sigeppi.servicio;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import pe.deliciasdelvalle.sigeppi.modelo.SolicitudCompra;
import pe.deliciasdelvalle.sigeppi.util.ConexionBDSingleton;

/**
 * Correo a proveedores (Ciclo 2, Tablas 25 y 26): al crear una solicitud de compra se avisa al proveedor
 * por SMTP (puerto 587 con STARTTLS). El envío corre en un hilo aparte para no hacer esperar al usuario y,
 * si falla o no hay SMTP configurado, la solicitud igual queda registrada (solo se escribe en el log).
 * Sin librerías externas, como la exportación a Excel y PDF.
 * <p>
 * Configuración (RNF-18), en db.properties o en variables de entorno (estas tienen prioridad):
 * SIGEPPI_SMTP_HOST, SIGEPPI_SMTP_PORT (587), SIGEPPI_SMTP_USER, SIGEPPI_SMTP_PASS,
 * SIGEPPI_SMTP_FROM (por defecto el usuario) y SIGEPPI_SMTP_STARTTLS (true).
 */
public class CorreoService {

    private static final Logger LOG = Logger.getLogger(CorreoService.class.getName());
    private static final int TIEMPO_MAX_MS = 15_000;
    private static final Pattern CORREO = Pattern.compile("[^\\s<>@,;]+@[^\\s<>@,;]+\\.[^\\s<>@,;]+");

    private static ExecutorService hilo;

    private final String host;
    private final int puerto;
    private final String usuario;
    private final String clave;
    private final String remitente;
    private final boolean starttls;

    CorreoService(String host, int puerto, String usuario, String clave, String remitente, boolean starttls) {
        this.host = host;
        this.puerto = puerto;
        this.usuario = usuario;
        this.clave = clave;
        this.remitente = remitente;
        this.starttls = starttls;
    }

    // ------------------------------------------------------------------ envío en segundo plano
    /** Pone el correo de la solicitud en la cola del hilo de correo y vuelve de inmediato. */
    public static synchronized void enviarSolicitudCompra(SolicitudCompra s, String solicitante) {
        if (hilo == null) {
            hilo = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "sigeppi-correo");
                t.setDaemon(true);
                return t;
            });
        }
        hilo.execute(() -> {
            try {
                CorreoService smtp = desdeConfiguracion();
                if (smtp == null) {
                    LOG.info("SMTP no configurado: no se envía el correo de la solicitud N.° " + s.getIdSolicitud());
                    return;
                }
                smtp.enviar(s.getCorreoProveedor(), "Solicitud de compra N.° " + s.getIdSolicitud() + " - Delicias del Valle",
                        redactar(s, solicitante));
            } catch (Exception e) {
                LOG.log(Level.WARNING, "No se pudo enviar el correo de la solicitud N.° " + s.getIdSolicitud(), e);
            }
        });
    }

    /** Lo llama {@code AppContextListener} al detener o redesplegar la aplicación. */
    public static synchronized void cerrar() {
        if (hilo != null) {
            hilo.shutdown();
            hilo = null;
        }
    }

    /** Devuelve null si no hay servidor SMTP (o remitente) configurado. */
    private static CorreoService desdeConfiguracion() {
        String host = ConexionBDSingleton.env("SIGEPPI_SMTP_HOST", null);
        String usuario = ConexionBDSingleton.env("SIGEPPI_SMTP_USER", null);
        String remitente = ConexionBDSingleton.env("SIGEPPI_SMTP_FROM", usuario);
        if (host == null || remitente == null) {
            return null;
        }
        return new CorreoService(host, Integer.parseInt(ConexionBDSingleton.env("SIGEPPI_SMTP_PORT", "587")), usuario,
                ConexionBDSingleton.env("SIGEPPI_SMTP_PASS", null), remitente,
                !"false".equalsIgnoreCase(ConexionBDSingleton.env("SIGEPPI_SMTP_STARTTLS", "true")));
    }

    static String redactar(SolicitudCompra s, String solicitante) {
        return "Estimado proveedor " + s.getNombreProveedor() + ":\r\n\r\n"
                + "Delicias del Valle solicita la compra del siguiente insumo.\r\n\r\n"
                + "Solicitud N.° " + s.getIdSolicitud() + "\r\n"
                + "Insumo: " + s.getNombreInsumo() + "\r\n"
                + "Cantidad: " + BigDecimal.valueOf(s.getCantidad()).stripTrailingZeros().toPlainString() + " " + s.getUnidad() + "\r\n"
                + "Motivo: " + s.getMotivo() + "\r\n"
                + "Solicitado por: " + solicitante + "\r\n\r\n"
                + "Agradeceremos confirmar la disponibilidad y el plazo de entrega.\r\n\r\n"
                + "Atentamente,\r\nPanadería y Pastelería Delicias del Valle S.A.C.";
    }

    // ------------------------------------------------------------------ protocolo SMTP
    void enviar(String para, String asunto, String texto) throws IOException {
        String a = direccion(para);            // se valida antes de conectar: evita inyectar cabeceras o comandos
        String de = direccion(remitente);
        try (Socket plano = new Socket()) {
            plano.connect(new InetSocketAddress(host, puerto), TIEMPO_MAX_MS);
            plano.setSoTimeout(TIEMPO_MAX_MS);
            Conexion c = new Conexion(plano);
            c.comando(null, 220);
            c.comando("EHLO sigeppi", 250);
            if (starttls) {
                c.comando("STARTTLS", 220);
                SSLSocket tls = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault()).createSocket(plano, host, puerto, true);
                SSLParameters p = tls.getSSLParameters();
                p.setEndpointIdentificationAlgorithm("HTTPS");      // el certificado debe corresponder al servidor
                tls.setSSLParameters(p);
                tls.startHandshake();
                c = new Conexion(tls);
                c.comando("EHLO sigeppi", 250);
            }
            if (usuario != null) {
                c.comando("AUTH LOGIN", 334);
                c.comando(base64(usuario), 334);
                c.comando(base64(clave == null ? "" : clave), 235);
            }
            c.comando("MAIL FROM:<" + de + ">", 250);
            c.comando("RCPT TO:<" + a + ">", 250);
            c.comando("DATA", 354);
            // el cuerpo va en base64, así las tildes llegan bien y no hace falta escapar los puntos
            c.out.write(("From: " + de + "\r\n"
                    + "To: " + a + "\r\n"
                    + "Subject: =?UTF-8?B?" + base64(asunto) + "?=\r\n"
                    + "Date: " + DateTimeFormatter.RFC_1123_DATE_TIME.format(ZonedDateTime.now()) + "\r\n"
                    + "MIME-Version: 1.0\r\n"
                    + "Content-Type: text/plain; charset=UTF-8\r\n"
                    + "Content-Transfer-Encoding: base64\r\n\r\n"
                    + Base64.getMimeEncoder(76, new byte[]{'\r', '\n'}).encodeToString(texto.getBytes(StandardCharsets.UTF_8))
                    + "\r\n.\r\n").getBytes(StandardCharsets.US_ASCII));
            c.comando(null, 250);
            c.out.write("QUIT\r\n".getBytes(StandardCharsets.US_ASCII));   // el correo ya salió: no se espera la despedida
            c.out.flush();
        }
    }

    private static String direccion(String correo) throws IOException {
        if (correo == null || !CORREO.matcher(correo.trim()).matches()) {
            throw new IOException("Correo no válido: " + correo);
        }
        return correo.trim();
    }

    private static String base64(String texto) {
        return Base64.getEncoder().encodeToString(texto.getBytes(StandardCharsets.UTF_8));
    }

    /** Un lado de la conversación con el servidor (se vuelve a crear al pasar a TLS). */
    private static final class Conexion {
        private final BufferedReader in;
        private final OutputStream out;

        Conexion(Socket socket) throws IOException {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
            out = socket.getOutputStream();
        }

        /** Envía la línea (si no es null) y lee la respuesta completa; falla si el código no es el esperado. */
        void comando(String linea, int esperado) throws IOException {
            if (linea != null) {
                out.write((linea + "\r\n").getBytes(StandardCharsets.UTF_8));
                out.flush();
            }
            String respuesta;
            do {
                respuesta = in.readLine();
                if (respuesta == null) {
                    throw new IOException("El servidor SMTP cerró la conexión.");
                }
            } while (respuesta.length() > 3 && respuesta.charAt(3) == '-');   // "250-..." continúa, "250 ..." es la última
            if (!respuesta.startsWith(String.valueOf(esperado))) {
                throw new IOException("El servidor SMTP respondió \"" + respuesta + "\" (se esperaba " + esperado + ").");
            }
        }
    }
}
