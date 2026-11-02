package pe.deliciasdelvalle.sigeppi.modelo;

import java.time.LocalDateTime;

/** Trabajador con cuenta en SIGEPPI. */
public class Usuario {
    private int idUsuario;
    private String nombreUsuario;
    private String contrasena;
    private String nombres;
    private String apellidos;
    private boolean estado = true;
    private LocalDateTime ultimoAcceso;
    private Rol rol;
    private Tienda tienda;
    private String correo;
    private String telefono;
    private LocalDateTime fechaRegistro;
    private boolean tieneFoto;
    /** Cambia cada vez que se sube una foto; se usa en la URL para que el navegador no muestre la anterior. */
    private long versionFoto;

    public int getIdUsuario() { return idUsuario; }
    public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }
    public String getNombreUsuario() { return nombreUsuario; }
    public void setNombreUsuario(String nombreUsuario) { this.nombreUsuario = nombreUsuario; }
    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public boolean isEstado() { return estado; }
    public void setEstado(boolean estado) { this.estado = estado; }
    public LocalDateTime getUltimoAcceso() { return ultimoAcceso; }
    public void setUltimoAcceso(LocalDateTime ultimoAcceso) { this.ultimoAcceso = ultimoAcceso; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
    public Tienda getTienda() { return tienda; }
    public void setTienda(Tienda tienda) { this.tienda = tienda; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }
    public boolean isTieneFoto() { return tieneFoto; }
    public void setTieneFoto(boolean tieneFoto) { this.tieneFoto = tieneFoto; }
    public long getVersionFoto() { return versionFoto; }
    public void setVersionFoto(long versionFoto) { this.versionFoto = versionFoto; }

    public boolean tieneRol(String nombreRol) {
        return rol != null && rol.getNombre().equals(nombreRol);
    }

    public String getNombreCompleto() {
        return (nombres == null ? "" : nombres) + " " + (apellidos == null ? "" : apellidos);
    }

    /** Iniciales para el avatar cuando no hay foto (ej. "AV"). */
    public String getIniciales() {
        String n = nombres == null || nombres.isBlank() ? "" : nombres.trim().substring(0, 1);
        String a = apellidos == null || apellidos.isBlank() ? "" : apellidos.trim().substring(0, 1);
        return (n + a).toUpperCase();
    }

    public String getFechaRegistroTexto() {
        return fechaRegistro == null ? "" : fechaRegistro.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public String getUltimoAccesoTexto() {
        return ultimoAcceso == null ? "" : ultimoAcceso.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }
}
