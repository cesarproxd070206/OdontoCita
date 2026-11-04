package com.odontocita.config;

import com.odontocita.model.Rol;
import com.odontocita.model.Usuario;
import com.odontocita.model.Especialidad;
import com.odontocita.model.Odontologo;
import com.odontocita.model.HorarioOdontologo;
import com.odontocita.model.Paciente;
import com.odontocita.model.Cita;
import com.odontocita.model.Tratamiento;
import com.odontocita.model.Atencion;
import com.odontocita.model.DetalleAtencion;
import com.odontocita.model.Pago;
import jakarta.persistence.metamodel.EntityType;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.hibernate.FlushMode;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JpaMappingIT {

    @Test
    void validatesMappingsAndReadsPa1Data() {
        try (var factory = PersistenceConfig.createEntityManagerFactory();
                var entityManager = factory.createEntityManager()) {
            var entities = factory.getMetamodel().getEntities().stream()
                    .map(EntityType::getJavaType)
                    .collect(Collectors.toSet());
            assertEquals(Set.of(Rol.class, Usuario.class, Especialidad.class, Odontologo.class, HorarioOdontologo.class, Paciente.class,
                    Cita.class, Tratamiento.class, Atencion.class, DetalleAtencion.class, Pago.class), entities);

            var session = entityManager.unwrap(Session.class);
            session.setDefaultReadOnly(true);
            session.setHibernateFlushMode(FlushMode.MANUAL);
            var statistics = factory.unwrap(SessionFactory.class).getStatistics();
            statistics.setStatisticsEnabled(true);

            var dnis = entityManager.createQuery("from Paciente p where p.id between 1 and 6", Paciente.class)
                    .getResultList().stream().map(Paciente::getDni).collect(Collectors.toSet());
            var citas = entityManager.createQuery("""
                    select c from Cita c
                    join fetch c.paciente
                    join fetch c.odontologo
                    where c.id between 1 and 6
                    """, Cita.class).getResultList();
            assertEquals(Set.of("70000001", "70000002", "70000003", "70000004", "70000005", "70000006"),
                    dnis, "DNI de los pacientes originales del PA1");
            assertEquals(6, citas.size());
            var usuarios = entityManager.createQuery("from Usuario u where u.id between 1 and 4", Usuario.class)
                    .getResultList().stream().map(Usuario::getUsername).collect(Collectors.toSet());
            assertEquals(Set.of("admin", "recepcion", "dra.torres", "dr.salazar"), usuarios);
            assertEquals(11, entityManager.createQuery(
                    "from HorarioOdontologo h where h.id between 1 and 11", HorarioOdontologo.class)
                    .getResultList().size());

            var copPorDni = citas.stream().collect(Collectors.toMap(
                    cita -> cita.getPaciente().getDni(), cita -> cita.getOdontologo().getCop()));
            assertEquals(Map.of(
                    "70000001", "COP-00001", "70000002", "COP-00001",
                    "70000003", "COP-00002", "70000004", "COP-00001",
                    "70000005", "COP-00002", "70000006", "COP-00001"), copPorDni);

            var precios = entityManager.createQuery(
                    "select t.precio from Tratamiento t where t.id between 1 and 6 order by t.id",
                    BigDecimal.class).getResultList();
            assertEquals(java.util.List.of(new BigDecimal("40.00"), new BigDecimal("80.00"),
                    new BigDecimal("120.00"), new BigDecimal("25.00"), new BigDecimal("100.00"),
                    new BigDecimal("35.00")), precios);

            assertEquals(0L, statistics.getEntityInsertCount());
            assertEquals(0L, statistics.getEntityUpdateCount());
            assertEquals(0L, statistics.getEntityDeleteCount());
        }
    }
}
