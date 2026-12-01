package pe.odontocita.negocio;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pe.odontocita.modelo.CodigoRol;
import pe.odontocita.modelo.Rol;
import pe.odontocita.modelo.Usuario;

class AutenticacionNegocioTest {

    private Usuario cuenta(CodigoRol codigo, boolean activo) {
        Rol rol = new Rol();
        rol.setCodigo(codigo);
        Usuario usuario = new Usuario();
        usuario.setRol(rol);
        usuario.setActivo(activo);
        return usuario;
    }

    @ParameterizedTest
    @EnumSource(CodigoRol.class)
    void cuentaActivaConservaSuAcceso(CodigoRol rol) {
        assertTrue(AutenticacionNegocio.cuentaHabilitada(cuenta(rol, true), rol));
    }

    @ParameterizedTest
    @EnumSource(CodigoRol.class)
    void cuentaDesactivadaPierdeSuAcceso(CodigoRol rol) {
        assertFalse(AutenticacionNegocio.cuentaHabilitada(cuenta(rol, false), rol));
    }

    @Test
    void cambioDeRolNoConservaPermisosAnteriores() {
        assertFalse(AutenticacionNegocio.cuentaHabilitada(cuenta(CodigoRol.RECEPCION, true), CodigoRol.ADMIN));
    }

    @Test
    void cuentaEliminadaNoConservaAcceso() {
        assertFalse(AutenticacionNegocio.cuentaHabilitada(null, CodigoRol.ADMIN));
    }
}
