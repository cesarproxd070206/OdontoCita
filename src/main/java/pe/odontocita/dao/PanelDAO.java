package pe.odontocita.dao;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import pe.odontocita.modelo.EstadoCita;
import pe.odontocita.modelo.EstadoPago;
import pe.odontocita.util.JPA;

/** Cifras del panel de inicio. */
public class PanelDAO {

    public long pacientesActivos() {
        try (EntityManager em = JPA.em()) {
            return em.createQuery("SELECT COUNT(p) FROM Paciente p WHERE p.activo = true", Long.class)
                    .getSingleResult();
        }
    }

    public long citasProgramadas(LocalDate fecha) {
        try (EntityManager em = JPA.em()) {
            return em.createQuery("SELECT COUNT(c) FROM Cita c WHERE c.fecha = :fecha AND c.estado = :estado", Long.class)
                    .setParameter("fecha", fecha)
                    .setParameter("estado", EstadoCita.PROGRAMADA)
                    .getSingleResult();
        }
    }

    public long atencionesPorCobrar() {
        try (EntityManager em = JPA.em()) {
            return em.createQuery("SELECT COUNT(a) FROM Atencion a WHERE a.estadoPago = :estado", Long.class)
                    .setParameter("estado", EstadoPago.PENDIENTE)
                    .getSingleResult();
        }
    }
}
