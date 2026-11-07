package com.odontocita.dao;

import com.odontocita.model.AtencionData.Clinica;
import com.odontocita.model.AtencionData.Linea;
import com.odontocita.model.AtencionData.Programacion;
import com.odontocita.model.AtencionData.Registro;
import com.odontocita.model.TratamientoException;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.service.AtencionService;
import com.odontocita.service.TratamientoService;
import com.odontocita.service.TratamientoService.Datos;
import jakarta.persistence.Persistence;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static com.odontocita.model.TratamientoException.Motivo.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "ODONTOCITA_TRATAMIENTOS_IT", matches = "true")
class TratamientoPersistenceIT {

    private static final String SCHEMA = "odontocita_tratamientos_it";
    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1, "fixture", Role.ADMIN);
    private static final AuthenticatedUser ODONTOLOGO = new AuthenticatedUser(3, "fixture", Role.ODONTOLOGO);

    @Test
    void managesCatalogWithoutRewritingClinicalHistory() {
        try (var factory = Persistence.createEntityManagerFactory("odontocita", Map.of(
                "jakarta.persistence.jdbc.url", "jdbc:mariadb://127.0.0.1:13307/" + SCHEMA,
                "jakarta.persistence.jdbc.user", Objects.requireNonNull(System.getenv("ODONTOCITA_TRATAMIENTOS_IT_USER")),
                "jakarta.persistence.jdbc.password", Objects.requireNonNullElse(System.getenv("ODONTOCITA_TRATAMIENTOS_IT_PASSWORD"), ""),
                "hibernate.hbm2ddl.auto", "validate"))) {
            try (var em = factory.createEntityManager()) {
                assertEquals(SCHEMA, em.createNativeQuery("select database()").getSingleResult());
                assertEquals(0L, em.createQuery("select count(a) from Atencion a", Long.class).getSingleResult());
                assertEquals(6L, em.createQuery("select count(t) from Tratamiento t", Long.class).getSingleResult());
            }

            var catalogo = new TratamientoService(new TratamientoDao(() -> factory));
            var atenciones = new AtencionService(new AtencionDao(() -> factory));
            int id = catalogo.guardar(ADMIN, null, new Datos("Control IT", "Seguimiento 100%", "25.50"));
            assertEquals(id, catalogo.listar(ADMIN, "100%", true, 1).tratamientos().getFirst().getId());
            assertTrue(catalogo.listar(ADMIN, "100_", null, 1).tratamientos().isEmpty());
            assertEquals(NOMBRE_DUPLICADO, assertThrows(TratamientoException.class,
                    () -> catalogo.guardar(ADMIN, null, new Datos("control it", "", "30.00"))).motivo());

            String nombre = "Control clínico IT";
            catalogo.guardar(ADMIN, id, new Datos(nombre, "Seguimiento", "25.50"));
            catalogo.cambiarEstado(ADMIN, id, false);
            assertEquals(id, catalogo.listar(ADMIN, nombre, false, 1).tratamientos().getFirst().getId());
            assertFalse(atenciones.tratamientosActivos(ODONTOLOGO).stream().anyMatch(t -> t.id() == id));
            catalogo.cambiarEstado(ADMIN, id, true);

            var cita = atenciones.citasElegibles(ODONTOLOGO, 0, 20).stream()
                    .filter(c -> c.id() == 1).findFirst().orElseThrow();
            int atencion = atenciones.registrar(ODONTOLOGO, new Registro(cita.id(),
                    new Programacion(cita.fecha(), cita.inicio(), cita.fin()), null, List.of(new Linea(id, 2))));

            assertEquals(NOMBRE_HISTORICO, assertThrows(TratamientoException.class,
                    () -> catalogo.guardar(ADMIN, id, new Datos("Otro nombre", "", "30.00"))).motivo());
            catalogo.guardar(ADMIN, id, new Datos(nombre, "Nueva descripción", "30.00"));
            assertEquals(new BigDecimal("30.00"), catalogo.consultar(ADMIN, id).getPrecio());
            catalogo.cambiarEstado(ADMIN, id, false);
            var ficha = assertInstanceOf(Clinica.class, atenciones.consultar(ADMIN, atencion).orElseThrow());
            assertEquals(nombre, ficha.detalles().getFirst().tratamiento());
            assertEquals(new BigDecimal("25.50"), ficha.detalles().getFirst().precioUnitario());
            assertEquals(new BigDecimal("51.00"), ficha.resumen().total());
        }
    }
}
