package pe.odontocita.seguridad;

import java.io.Serializable;
import pe.odontocita.modelo.CodigoRol;

/**
 * Lo que se guarda en la sesión al iniciar: solo datos, nunca la entidad ni la contraseña.
 * Los JSP lo leen como ${usuario.nombre}, ${usuario.admin}, etc.
 */
public class UsuarioSesion implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String ATRIBUTO = "usuario";

    private final int idUsuario;
    private final String username;
    private final String nombre;
    private final CodigoRol rol;
    /** Solo para el rol ODONTOLOGO; sirve para mostrarle únicamente lo suyo (RN10). */
    private final Integer idOdontologo;

    public UsuarioSesion(int idUsuario, String username, String nombre, CodigoRol rol, Integer idOdontologo) {
        this.idUsuario = idUsuario;
        this.username = username;
        this.nombre = nombre;
        this.rol = rol;
        this.idOdontologo = idOdontologo;
    }

    public int getIdUsuario() {
        return idUsuario;
    }

    public String getUsername() {
        return username;
    }

    public String getNombre() {
        return nombre;
    }

    public CodigoRol getRol() {
        return rol;
    }

    public Integer getIdOdontologo() {
        return idOdontologo;
    }

    public String getRolTexto() {
        return switch (rol) {
            case ADMIN -> "Administrador";
            case RECEPCION -> "Recepción";
            case ODONTOLOGO -> "Odontólogo";
        };
    }

    public boolean isAdmin() {
        return rol == CodigoRol.ADMIN;
    }

    public boolean isRecepcion() {
        return rol == CodigoRol.RECEPCION;
    }

    public boolean isOdontologo() {
        return rol == CodigoRol.ODONTOLOGO;
    }
}
