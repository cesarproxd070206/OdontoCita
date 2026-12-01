package pe.odontocita.seguridad;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import pe.odontocita.modelo.CodigoRol;

/**
 * Qué rol puede entrar a cada módulo (matriz de la sección 4 de DISENO_TECNICO.md).
 * Aquí se decide el acceso al módulo; lo fino ("solo sus citas") lo revisa la capa de negocio.
 */
public final class Permisos {

    /** Rutas que se abren sin iniciar sesión. */
    private static final List<String> PUBLICAS = List.of("/login", "/webjars/", "/assets/", "/favicon.ico");

    private static final Map<String, Set<CodigoRol>> MODULOS = new LinkedHashMap<>();

    static {
        MODULOS.put("/admin", EnumSet.of(CodigoRol.ADMIN));
        MODULOS.put("/pagos", EnumSet.of(CodigoRol.ADMIN, CodigoRol.RECEPCION));
        MODULOS.put("/reportes", EnumSet.of(CodigoRol.ADMIN, CodigoRol.RECEPCION));
        MODULOS.put("/pacientes", EnumSet.allOf(CodigoRol.class));
        MODULOS.put("/citas", EnumSet.allOf(CodigoRol.class));
        MODULOS.put("/atenciones", EnumSet.allOf(CodigoRol.class));
        MODULOS.put("/planes", EnumSet.allOf(CodigoRol.class));
    }

    private Permisos() {
    }

    public static boolean esPublica(String ruta) {
        return PUBLICAS.stream().anyMatch(p -> p.endsWith("/") ? ruta.startsWith(p) : ruta.equals(p));
    }

    /** Cualquier ruta que no sea de un módulo (inicio, logout, páginas inexistentes) basta con haber iniciado sesión. */
    public static boolean permitido(String ruta, CodigoRol rol) {
        for (Map.Entry<String, Set<CodigoRol>> modulo : MODULOS.entrySet()) {
            if (perteneceA(ruta, modulo.getKey())) {
                return modulo.getValue().contains(rol);
            }
        }
        return true;
    }

    /** "/pagos" y "/pagos/x" son del módulo /pagos; "/pagosX" no. */
    private static boolean perteneceA(String ruta, String modulo) {
        return ruta.equals(modulo) || ruta.startsWith(modulo + "/");
    }
}
