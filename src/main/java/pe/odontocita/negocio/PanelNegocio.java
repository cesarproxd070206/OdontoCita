package pe.odontocita.negocio;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;
import pe.odontocita.dao.PanelDAO;
import pe.odontocita.modelo.EstadoCita;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Reloj;
import pe.odontocita.util.Transaccion;

/**
 * RF02: lo que muestra el panel de inicio según el rol. El odontólogo ve solo lo suyo;
 * admin y recepción ven todo el consultorio; los ingresos del mes, solo el admin.
 */
public class PanelNegocio {

    /** Cada dato con el nombre que usa inicio.jsp. Todo sale en una sola conexión a la base. */
    public Map<String, Object> datos(UsuarioSesion usuario) {
        LocalDate hoy = Reloj.hoy();
        Integer idOdontologo = usuario.isOdontologo() ? usuario.getIdOdontologo() : null;
        return Transaccion.resultado(em -> {
            PanelDAO panel = new PanelDAO(em);
            Map<String, Object> datos = new HashMap<>();
            datos.put("programadasHoy", panel.contarCitas(hoy, EstadoCita.PROGRAMADA, idOdontologo));
            datos.put("atendidasHoy", panel.contarCitas(hoy, EstadoCita.ATENDIDA, idOdontologo));
            datos.put("citasHoy", panel.citasDelDia(hoy, idOdontologo));
            if (!usuario.isOdontologo()) {
                datos.put("pacientes", panel.pacientesActivos());
                datos.put("porCobrar", panel.atencionesPorCobrar());
            }
            if (usuario.isAdmin()) {
                datos.put("ingresosMes", panel.ingresosDelMes(YearMonth.from(hoy)));
            }
            return datos;
        });
    }
}
