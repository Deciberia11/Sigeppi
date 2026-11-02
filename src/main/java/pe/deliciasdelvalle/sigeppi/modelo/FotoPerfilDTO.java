package pe.deliciasdelvalle.sigeppi.modelo;

/** Foto de perfil tal como se guarda en la BD: bytes de la imagen y su tipo MIME. */
public class FotoPerfilDTO {

    private final byte[] contenido;
    private final String tipo;

    public FotoPerfilDTO(byte[] contenido, String tipo) {
        this.contenido = contenido;
        this.tipo = tipo;
    }

    public byte[] getContenido() { return contenido; }
    public String getTipo() { return tipo; }
}
