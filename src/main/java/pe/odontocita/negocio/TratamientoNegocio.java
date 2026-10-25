package pe.odontocita.negocio;

import static pe.odontocita.negocio.EspecialidadNegocio.exigirAdmin;

import jakarta.persistence.PersistenceException;
import java.util.List;
import java.util.Map;
import pe.odontocita.dao.TratamientoDAO;
import pe.odontocita.modelo.Tratamiento;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Transaccion;

/**
 * RF06: tratamientos y precios. Solo el administrador.
 * Cambiar un precio no cambia las atenciones pasadas: cada detalle guardó su propio precio (RN06).
 */
public class TratamientoNegocio {

    public List<Tratamiento> listar(UsuarioSesion usuario) {
        exigirAdmin(usuario);
        return Transaccion.resultado(em -> new TratamientoDAO(em).listar(null));
    }

    public Tratamiento obtener(int id, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Tratamiento t = Transaccion.resultado(em -> new TratamientoDAO(em).buscarPorId(id));
        if (t == null) {
            throw new NegocioException("El tratamiento no existe.");
        }
        return t;
    }

    public int guardar(Formulario f, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Map<String, String> errores = ValidacionAdmin.tratamiento(f);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        try {
            return Transaccion.resultado(em -> {
                TratamientoDAO dao = new TratamientoDAO(em);
                Tratamiento t = f.isNuevo() ? new Tratamiento() : dao.buscarPorId(Integer.parseInt(f.get("id")));
                if (t == null) {
                    throw new NegocioException("El tratamiento no existe.");
                }
                if (dao.existeNombre(f.get("nombre"), t.getId())) {
                    throw new ValidacionException(Map.of("nombre", "Ya existe un tratamiento con ese nombre."));
                }
                t.setNombre(f.get("nombre"));
                t.setDescripcion(f.get("descripcion").isEmpty() ? null : f.get("descripcion"));
                t.setPrecio(ValidacionAdmin.precio(f.get("precio")));
                if (f.isNuevo()) {
                    dao.registrar(t);
                }
                return t.getId();
            });
        } catch (PersistenceException ex) {
            if (Transaccion.violaRestriccion(ex, "uq_tratamiento_nombre")) {
                throw new ValidacionException(Map.of("nombre", "Ya existe un tratamiento con ese nombre."));
            }
            throw ex;
        }
    }

    /** Un tratamiento desactivado ya no se ofrece en nuevas atenciones, pero sigue en el historial. */
    public void cambiarEstado(int id, boolean activo, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Transaccion.ejecutar(em -> {
            Tratamiento t = new TratamientoDAO(em).buscarPorId(id);
            if (t == null) {
                throw new NegocioException("El tratamiento no existe.");
            }
            t.setActivo(activo);
        });
    }
}
