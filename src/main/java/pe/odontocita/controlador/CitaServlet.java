package pe.odontocita.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import pe.odontocita.modelo.Cita;
import pe.odontocita.modelo.HorarioOdontologo;
import pe.odontocita.negocio.AccesoDenegadoException;
import pe.odontocita.negocio.CitaNegocio;
import pe.odontocita.negocio.Formulario;
import pe.odontocita.negocio.NegocioException;
import pe.odontocita.negocio.PacienteNegocio;
import pe.odontocita.negocio.ReglasCita;
import pe.odontocita.negocio.ValidacionException;
import pe.odontocita.seguridad.UsuarioSesion;
import pe.odontocita.util.Reloj;

/**
 * RF08–RF10: agenda de citas.
 *   GET  agenda (por defecto, ?fecha=&odontologo=) · nueva · reprogramar · cancelar (pide el motivo)
 *   POST guardar (nueva o reprogramada) · cancelar · inasistencia
 */
@WebServlet("/citas")
public class CitaServlet extends ServletBase {

    private final CitaNegocio negocio = new CitaNegocio();
    private final PacienteNegocio pacientes = new PacienteNegocio();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UsuarioSesion usuario = usuario(request);
        try {
            switch (accion(request, "agenda")) {
                case "nueva":
                    exigirRecepcion(usuario);
                    formulario(request, response, nueva(request), null);
                    break;
                case "reprogramar":
                    exigirRecepcion(usuario);
                    Cita aReprogramar = negocio.obtener(entero(request, "id"), usuario);
                    if (!aReprogramar.isProgramada()) {
                        throw new NegocioException("Solo se reprograma una cita programada.");
                    }
                    formulario(request, response, deCita(aReprogramar), aReprogramar);
                    break;
                case "cancelar":
                    exigirRecepcion(usuario);
                    Cita aCancelar = negocio.obtener(entero(request, "id"), usuario);
                    if (!aCancelar.puedeCancelar(Reloj.ahora())) {
                        throw new NegocioException("Esta cita ya no se puede cancelar: solo una programada que todavía no empieza.");
                    }
                    paginaCancelar(request, response, aCancelar, new Formulario());
                    break;
                default:
                    agenda(request, response, usuario);
            }
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (NegocioException e) {
            error(request, e.getMessage());
            ir(request, response, "/citas");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UsuarioSesion usuario = usuario(request);
        Formulario f = Formulario.desde(request.getParameterMap());
        try {
            switch (accion(request, "")) {
                case "guardar":
                    try {
                        Cita cita = f.isNuevo()
                                ? negocio.agendar(f, usuario)
                                : negocio.reprogramar(Integer.parseInt(f.get("id")), f, usuario);
                        exito(request, (f.isNuevo() ? "Cita agendada" : "Cita reprogramada") + " para el "
                                + cita.getFechaTexto() + " a las " + cita.getHoraInicio() + ".");
                        ir(request, response, agendaDe(cita.getFecha()));
                    } catch (ValidacionException e) {
                        request.setAttribute("errores", e.getErrores());
                        Cita original = f.isNuevo() ? null : negocio.obtener(Integer.parseInt(f.get("id")), usuario);
                        formulario(request, response, f, original);
                    }
                    break;
                case "disponibilidad":
                    // No guarda nada: vuelve a mostrar el formulario con lo escrito y el horario del día elegido.
                    // Es POST para que el DNI y el motivo no queden en la URL ni en el historial.
                    exigirRecepcion(usuario);
                    formulario(request, response, f, f.isNuevo() ? null : negocio.obtener(Integer.parseInt(f.get("id")), usuario));
                    break;
                case "cancelar":
                    int id = entero(request, "id");
                    try {
                        Cita cancelada = negocio.cancelar(id, f.get("motivo"), usuario);
                        exito(request, "Cita cancelada.");
                        ir(request, response, agendaDe(cancelada.getFecha()));
                    } catch (ValidacionException e) {
                        request.setAttribute("errores", e.getErrores());
                        paginaCancelar(request, response, negocio.obtener(id, usuario), f);
                    }
                    break;
                case "inasistencia":
                    Cita noAsistio = negocio.marcarInasistencia(entero(request, "id"), usuario);
                    exito(request, "Se marcó la inasistencia en la cita de las " + noAsistio.getHorasTexto() + ".");
                    ir(request, response, agendaDe(noAsistio.getFecha()));
                    break;
                default:
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            }
        } catch (AccesoDenegadoException e) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (NegocioException e) {
            error(request, e.getMessage());
            // Se vuelve a la agenda del día que se estaba mirando (solo si es una fecha válida)
            LocalDate volver = ReglasCita.fecha(f.get("volver"));
            ir(request, response, volver == null ? "/citas" : agendaDe(volver));
        }
    }

    private void agenda(HttpServletRequest request, HttpServletResponse response, UsuarioSesion usuario)
            throws ServletException, IOException {
        LocalDate fecha = ReglasCita.fecha(valor(request, "fecha"));
        if (fecha == null) {
            fecha = Reloj.hoy();  // sin fecha, o con una mal escrita: hoy
        }
        Integer idOdontologo = usuario.isOdontologo() ? usuario.getIdOdontologo() : enteroOpcional(request, "odontologo");
        List<Cita> citas = negocio.agenda(fecha, idOdontologo, usuario);

        request.setAttribute("fecha", fecha);
        request.setAttribute("fechaTexto", Reloj.fechaLarga(fecha));
        request.setAttribute("esHoy", fecha.equals(Reloj.hoy()));
        request.setAttribute("citas", citas);
        request.setAttribute("programadas", citas.stream().filter(Cita::isProgramada).count());
        request.setAttribute("ahora", Reloj.ahora());
        request.setAttribute("idOdontologo", idOdontologo);
        request.setAttribute("puedeEditar", negocio.puedeEditar(usuario));
        if (!usuario.isOdontologo()) {
            request.setAttribute("odontologos", negocio.odontologos());
        }
        if (idOdontologo != null) {
            request.setAttribute("horarioDia", ReglasCita.horarioTexto(negocio.horarioDelDia(idOdontologo, fecha)));
        }
        mostrar(request, response, "cita/agenda.jsp");
    }

    /** Formulario de nueva cita (cita == null) o de reprogramación, con la disponibilidad del día al costado. */
    private void formulario(HttpServletRequest request, HttpServletResponse response, Formulario f, Cita cita)
            throws ServletException, IOException {
        UsuarioSesion usuario = usuario(request);
        Integer idOdontologo = cita != null ? cita.getOdontologo().getId() : enteroOpcional(f.get("odontologo"));
        LocalDate fecha = ReglasCita.fecha(f.get("fecha"));
        if (cita == null) {
            request.setAttribute("pacientes", negocio.pacientes(usuario));
            request.setAttribute("odontologos", negocio.odontologos());
        }
        if (idOdontologo != null && fecha != null) {
            List<HorarioOdontologo> horario = negocio.horarioDelDia(idOdontologo, fecha);
            request.setAttribute("horarioDia", ReglasCita.horarioTexto(horario));
            request.setAttribute("ocupadas", negocio.ocupadas(idOdontologo, fecha));
            request.setAttribute("fechaElegida", Reloj.fechaLarga(fecha));
        }
        LocalDate hoy = Reloj.hoy();
        request.setAttribute("f", f);
        request.setAttribute("cita", cita);
        request.setAttribute("duraciones", ReglasCita.DURACIONES);
        request.setAttribute("hoyIso", hoy.toString());
        request.setAttribute("maxIso", hoy.plusDays(ReglasCita.DIAS_ADELANTE).toString());
        mostrar(request, response, "cita/form.jsp");
    }

    private void paginaCancelar(HttpServletRequest request, HttpServletResponse response, Cita cita, Formulario f)
            throws ServletException, IOException {
        request.setAttribute("cita", cita);
        request.setAttribute("f", f);
        mostrar(request, response, "cita/cancelar.jsp");
    }

    /**
     * Nueva cita: puede venir con la fecha y el odontólogo ya elegidos (desde la agenda)
     * o con el paciente (desde su ficha: ?paciente=ID, así el DNI no va en la URL).
     */
    private Formulario nueva(HttpServletRequest request) {
        Formulario f = new Formulario();
        f.poner("odontologo", request.getParameter("odontologo"));
        f.poner("fecha", request.getParameter("fecha"));
        Integer idPaciente = enteroOpcional(request, "paciente");
        if (idPaciente != null) {
            f.poner("dni", pacientes.obtener(idPaciente, usuario(request)).getDni());
        }
        if (f.get("fecha").isEmpty()) {
            f.poner("fecha", Reloj.hoy().toString());
        }
        if (f.get("duracion").isEmpty()) {
            f.poner("duracion", "30");
        }
        return f;
    }

    private static Formulario deCita(Cita c) {
        return new Formulario()
                .poner("id", c.getId().toString())
                .poner("fecha", c.getFecha().toString())
                .poner("inicio", c.getHoraInicio().toString())
                .poner("duracion", String.valueOf(c.getDuracion()))
                .poner("motivo", c.getMotivo());
    }

    private void exigirRecepcion(UsuarioSesion usuario) {
        if (!negocio.puedeEditar(usuario)) {
            throw new AccesoDenegadoException();
        }
    }

    private static String agendaDe(LocalDate fecha) {
        return "/citas?fecha=" + fecha;
    }

    private static String valor(HttpServletRequest request, String parametro) {
        String valor = request.getParameter(parametro);
        return valor == null ? "" : valor.trim();
    }

    /** El parámetro como número, o null si no vino o no es un número (filtro "todos"). */
    private static Integer enteroOpcional(HttpServletRequest request, String parametro) {
        return enteroOpcional(valor(request, parametro));
    }

    private static Integer enteroOpcional(String texto) {
        try {
            return Integer.valueOf(texto);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
