package pe.odontocita.negocio;

import static pe.odontocita.negocio.EspecialidadNegocio.exigirAdmin;

import jakarta.persistence.PersistenceException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.mindrot.jbcrypt.BCrypt;
import pe.odontocita.dao.EspecialidadDAO;
import pe.odontocita.dao.OdontologoDAO;
import pe.odontocita.dao.UsuarioDAO;
import pe.odontocita.modelo.CodigoRol;
import pe.odontocita.modelo.Especialidad;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.modelo.Usuario;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Transaccion;

/**
 * RF04: odontólogos. Al registrar uno se crea también su cuenta de usuario (rol ODONTOLOGO),
 * en la misma transacción: o se crean las dos cosas, o ninguna.
 */
public class OdontologoNegocio {

    public List<Odontologo> listar(UsuarioSesion usuario) {
        exigirAdmin(usuario);
        return Transaccion.resultado(em -> new OdontologoDAO(em).listar());
    }

    public Odontologo obtener(int id, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Odontologo o = Transaccion.resultado(em -> new OdontologoDAO(em).buscarPorId(id));
        if (o == null) {
            throw new NegocioException("El odontólogo no existe.");
        }
        return o;
    }

    /** Especialidades para elegir en el formulario: solo las activas. */
    public List<Especialidad> especialidades(UsuarioSesion usuario) {
        exigirAdmin(usuario);
        return Transaccion.resultado(em -> new EspecialidadDAO(em).listar(true));
    }

    public int guardar(Formulario f, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Map<String, String> errores = ValidacionAdmin.odontologo(f);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        String cop = ValidacionAdmin.cop(f.get("cop"));
        try {
            return Transaccion.resultado(em -> {
                OdontologoDAO dao = new OdontologoDAO(em);
                Odontologo o = f.isNuevo() ? new Odontologo() : dao.buscarPorId(Integer.parseInt(f.get("id")));
                if (o == null) {
                    throw new NegocioException("El odontólogo no existe.");
                }
                Especialidad especialidad = new EspecialidadDAO(em).buscarPorId(Integer.parseInt(f.get("especialidad")));
                if (especialidad == null || !especialidad.isActivo()) {
                    throw new ValidacionException(Map.of("especialidad", "Elige una especialidad activa."));
                }
                if (dao.existeCop(cop, o.getId())) {
                    throw new ValidacionException(Map.of("cop", "Ya hay un odontólogo con esa colegiatura."));
                }
                o.setNombres(f.get("nombres"));
                o.setApellidos(f.get("apellidos"));
                o.setCop(cop);
                o.setEspecialidad(especialidad);

                if (f.isNuevo()) {
                    UsuarioDAO usuarios = new UsuarioDAO(em);
                    String username = f.get("username").toLowerCase();
                    if (usuarios.existeUsername(username)) {
                        throw new ValidacionException(Map.of("username", "Ese usuario ya existe."));
                    }
                    Usuario cuenta = new Usuario();
                    cuenta.setUsername(username);
                    cuenta.setPasswordHash(BCrypt.hashpw(f.get("clave"), BCrypt.gensalt(10)));
                    cuenta.setRol(usuarios.rol(CodigoRol.ODONTOLOGO));
                    usuarios.registrar(cuenta);
                    o.setUsuario(cuenta);
                    dao.registrar(o);
                }
                return o.getId();
            });
        } catch (PersistenceException ex) {
            if (Transaccion.violaRestriccion(ex, "uq_odontologo_cop")) {
                throw new ValidacionException(Map.of("cop", "Ya hay un odontólogo con esa colegiatura."));
            }
            if (Transaccion.violaRestriccion(ex, "uq_usuario_username")) {
                throw new ValidacionException(Map.of("username", "Ese usuario ya existe."));
            }
            throw ex;
        }
    }

    /** RN11: no se desactiva a un odontólogo con citas programadas pendientes. */
    public void cambiarEstado(int id, boolean activo, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Transaccion.ejecutar(em -> {
            OdontologoDAO dao = new OdontologoDAO(em);
            Odontologo o = dao.bloquear(id);
            if (o == null) {
                throw new NegocioException("El odontólogo no existe.");
            }
            long pendientes = dao.citasPendientes(id, LocalDate.now(), LocalTime.now());
            if (!activo && pendientes > 0) {
                throw new NegocioException("No se puede desactivar: tiene " + pendientes
                        + " cita(s) programada(s). Reprográmalas o cancélalas primero.");
            }
            o.setActivo(activo);
        });
    }
}
