package com.odontocita.controller;

import com.odontocita.dao.TratamientoDao;
import com.odontocita.model.TratamientoException;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import com.odontocita.security.WebSession;
import com.odontocita.service.TratamientoService;
import com.odontocita.service.TratamientoService.Datos;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

@WebServlet("/tratamientos")
public class TratamientoServlet extends HttpServlet {

    private final TratamientoDao dao;
    private final TratamientoService service;

    public TratamientoServlet() {
        dao = new TratamientoDao();
        service = new TratamientoService(dao);
    }

    TratamientoServlet(TratamientoService service) {
        dao = null;
        this.service = service;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        var user = autorizar(request, response);
        if (user == null) return;
        try {
            switch (param(request, "vista")) {
                case "" -> {
                    String texto = param(request, "q");
                    String estado = param(request, "activo");
                    String numero = param(request, "pagina");
                    int pagina = numero.isEmpty() ? 1 : positivo(numero);
                    request.setAttribute("pagina", service.listar(user, texto, estado.isEmpty() ? null : estado(estado), pagina));
                    request.setAttribute("indicadores", service.indicadores(user));
                    request.setAttribute("q", texto.strip());
                    request.setAttribute("filtro", estado);
                    request.setAttribute("numero", pagina);
                    forward(request, response, "lista");
                }
                case "nuevo" -> formulario(request, response, null, new Datos("", "", ""), true);
                case "editar" -> {
                    var tratamiento = service.consultar(user, positivo(param(request, "id")));
                    formulario(request, response, tratamiento.getId(),
                            new Datos(tratamiento.getNombre(), tratamiento.getDescripcion(), tratamiento.getPrecio().toPlainString()),
                            tratamiento.getActivo());
                }
                default -> response.sendError(404);
            }
        } catch (IllegalArgumentException invalid) {
            response.sendError(400);
        } catch (TratamientoException failure) {
            response.sendError(status(failure), failure.getMessage());
        } catch (RuntimeException unexpected) {
            response.sendError(500, "No se pudo consultar el catálogo.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8);
        var user = autorizar(request, response);
        if (user == null) return;
        if (!WebSession.validCsrf(request)) {
            response.sendError(403);
            return;
        }
        try {
            String accion = param(request, "accion");
            switch (accion) {
                case "registrar", "editar" -> {
                    Integer id = "editar".equals(accion) ? positivo(param(request, "id")) : null;
                    var datos = new Datos(param(request, "nombre"), param(request, "descripcion"), param(request, "precio"));
                    try {
                        service.guardar(user, id, datos);
                    } catch (TratamientoException failure) {
                        if (status(failure) != 422) throw failure;
                        response.setStatus(422);
                        String campo = switch (failure.motivo()) {
                            case NOMBRE_INVALIDO, NOMBRE_DUPLICADO, NOMBRE_HISTORICO -> "errorNombre";
                            case DESCRIPCION_INVALIDA -> "errorDescripcion";
                            case PRECIO_INVALIDO -> "errorPrecio";
                            default -> throw failure;
                        };
                        request.setAttribute(campo, failure.getMessage());
                        formulario(request, response, id, datos, id == null || service.consultar(user, id).getActivo());
                        return;
                    }
                }
                case "estado" -> service.cambiarEstado(user, positivo(param(request, "id")), estado(param(request, "activo")));
                default -> throw new IllegalArgumentException();
            }
            response.sendRedirect(request.getContextPath() + "/tratamientos", 303);
        } catch (IllegalArgumentException invalid) {
            response.sendError(400);
        } catch (TratamientoException failure) {
            response.sendError(status(failure), failure.getMessage());
        } catch (RuntimeException unexpected) {
            response.sendError(500, "No se pudo guardar el tratamiento.");
        }
    }

    private static AuthenticatedUser autorizar(HttpServletRequest request, HttpServletResponse response) throws IOException {
        var user = WebSession.current(request);
        if (user == null) {
            response.sendError(401);
            return null;
        }
        if (user.role() != Role.ADMIN) {
            response.sendError(403);
            return null;
        }
        request.setAttribute("csrfToken", WebSession.csrfToken(request.getSession(false)));
        return user;
    }

    private static int status(TratamientoException failure) {
        return switch (failure.motivo()) {
            case NO_AUTORIZADO -> 403;
            case NO_ENCONTRADO -> 404;
            default -> 422;
        };
    }

    private static String param(HttpServletRequest request, String nombre) {
        String[] valores = request.getParameterValues(nombre);
        if (valores == null) return "";
        if (valores.length != 1) throw new IllegalArgumentException();
        return valores[0];
    }

    private static int positivo(String valor) {
        int numero = Integer.parseInt(valor);
        if (numero < 1) throw new IllegalArgumentException();
        return numero;
    }

    private static boolean estado(String valor) {
        return switch (valor) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException();
        };
    }

    private static void formulario(HttpServletRequest request, HttpServletResponse response, Integer id, Datos datos, boolean activo)
            throws ServletException, IOException {
        request.setAttribute("id", id);
        request.setAttribute("datos", datos);
        request.setAttribute("tratamientoActivo", activo);
        forward(request, response, "formulario");
    }

    private static void forward(HttpServletRequest request, HttpServletResponse response, String vista)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/tratamientos/" + vista + ".jsp").forward(request, response);
    }

    @Override
    public void destroy() {
        if (dao != null) dao.close();
    }
}
