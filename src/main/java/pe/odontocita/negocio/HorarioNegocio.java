package pe.odontocita.negocio;

import static pe.odontocita.negocio.EspecialidadNegocio.exigirAdmin;

import jakarta.persistence.PersistenceException;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import pe.odontocita.dao.HorarioDAO;
import pe.odontocita.dao.OdontologoDAO;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.HorarioOdontologo;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Reloj;
import pe.odontocita.util.Transaccion;

/**
 * RF05: horarios de atención de cada odontólogo.
 * RN02: dos intervalos activos del mismo día no se cruzan.
 * RN12: no se quita un horario si deja citas programadas fuera de la disponibilidad.
 */
public class HorarioNegocio {

    public List<HorarioOdontologo> deOdontologo(int idOdontologo, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        return Transaccion.resultado(em -> new HorarioDAO(em).deOdontologo(idOdontologo));
    }

    public void agregar(int idOdontologo, Formulario f, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Map<String, String> errores = ValidacionAdmin.horario(f);
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
        int dia = Integer.parseInt(f.get("dia"));
        LocalTime inicio = ValidacionAdmin.hora(f.get("inicio"));
        LocalTime fin = ValidacionAdmin.hora(f.get("fin"));
        try {
            Transaccion.ejecutar(em -> {
                Odontologo o = new OdontologoDAO(em).bloquear(idOdontologo);
                if (o == null) {
                    throw new NegocioException("El odontólogo no existe.");
                }
                HorarioDAO dao = new HorarioDAO(em);
                if (dao.seCruza(idOdontologo, dia, inicio, fin, null)) {
                    throw new ValidacionException(Map.of("inicio", "Se cruza con otro horario activo del mismo día."));
                }
                HorarioOdontologo h = new HorarioOdontologo();
                h.setOdontologo(o);
                h.setDiaSemana(dia);
                h.setHoraInicio(inicio);
                h.setHoraFin(fin);
                dao.registrar(h);
            });
        } catch (PersistenceException ex) {
            if (Transaccion.violaRestriccion(ex, "uq_horario_intervalo")) {
                throw new ValidacionException(Map.of("inicio",
                        "Ya hay un horario desactivado que empieza a esa hora ese día. Actívalo en lugar de crear otro."));
            }
            throw ex;
        }
    }

    public void cambiarEstado(int idHorario, boolean activo, UsuarioSesion usuario) {
        exigirAdmin(usuario);
        Transaccion.ejecutar(em -> {
            HorarioDAO dao = new HorarioDAO(em);
            HorarioOdontologo h = dao.buscarPorId(idHorario);
            if (h == null) {
                throw new NegocioException("El horario no existe.");
            }
            int idOdontologo = h.getOdontologo().getId();
            new OdontologoDAO(em).bloquear(idOdontologo);
            if (activo && dao.seCruza(idOdontologo, h.getDiaSemana(), h.getHoraInicio(), h.getHoraFin(), h.getId())) {
                throw new NegocioException("No se puede activar: se cruza con otro horario activo del mismo día.");
            }
            if (!activo) {
                long fuera = citasQueQuedarianFuera(h, dao.deOdontologo(idOdontologo),
                        dao.citasProgramadasDesde(idOdontologo, Reloj.hoy()));
                if (fuera > 0) {
                    throw new NegocioException("No se puede desactivar: " + fuera
                            + " cita(s) programada(s) quedarían fuera del horario. Reprográmalas primero.");
                }
            }
            h.setActivo(activo);
        });
    }

    /**
     * Cuántas citas programadas caen en el horario que se quiere quitar y no las cubre ningún otro horario activo.
     * Sin base de datos: se prueba con JUnit.
     */
    static long citasQueQuedarianFuera(HorarioOdontologo quitar, List<HorarioOdontologo> horarios, List<Cita> citas) {
        long fuera = 0;
        for (Cita c : citas) {
            int dia = c.getFecha().getDayOfWeek().getValue();
            boolean enEsteHorario = dia == quitar.getDiaSemana() && cubre(quitar, c);
            if (!enEsteHorario) {
                continue;
            }
            boolean cubiertaPorOtro = false;
            for (HorarioOdontologo otro : horarios) {
                // Mismo EntityManager: el horario a quitar es el mismo objeto que está en la lista
                if (otro != quitar && otro.isActivo()
                        && otro.getDiaSemana() == dia && cubre(otro, c)) {
                    cubiertaPorOtro = true;
                    break;
                }
            }
            if (!cubiertaPorOtro) {
                fuera++;
            }
        }
        return fuera;
    }

    private static boolean cubre(HorarioOdontologo h, Cita c) {
        return !c.getHoraInicio().isBefore(h.getHoraInicio()) && !c.getHoraFin().isAfter(h.getHoraFin());
    }
}
