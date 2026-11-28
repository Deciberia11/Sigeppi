package pe.deliciasdelvalle.sigeppi.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import pe.deliciasdelvalle.sigeppi.modelo.SolicitudCompra;

/** Pruebas del correo a proveedores (Tabla 25) contra un servidor SMTP falso, sin red ni base de datos. */
class CorreoServiceTest {

    /** Servidor SMTP mínimo que acepta una conversación y guarda todo lo que recibe. */
    private static final class ServidorFalso implements AutoCloseable {
        private final ServerSocket servidor;
        private final Thread hilo;
        private final boolean rechazarClave;
        final List<String> recibido = new CopyOnWriteArrayList<>();

        ServidorFalso(boolean rechazarClave) throws IOException {
            this.rechazarClave = rechazarClave;
            servidor = new ServerSocket(0);
            hilo = new Thread(this::atender);
            hilo.setDaemon(true);
            hilo.start();
        }

        int puerto() {
            return servidor.getLocalPort();
        }

        private void atender() {
            try (Socket s = servidor.accept()) {
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.US_ASCII));
                OutputStream out = s.getOutputStream();
                responder(out, "220 listo");
                boolean datos = false;
                int pasoAuth = 0;
                String linea;
                while ((linea = in.readLine()) != null) {
                    recibido.add(linea);
                    if (datos) {
                        if (linea.equals(".")) {
                            datos = false;
                            responder(out, "250 recibido");
                        }
                    } else if (pasoAuth > 0) {
                        pasoAuth = pasoAuth == 1 ? 2 : 0;
                        responder(out, pasoAuth == 2 ? "334 Password:" : rechazarClave ? "535 credenciales incorrectas" : "235 ok");
                    } else if (linea.startsWith("EHLO")) {
                        responder(out, "250-falso\r\n250 AUTH LOGIN");
                    } else if (linea.equals("AUTH LOGIN")) {
                        pasoAuth = 1;
                        responder(out, "334 Username:");
                    } else if (linea.equals("DATA")) {
                        datos = true;
                        responder(out, "354 siga");
                    } else if (linea.equals("QUIT")) {
                        break;
                    } else {
                        responder(out, "250 ok");
                    }
                }
            } catch (IOException e) {
                recibido.add("ERROR " + e.getMessage());
            }
        }

        private static void responder(OutputStream out, String texto) throws IOException {
            out.write((texto + "\r\n").getBytes(StandardCharsets.US_ASCII));
            out.flush();
        }

        /** Espera a que termine la conversación (el cliente envía QUIT al final). */
        void esperar() throws InterruptedException {
            hilo.join(5000);
        }

        @Override
        public void close() throws IOException {
            servidor.close();
        }
    }

    private static String decodificar(String base64) {
        return new String(Base64.getMimeDecoder().decode(base64), StandardCharsets.UTF_8);
    }

    private SolicitudCompra solicitud() {
        SolicitudCompra s = new SolicitudCompra();
        s.setIdSolicitud(7);
        s.setNombreProveedor("Molinos del Sur S.A.C.");
        s.setNombreInsumo("Harina preparada");
        s.setUnidad("kg");
        s.setCantidad(25.0);
        s.setMotivo("Reposición de stock");
        return s;
    }

    @Test
    void tabla25_envioSmtpConAutenticacionYCuerpoEnUtf8() throws Exception {
        try (ServidorFalso servidor = new ServidorFalso(false)) {
            CorreoService correo = new CorreoService("localhost", servidor.puerto(), "almacen@deliciasdelvalle.pe",
                    "clave123", "almacen@deliciasdelvalle.pe", false);
            correo.enviar("ventas@molinosdelsur.pe", "Solicitud de compra N.° 7 - Delicias del Valle",
                    CorreoService.redactar(solicitud(), "Lucía Torres"));
            servidor.esperar();

            List<String> r = servidor.recibido;
            assertEquals("almacen@deliciasdelvalle.pe", decodificar(r.get(r.indexOf("AUTH LOGIN") + 1)));
            assertEquals("clave123", decodificar(r.get(r.indexOf("AUTH LOGIN") + 2)));
            assertTrue(r.contains("MAIL FROM:<almacen@deliciasdelvalle.pe>"));
            assertTrue(r.contains("RCPT TO:<ventas@molinosdelsur.pe>"));

            List<String> mensaje = r.subList(r.indexOf("DATA") + 1, r.indexOf("."));
            String asunto = mensaje.stream().filter(l -> l.startsWith("Subject: ")).findFirst().orElse("");
            assertEquals("Solicitud de compra N.° 7 - Delicias del Valle",
                    decodificar(asunto.substring("Subject: =?UTF-8?B?".length(), asunto.length() - 2)));
            String cuerpo = decodificar(String.join("", mensaje.subList(mensaje.indexOf("") + 1, mensaje.size())));
            assertTrue(cuerpo.contains("Insumo: Harina preparada"));
            assertTrue(cuerpo.contains("Cantidad: 25 kg"));           // sin ".0"
            assertTrue(cuerpo.contains("Solicitado por: Lucía Torres"));
        }
    }

    @Test
    void tabla25_correoConSaltoDeLineaNoSeEnvia() {
        CorreoService correo = new CorreoService("localhost", 1, null, null, "almacen@deliciasdelvalle.pe", false);
        assertThrows(IOException.class,
                () -> correo.enviar("ventas@molinosdelsur.pe\r\nBcc: otro@dominio.pe", "Asunto", "Texto"));
        assertThrows(IOException.class, () -> correo.enviar(null, "Asunto", "Texto"));
    }

    @Test
    void tabla25_siElServidorRechazaLaClaveFallaSinEnviarElCorreo() throws Exception {
        try (ServidorFalso servidor = new ServidorFalso(true)) {
            CorreoService correo = new CorreoService("localhost", servidor.puerto(), "almacen@deliciasdelvalle.pe",
                    "mala", "almacen@deliciasdelvalle.pe", false);
            IOException e = assertThrows(IOException.class, () -> correo.enviar("ventas@molinosdelsur.pe", "Asunto", "Texto"));
            assertTrue(e.getMessage().contains("535"));
            servidor.esperar();
            assertTrue(!servidor.recibido.contains("DATA"));
        }
    }
}
