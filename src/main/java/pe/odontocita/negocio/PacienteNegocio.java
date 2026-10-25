package pe.odontocita.negocio;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import pe.odontocita.dao.PacienteDAO;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.Paciente;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.JPA;
import pe.odontocita.util.Pagina;
import pe.odontocita.util.Reloj;
import pe.odontocita.util.Transaccion;

/**
 * RF07: alta, consulta, edición, baja controlada y búsqueda de pacientes.
 * Permisos (sección 4 del diseño): recepción hace todo; admin solo consulta;
 * el odontólogo consulta únicamente a los pacientes que tienen citas con él (RN10).
 */
public class PacienteNegocio {

    public static final int POR_PAGINA = 10;

    public Pagina<Paciente> buscar(String texto, String estado, int numero, UsuarioSesion usuario) {
        String[] palabras = palabras(texto);
        Boolean activo = Boolean.TRUE;  // por defecto, solo activos
        if ("inactivos".equals(estado)) {
            activo = Boolean.FALSE;
        } else if ("todos".equals(estado)) {
            activo = null;
        }
        Integer idOdontologo = usuario.isOdontologo() ? usuario.getIdOdontologo() : null;

        try (EntityManager em = JPA.em()) {
            PacienteDAO dao = new PacienteDAO(em);
            long total = dao.contar(palabras, activo, idOdontologo);
            int pagina = Pagina.corregir(numero, POR_PAGINA, total);
            List<Paciente> lista = dao.buscar(palabras, activo, idOdontologo, Pagina.inicio(pagina, POR_PAGINA), POR_PAGINA);
            return new Pagina<>(lista, pagina, POR_PAGINA, total);
        }
    }

    /** Hasta 4 palabras de lo buscado ("ana ramirez" busca las dos). */
    static String[] palabras(String texto) {
        String limpio = texto == null ? "" : texto.trim();
        if (limpio.isEmpty()) {
            return new String[0];
        }
        String[] todas = limpio.split("\\s+");
        return todas.length <= 4 ? todas : Arrays.copyOf(todas, 4);
    }

    public Paciente obtener(int id, UsuarioSesion usuario) {
        try (EntityManager em = JPA.em()) {
            PacienteDAO dao = new PacienteDAO(em);
            Paciente paciente = dao.buscarPorId(id);
            if (paciente == null) {
                throw new NegocioException("El paciente no existe.");
            }
            if (usuario.isOdontologo() && !dao.tieneCitaCon(id, usuario.getIdOdontologo())) {
                throw new AccesoDenegadoException();
            }
            return paciente;
        }
    }

    /** Citas del paciente; el odontólogo ve solo las que tuvo con él. */
    public List<Cita> historial(int id, UsuarioSesion usuario) {
        try (EntityManager em = JPA.em()) {
            PacienteDAO dao = new PacienteDAO(em);
            if (usuario.isOdontologo()) {
                if (!dao.tieneCitaCon(id, usuario.getIdOdontologo())) {
                    throw new AccesoDenegadoException();
                }
                return dao.historial(id, usuario.getIdOdontologo());
            }
            return dao.historial(id, null);
        }
    }

    /** Registra un paciente nuevo o guarda los cambios de uno existente. Devuelve su id. */
    public int guardar(FormularioPaciente formulario, UsuarioSesion usuario) {
        exigirRecepcion(usuario);
        Map<String, String> errores = ValidacionPaciente.validar(formulario, Reloj.hoy());
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }

        try (EntityManager em = JPA.em()) {
            PacienteDAO dao = new PacienteDAO(em);
            EntityTransaction tx = em.getTransaction();
            try {
                tx.begin();
                Paciente paciente;
                if (formulario.isNuevo()) {
                    paciente = new Paciente();
                } else {
                    paciente = dao.buscarPorId(Integer.parseInt(formulario.getId()));
                    if (paciente == null) {
                        throw new NegocioException("El paciente no existe.");
                    }
                }
                if (dao.existeDni(formulario.getDni(), paciente.getId())) {
                    throw new ValidacionException(Map.of("dni", "Ya hay un paciente registrado con ese DNI."));
                }
                ValidacionPaciente.copiar(formulario, paciente);
                if (formulario.isNuevo()) {
                    dao.registrar(paciente);
                }
                tx.commit();  // en una edición, JPA guarda solo los cambios (la entidad está administrada)
                return paciente.getId();
            } catch (PersistenceException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                // Dos recepcionistas registran el mismo DNI a la vez: la base lo rechaza por el UNIQUE
                if (Transaccion.violaRestriccion(e, "uq_paciente_dni")) {
                    throw new ValidacionException(Map.of("dni", "Ya hay un paciente registrado con ese DNI."));
                }
                throw e;
            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
    }

    /** Baja lógica (activo = false) o reactivación. Nunca se borra: el paciente tiene historial. */
    public void cambiarEstado(int id, boolean activo, UsuarioSesion usuario) {
        exigirRecepcion(usuario);
        try (EntityManager em = JPA.em()) {
            PacienteDAO dao = new PacienteDAO(em);
            EntityTransaction tx = em.getTransaction();
            try {
                tx.begin();
                // Bloqueado: si a la vez le están agendando una cita, se espera y luego se cuenta con ella
                Paciente paciente = dao.bloquear(id);
                if (paciente == null) {
                    throw new NegocioException("El paciente no existe.");
                }
                if (!activo && dao.citasPendientes(id, Reloj.hoy(), Reloj.ahora().toLocalTime()) > 0) {
                    throw new NegocioException("No se puede desactivar: el paciente tiene citas programadas. "
                            + "Cancélalas o reprográmalas primero.");
                }
                paciente.setActivo(activo);
                tx.commit();
            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
    }

    public boolean puedeEditar(UsuarioSesion usuario) {
        return usuario.isRecepcion();
    }

    private void exigirRecepcion(UsuarioSesion usuario) {
        if (!puedeEditar(usuario)) {
            throw new AccesoDenegadoException();
        }
    }
}
