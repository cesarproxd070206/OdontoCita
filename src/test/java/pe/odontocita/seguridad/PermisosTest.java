package pe.odontocita.seguridad;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pe.odontocita.modelo.CodigoRol.ADMIN;
import static pe.odontocita.modelo.CodigoRol.ODONTOLOGO;
import static pe.odontocita.modelo.CodigoRol.RECEPCION;

import org.junit.jupiter.api.Test;

/** Matriz de permisos de la sección 4 de DISENO_TECNICO.md (prueba T07, parte de roles). */
class PermisosTest {

    @Test
    void soloElLoginYLosArchivosEstaticosSonPublicos() {
        assertTrue(Permisos.esPublica("/login"));
        assertTrue(Permisos.esPublica("/webjars/bootstrap/5.3.8/css/bootstrap.min.css"));
        assertTrue(Permisos.esPublica("/assets/css/odontocita.css"));
        assertFalse(Permisos.esPublica("/inicio"));
        assertFalse(Permisos.esPublica("/loginfalso"));
        assertFalse(Permisos.esPublica("/admin/usuarios"));
    }

    @Test
    void administracionEsSoloDelAdministrador() {
        assertTrue(Permisos.permitido("/admin/usuarios", ADMIN));
        assertFalse(Permisos.permitido("/admin/usuarios", RECEPCION));
        assertFalse(Permisos.permitido("/admin/tratamientos", ODONTOLOGO));
    }

    @Test
    void elOdontologoNoEntraACobrosNiReportes() {
        assertTrue(Permisos.permitido("/pagos", RECEPCION));
        assertTrue(Permisos.permitido("/reportes", ADMIN));
        assertFalse(Permisos.permitido("/pagos", ODONTOLOGO));
        assertFalse(Permisos.permitido("/reportes/ingresos", ODONTOLOGO));
    }

    @Test
    void losModulosDelProcesoSonDeTodos() {
        for (var rol : new pe.odontocita.modelo.CodigoRol[] {ADMIN, RECEPCION, ODONTOLOGO}) {
            assertTrue(Permisos.permitido("/pacientes", rol));
            assertTrue(Permisos.permitido("/citas", rol));
            assertTrue(Permisos.permitido("/atenciones", rol));
            assertTrue(Permisos.permitido("/inicio", rol));
        }
    }

    @Test
    void unNombreParecidoNoEsElMismoModulo() {
        // "/pagosX" no es el módulo de pagos; tampoco debe heredar sus reglas
        assertTrue(Permisos.permitido("/pagosX", ODONTOLOGO));
        assertFalse(Permisos.permitido("/pagos/cobrar", ODONTOLOGO));
    }
}
