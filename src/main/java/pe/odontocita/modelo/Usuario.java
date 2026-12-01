package pe.odontocita.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import pe.odontocita.util.Reloj;

@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Integer id;

    @Column(nullable = false, length = 60, unique = true)
    private String username;

    /** Persona que usa la cuenta. En las cuentas de odontólogos va vacío: su nombre está en su ficha. */
    @Column(name = "nombre_completo", length = 120)
    private String nombreCompleto;

    /** Hash BCrypt; la contraseña nunca se guarda. */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_rol", nullable = false)
    private Rol rol;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "ultimo_acceso")
    private LocalDateTime ultimoAcceso;

    /** Contraseñas equivocadas seguidas desde el último acceso correcto. */
    @Column(name = "intentos_fallidos", nullable = false)
    private int intentosFallidos;

    /** Mientras no llegue esta hora, la cuenta no puede entrar (ni con la contraseña correcta). */
    @Column(name = "bloqueado_hasta")
    private LocalDateTime bloqueadoHasta;

    /** Tras 5 contraseñas equivocadas seguidas, la cuenta se bloquea 15 minutos. */
    public static final int MAX_INTENTOS = 5;
    public static final int MINUTOS_BLOQUEO = 15;

    public boolean estaBloqueado(LocalDateTime ahora) {
        return bloqueadoHasta != null && ahora.isBefore(bloqueadoHasta);
    }

    /** Una contraseña equivocada más. Al llegar a 5 se bloquea y el contador vuelve a cero. */
    public void registrarFallo(LocalDateTime ahora) {
        intentosFallidos++;
        if (intentosFallidos >= MAX_INTENTOS) {
            bloqueadoHasta = ahora.plusMinutes(MINUTOS_BLOQUEO);
            intentosFallidos = 0;
        }
    }

    /** Entró bien: se olvidan los fallos anteriores. */
    public void registrarAcceso(LocalDateTime ahora) {
        ultimoAcceso = ahora;
        intentosFallidos = 0;
        bloqueadoHasta = null;
    }

    /** El administrador la desbloquea (al restablecer la contraseña o al activarla). */
    public void desbloquear() {
        intentosFallidos = 0;
        bloqueadoHasta = null;
    }

    /** Para la lista de usuarios: ¿está bloqueada ahora mismo? */
    public boolean isBloqueadaAhora() {
        return estaBloqueado(Reloj.ahora());
    }

    /** El nombre de la persona si se registró; si no, el nombre de usuario. Sale en la constancia y en la agenda. */
    public String getNombreVisible() {
        return nombreCompleto == null || nombreCompleto.isBlank() ? username : nombreCompleto;
    }

    public Integer getId() {
        return id;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(String nombreCompleto) {
        this.nombreCompleto = nombreCompleto;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public LocalDateTime getUltimoAcceso() {
        return ultimoAcceso;
    }

    public int getIntentosFallidos() {
        return intentosFallidos;
    }

    public LocalDateTime getBloqueadoHasta() {
        return bloqueadoHasta;
    }
}
