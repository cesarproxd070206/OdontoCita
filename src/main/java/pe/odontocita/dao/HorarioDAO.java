package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.EstadoCita;
import pe.odontocita.modelo.HorarioOdontologo;

public class HorarioDAO {

    private final EntityManager em;

    public HorarioDAO(EntityManager em) {
        this.em = em;
    }

    /** Horarios del odontólogo, ordenados por día y hora. */
    public List<HorarioOdontologo> deOdontologo(int idOdontologo) {
        return em.createQuery("""
                SELECT h FROM HorarioOdontologo h
                WHERE h.odontologo.id = :odontologo
                ORDER BY h.diaSemana, h.horaInicio""", HorarioOdontologo.class)
                .setParameter("odontologo", idOdontologo)
                .getResultList();
    }

    public HorarioOdontologo buscarPorId(int id) {
        return em.find(HorarioOdontologo.class, id);
    }

    public void registrar(HorarioOdontologo horario) {
        em.persist(horario);
    }

    /** ¿Hay otro intervalo ACTIVO del mismo odontólogo y día que se cruce con este? (RN02) */
    public boolean seCruza(int idOdontologo, int dia, LocalTime inicio, LocalTime fin, Integer excluirId) {
        return em.createQuery("""
                SELECT COUNT(h) FROM HorarioOdontologo h
                WHERE h.odontologo.id = :odontologo AND h.diaSemana = :dia AND h.activo = true
                  AND h.horaInicio < :fin AND :inicio < h.horaFin
                  AND (:excluir IS NULL OR h.id <> :excluir)""", Long.class)
                .setParameter("odontologo", idOdontologo)
                .setParameter("dia", dia)
                .setParameter("inicio", inicio)
                .setParameter("fin", fin)
                .setParameter("excluir", excluirId)
                .getSingleResult() > 0;
    }

    /** Citas PROGRAMADAS del odontólogo desde hoy (para no dejarlas fuera de horario, RN12). */
    public List<Cita> citasProgramadasDesde(int idOdontologo, LocalDate desde) {
        return em.createQuery("""
                SELECT c FROM Cita c
                WHERE c.odontologo.id = :odontologo AND c.estado = :programada AND c.fecha >= :desde""", Cita.class)
                .setParameter("odontologo", idOdontologo)
                .setParameter("programada", EstadoCita.PROGRAMADA)
                .setParameter("desde", desde)
                .getResultList();
    }
}
