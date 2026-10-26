package pe.odontocita.negocio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import pe.odontocita.dao.CitaDAO;
import pe.odontocita.dao.CobroPorMetodo;
import pe.odontocita.dao.IngresoTratamiento;
import pe.odontocita.dao.OdontologoDAO;
import pe.odontocita.dao.ReporteDAO;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.Odontologo;
import pe.odontocita.reporte.AgendaPdf;
import pe.odontocita.reporte.IngresosPdf;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Transaccion;

/**
 * RF14–RF15: reportes en PDF.
 * Permisos (sección 4 del diseño): la agenda del día, admin y recepción; los ingresos del mes, solo el admin.
 * El odontólogo no entra al módulo (lo impide FiltroAcceso); aquí se vuelve a revisar por si acaso.
 */
public class ReporteNegocio {

    /** Todos los odontólogos, también los desactivados (para sacar la agenda de un día pasado). */
    public List<Odontologo> odontologos(UsuarioSesion usuario) {
        exigirAgenda(usuario);
        return Transaccion.resultado(em -> new OdontologoDAO(em).listar());
    }

    /** RF14: la agenda de un día, de todos los odontólogos o de uno. */
    public byte[] agenda(LocalDate fecha, Integer idOdontologo, UsuarioSesion usuario) {
        exigirAgenda(usuario);
        // Primero los datos (y se suelta la conexión); luego se arma el PDF
        List<Cita> citas = Transaccion.resultado(em -> new CitaDAO(em).agenda(fecha, idOdontologo));
        String filtro = "Todos los odontólogos";
        if (idOdontologo != null) {
            Odontologo o = Transaccion.resultado(em -> new OdontologoDAO(em).buscarPorId(idOdontologo));
            if (o == null) {
                throw new NegocioException("El odontólogo no existe.");
            }
            filtro = o.getNombreCompleto();
        }
        return AgendaPdf.generar(fecha, citas, filtro);
    }

    /** RF15: ingresos del mes por tratamiento y por medio de pago (solo admin). */
    public byte[] ingresos(YearMonth mes, UsuarioSesion usuario) {
        if (!puedeVerIngresos(usuario)) {
            throw new AccesoDenegadoException();
        }
        LocalDateTime desde = mes.atDay(1).atStartOfDay();
        LocalDateTime hasta = mes.plusMonths(1).atDay(1).atStartOfDay();
        // Las dos consultas en la misma transacción: los totales por tratamiento y por medio salen de la misma lectura
        Ingresos datos = Transaccion.resultado(em -> {
            ReporteDAO dao = new ReporteDAO(em);
            return new Ingresos(dao.ingresosPorTratamiento(desde, hasta), dao.cobrosPorMetodo(desde, hasta));
        });
        return IngresosPdf.generar(mes, datos.tratamientos(), datos.metodos());
    }

    private record Ingresos(List<IngresoTratamiento> tratamientos, List<CobroPorMetodo> metodos) {
    }

    public boolean puedeVerIngresos(UsuarioSesion usuario) {
        return usuario.isAdmin();
    }

    private void exigirAgenda(UsuarioSesion usuario) {
        if (!usuario.isAdmin() && !usuario.isRecepcion()) {
            throw new AccesoDenegadoException();
        }
    }
}
