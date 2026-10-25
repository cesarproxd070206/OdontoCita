package pe.odontocita.negocio;

import jakarta.persistence.PersistenceException;
import java.util.List;
import java.util.Map;
import pe.odontocita.dao.EspecialidadDAO;
import pe.odontocita.modelo.Especialidad;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Transaccion;

/** RF04: especialidades. Solo el administrador. */
public class EspecialidadNegocio {

    public List<Especialidad> listar(UsuarioSesion usuario) {
        exigirAdmin(usuario);
        return Transaccion.resultado(em -> new EspecialidadDAO(em).listar(null));
    }

    public Especialidad obtener(int id, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Especialidad e = Transaccion.resultado(em -> new EspecialidadDAO(em).buscarPorId(id));
        if (e == null) {
            throw new NegocioException("La especialidad no existe.");
        }
        return e;
    }

    public int guardar(Formulario f, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Map<String, String> errores = ValidacionAdmin.especialidad(f);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        try {
            return Transaccion.resultado(em -> {
                EspecialidadDAO dao = new EspecialidadDAO(em);
                Especialidad e = f.isNuevo() ? new Especialidad() : dao.buscarPorId(Integer.parseInt(f.get("id")));
                if (e == null) {
                    throw new NegocioException("La especialidad no existe.");
                }
                if (dao.existeNombre(f.get("nombre"), e.getId())) {
                    throw new ValidacionException(Map.of("nombre", "Ya existe una especialidad con ese nombre."));
                }
                e.setNombre(f.get("nombre"));
                if (f.isNuevo()) {
                    dao.registrar(e);
                }
                return e.getId();
            });
        } catch (PersistenceException ex) {
            if (Transaccion.violaRestriccion(ex, "uq_especialidad_nombre")) {
                throw new ValidacionException(Map.of("nombre", "Ya existe una especialidad con ese nombre."));
            }
            throw ex;
        }
    }

    /** No se desactiva una especialidad que todavía usan odontólogos activos. */
    public void cambiarEstado(int id, boolean activa, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Transaccion.ejecutar(em -> {
            EspecialidadDAO dao = new EspecialidadDAO(em);
            Especialidad e = dao.buscarPorId(id);
            if (e == null) {
                throw new NegocioException("La especialidad no existe.");
            }
            long odontologos = dao.odontologosActivos(id);
            if (!activa && odontologos > 0) {
                throw new NegocioException("No se puede desactivar: la tienen " + odontologos
                        + " odontólogo(s) activo(s). Cámbiales la especialidad primero.");
            }
            e.setActivo(activa);
        });
    }

    static void exigirAdmin(UsuarioSesion usuario) {
        if (!usuario.isAdmin()) {
            throw new AccesoDenegadoException();
        }
    }
}
