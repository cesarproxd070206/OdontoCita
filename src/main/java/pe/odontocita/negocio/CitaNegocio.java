package pe.odontocita.negocio;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import pe.odontocita.dao.CitaDAO;
import pe.odontocita.dao.HorarioDAO;
import pe.odontocita.dao.OdontologoDAO;
import pe.odontocita.dao.PacienteDAO;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.EstadoCita;
import pe.odontocita.modelo.HorarioOdontologo;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.modelo.Paciente;
import pe.odontocita.modelo.Usuario;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Reloj;
import pe.odontocita.util.Transaccion;

/**
 * RF08–RF10: agenda de citas.
 * Permisos (sección 4 del diseño): recepción agenda, reprograma, cancela y marca inasistencias;
 * el admin solo mira; el odontólogo ve únicamente su propia agenda (RN10).
 *
 * Regla de concurrencia: todo lo que cambia la agenda de un odontólogo empieza bloqueando su fila
 * (OdontologoDAO.bloquear). Dos recepcionistas que reservan el mismo hueco a la vez quedan en fila:
 * la segunda espera, ve la cita de la primera y recibe "se cruza" (prueba T06).
 */
public class CitaNegocio {

    public List<Cita> agenda(LocalDate fecha, Integer idOdontologo, UsuarioSesion usuario) {
        Integer filtro = usuario.isOdontologo() ? usuario.getIdOdontologo() : idOdontologo;
        return Transaccion.resultado(em -> new CitaDAO(em).agenda(fecha, filtro));
    }

    public Cita obtener(int id, UsuarioSesion usuario) {
        Cita cita = Transaccion.resultado(em -> new CitaDAO(em).buscarPorId(id));
        if (cita == null) {
            throw new NegocioException("La cita no existe.");
        }
        if (usuario.isOdontologo() && !cita.getOdontologo().getId().equals(usuario.getIdOdontologo())) {
            throw new AccesoDenegadoException();
        }
        return cita;
    }

    /** Odontólogos activos, para el filtro de la agenda y el formulario. */
    public List<Odontologo> odontologos() {
        return Transaccion.resultado(em -> new OdontologoDAO(em).activos());
    }

    /** Pacientes activos, para sugerir el DNI al agendar. */
    public List<Paciente> pacientes(UsuarioSesion usuario) {
        exigirRecepcion(usuario);
        return Transaccion.resultado(em -> new PacienteDAO(em).activos());
    }

    /** Intervalos de atención del odontólogo en esa fecha (según el día de la semana). */
    public List<HorarioOdontologo> horarioDelDia(int idOdontologo, LocalDate fecha) {
        return Transaccion.resultado(em -> ReglasCita.delDia(new HorarioDAO(em).deOdontologo(idOdontologo), fecha));
    }

    /** Citas que ya ocupan la agenda del odontólogo en esa fecha. */
    public List<Cita> ocupadas(int idOdontologo, LocalDate fecha) {
        return Transaccion.resultado(em -> new CitaDAO(em).ocupadas(idOdontologo, fecha));
    }

    /** T3: agendar una cita nueva. Devuelve la cita creada. */
    public Cita agendar(Formulario f, UsuarioSesion usuario) {
        exigirRecepcion(usuario);
        LocalDateTime ahora = Reloj.ahora();
        Map<String, String> errores = ReglasCita.validar(f, ahora);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        int idOdontologo = Integer.parseInt(f.get("odontologo"));
        LocalDate fecha = ReglasCita.fecha(f.get("fecha"));
        LocalTime inicio = ReglasCita.inicio(f.get("inicio"));
        LocalTime fin = ReglasCita.fin(inicio, ReglasCita.duracion(f.get("duracion")));

        return Transaccion.resultado(em -> {
            // 1) El odontólogo, bloqueado: otra reserva con él espera aquí hasta que esta termine
            Odontologo odontologo = new OdontologoDAO(em).bloquear(idOdontologo);
            if (odontologo == null || !odontologo.isActivo()) {
                throw new ValidacionException(Map.of("odontologo", "Elige un odontólogo activo."));
            }
            // 2) El paciente, también bloqueado: no se puede desactivar mientras se le agenda
            PacienteDAO pacientes = new PacienteDAO(em);
            Integer idPaciente = pacientes.idPorDni(f.get("dni"));
            if (idPaciente == null) {
                throw new ValidacionException(Map.of("dni", "No hay un paciente registrado con ese DNI."));
            }
            Paciente paciente = pacientes.bloquear(idPaciente);
            if (!paciente.isActivo()) {
                throw new ValidacionException(Map.of("dni", "Ese paciente está desactivado. Actívalo antes de agendarle una cita."));
            }
            // 3) Horario y cruces, con las citas que ya confirmaron los demás
            revisarAgenda(em, idOdontologo, fecha, inicio, fin, null);
            revisarPaciente(em, paciente.getId(), fecha, inicio, fin, null);

            Cita cita = new Cita();
            cita.setPaciente(paciente);
            cita.setOdontologo(odontologo);
            cita.setFecha(fecha);
            cita.setHoraInicio(inicio);
            cita.setHoraFin(fin);
            cita.setMotivo(textoOpcional(f.get("motivo")));
            cita.setCreadoPor(em.getReference(Usuario.class, usuario.getIdUsuario()));
            new CitaDAO(em).registrar(cita);
            return cita;
        });
    }

    /** T4: cambiar fecha, hora o duración. El paciente y el odontólogo no cambian. */
    public Cita reprogramar(int id, Formulario f, UsuarioSesion usuario) {
        exigirRecepcion(usuario);
        LocalDateTime ahora = Reloj.ahora();
        Map<String, String> errores = ReglasCita.validar(f, ahora);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        LocalDate fecha = ReglasCita.fecha(f.get("fecha"));
        LocalTime inicio = ReglasCita.inicio(f.get("inicio"));
        LocalTime fin = ReglasCita.fin(inicio, ReglasCita.duracion(f.get("duracion")));

        return Transaccion.resultado(em -> {
            Cita cita = bloquearCita(em, id);
            if (!cita.isProgramada()) {
                throw new NegocioException("Solo se reprograma una cita programada; " + estadoActual(cita));
            }
            if (!cita.getOdontologo().isActivo()) {
                throw new NegocioException("El odontólogo de esta cita está desactivado. Cancélala y agenda una nueva.");
            }
            // Una cita programada que ya pasó no impide desactivar al paciente: se revisa aquí
            Paciente paciente = new PacienteDAO(em).bloquear(cita.getPaciente().getId());
            if (!paciente.isActivo()) {
                throw new NegocioException("El paciente está desactivado. Actívalo antes de reprogramar su cita.");
            }
            // RN12: al buscar cruces no se cuenta la propia cita
            revisarAgenda(em, cita.getOdontologo().getId(), fecha, inicio, fin, cita);
            revisarPaciente(em, paciente.getId(), fecha, inicio, fin, cita);
            cita.setFecha(fecha);
            cita.setHoraInicio(inicio);
            cita.setHoraFin(fin);
            cita.setMotivo(textoOpcional(f.get("motivo")));
            return cita;
        });
    }

    /** RF09: cancelar con su motivo (ya sin espacios de más: viene de Formulario). Solo una cita programada que todavía no empieza. */
    public Cita cancelar(int id, String motivo, UsuarioSesion usuario) {
        exigirRecepcion(usuario);
        String limpio = motivo == null ? "" : motivo.trim();
        if (limpio.length() < 3 || limpio.length() > 200) {
            throw new ValidacionException(Map.of("motivo", "Escribe el motivo de la cancelación (de 3 a 200 caracteres)."));
        }
        LocalDateTime ahora = Reloj.ahora();
        return Transaccion.resultado(em -> {
            Cita cita = bloquearCita(em, id);
            if (!cita.puedeCancelar(ahora)) {
                throw new NegocioException(cita.isProgramada()
                        ? "La cita ya empezó o ya pasó. Si el paciente no vino, marca la inasistencia."
                        : "Solo se cancela una cita programada; " + estadoActual(cita));
            }
            cita.cancelar(limpio, em.getReference(Usuario.class, usuario.getIdUsuario()), ahora);
            return cita;
        });
    }

    /** RN04: inasistencia solo de una cita programada cuya hora de fin ya pasó. */
    public Cita marcarInasistencia(int id, UsuarioSesion usuario) {
        exigirRecepcion(usuario);
        LocalDateTime ahora = Reloj.ahora();
        return Transaccion.resultado(em -> {
            Cita cita = bloquearCita(em, id);
            if (!cita.puedeMarcarInasistencia(ahora)) {
                throw new NegocioException(cita.isProgramada()
                        ? "La cita termina a las " + cita.getHoraFin() + " del " + cita.getFechaTexto()
                                + ": la inasistencia se marca después."
                        : "Solo se marca inasistencia en una cita programada; " + estadoActual(cita));
            }
            cita.setEstado(EstadoCita.NO_ASISTIO);
            return cita;
        });
    }

    public boolean puedeEditar(UsuarioSesion usuario) {
        return usuario.isRecepcion();
    }

    /** Odontólogo, paciente y cita bloqueados, en ese orden (CitaDAO.bloquearConOdontologoYPaciente). */
    private static Cita bloquearCita(EntityManager em, int id) {
        Cita cita = new CitaDAO(em).bloquearConOdontologoYPaciente(id);
        if (cita == null) {
            throw new NegocioException("La cita no existe.");
        }
        return cita;
    }

    /** RN02 (dentro del horario de ese día) y RN01 (sin cruces con otra cita). */
    private static void revisarAgenda(EntityManager em, int idOdontologo, LocalDate fecha,
                                      LocalTime inicio, LocalTime fin, Cita propia) {
        List<HorarioOdontologo> horarios = new HorarioDAO(em).deOdontologo(idOdontologo);
        if (!ReglasCita.dentroDeHorario(horarios, fecha, inicio, fin)) {
            String horario = ReglasCita.horarioTexto(ReglasCita.delDia(horarios, fecha));
            throw new ValidacionException(Map.of("inicio", horario.isEmpty()
                    ? "El odontólogo no atiende ese día de la semana."
                    : "Fuera del horario del odontólogo ese día (" + horario + "). La cita debe caber entera en un intervalo."));
        }
        Optional<Cita> cruce = ReglasCita.cruce(new CitaDAO(em).ocupadas(idOdontologo, fecha), inicio, fin, propia);
        if (cruce.isPresent()) {
            Cita otra = cruce.get();
            throw new ValidacionException(Map.of("inicio", "Se cruza con otra cita de ese odontólogo: "
                    + otra.getHorasTexto() + " (" + otra.getPaciente().getNombreCompleto() + ")."));
        }
    }

    /** El paciente ya está bloqueado: dos reservas para él se comprueban una después de otra. */
    private static void revisarPaciente(EntityManager em, int idPaciente, LocalDate fecha,
                                         LocalTime inicio, LocalTime fin, Cita propia) {
        List<Cita> citas = new CitaDAO(em).ocupadasDePaciente(idPaciente, fecha);
        if (ReglasCita.cruce(citas, inicio, fin, propia).isPresent()) {
            throw new ValidacionException(Map.of("inicio",
                    "El paciente ya tiene otra cita en ese horario. Elige una hora diferente."));
        }
    }

    /** "esta figura como «No asistió»." */
    private static String estadoActual(Cita cita) {
        return "esta figura como «" + cita.getEstado().getTexto() + "».";
    }

    private static String textoOpcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto;
    }

    private void exigirRecepcion(UsuarioSesion usuario) {
        if (!puedeEditar(usuario)) {
            throw new AccesoDenegadoException();
        }
    }
}
