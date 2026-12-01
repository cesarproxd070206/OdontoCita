package pe.odontocita.negocio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import pe.odontocita.dao.CitaDAO;
import pe.odontocita.dao.CobroPorMetodo;
import pe.odontocita.dao.IngresoTratamiento;
import pe.odontocita.dao.OdontologoDAO;
import pe.odontocita.dao.ReporteDAO;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.MetodoPago;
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
            return new Ingresos(dao.ingresosPorTratamiento(desde, hasta), dao.cobrosPorMetodo(desde, hasta),
                    dao.cuotasPorMetodo(desde, hasta));
        });
        return IngresosPdf.generar(mes, conCuotas(datos.tratamientos(), datos.cuotas()), sumar(datos.metodos(), datos.cuotas()));
    }

    private record Ingresos(List<IngresoTratamiento> tratamientos, List<CobroPorMetodo> metodos, List<CobroPorMetodo> cuotas) {
    }

    /** Nombre de la fila que reúne las cuotas de planes en el reporte por tratamiento. */
    static final String FILA_CUOTAS = "Cuotas de planes de tratamiento";

    /**
     * Las cuotas cobradas entran como una fila más ("Cuotas de planes de tratamiento"). Las atenciones cubiertas
     * por un plan no tienen pago, así que no se cuentan dos veces. Se ordena otra vez de mayor a menor monto.
     */
    static List<IngresoTratamiento> conCuotas(List<IngresoTratamiento> tratamientos, List<CobroPorMetodo> cuotas) {
        long cantidad = 0;
        BigDecimal monto = BigDecimal.ZERO;
        for (CobroPorMetodo c : cuotas) {
            cantidad += c.cobros();
            monto = monto.add(c.monto());
        }
        List<IngresoTratamiento> filas = new ArrayList<>(tratamientos);
        if (cantidad > 0) {
            filas.add(new IngresoTratamiento(FILA_CUOTAS, cantidad, monto));
            filas.sort(Comparator.comparing(IngresoTratamiento::monto).reversed());
        }
        return filas;
    }

    /** Cobros de atenciones más cuotas, sumados por medio de pago. */
    static List<CobroPorMetodo> sumar(List<CobroPorMetodo> cobros, List<CobroPorMetodo> cuotas) {
        Map<MetodoPago, CobroPorMetodo> porMetodo = new EnumMap<>(MetodoPago.class);
        List<CobroPorMetodo> todos = new ArrayList<>(cobros);
        todos.addAll(cuotas);
        for (CobroPorMetodo c : todos) {
            porMetodo.merge(c.metodo(), c, (a, b) -> new CobroPorMetodo(a.metodo(), a.cobros() + b.cobros(), a.monto().add(b.monto())));
        }
        return new ArrayList<>(porMetodo.values());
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
