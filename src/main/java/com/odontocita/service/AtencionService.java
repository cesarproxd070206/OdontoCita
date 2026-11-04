package com.odontocita.service;

import com.odontocita.dao.AtencionDao;
import com.odontocita.model.AtencionData.*;
import com.odontocita.model.AtencionException;
import static com.odontocita.model.AtencionException.Motivo.*;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

public final class AtencionService {

    private static final BigDecimal MAXIMO = new BigDecimal("99999999.99");
    private final AtencionDao dao;

    public AtencionService(AtencionDao dao) {
        this.dao = dao;
    }

    public List<Resumen> listar(AuthenticatedUser usuario, int offset, int limite) {
        Integer propietario = alcance(usuario);
        validarPagina(offset, limite);
        return dao.listar(propietario, offset, limite);
    }

    public Optional<Ficha> consultar(AuthenticatedUser usuario, int id) {
        Integer propietario = alcance(usuario);
        return dao.consultar(id, propietario, usuario.role() != Role.RECEPCION);
    }

    public List<CitaElegible> citasElegibles(AuthenticatedUser usuario, int offset, int limite) {
        int propietario = profesional(usuario);
        validarPagina(offset, limite);
        return dao.citasElegibles(propietario, offset, limite);
    }

    public List<OpcionTratamiento> tratamientosActivos(AuthenticatedUser usuario) {
        profesional(usuario);
        return dao.tratamientosActivos();
    }

    public int registrar(AuthenticatedUser usuario, Registro registro) {
        int propietario = profesional(usuario);
        if (registro == null || registro.citaId() <= 0) {
            throw new AtencionException(CITA_INEXISTENTE);
        }
        if (registro.programacion() == null) {
            throw new AtencionException(PROGRAMACION_CAMBIADA);
        }
        String observaciones = registro.observaciones();
        if (observaciones != null && observaciones.codePointCount(0, observaciones.length()) > 500) {
            throw new AtencionException(OBSERVACIONES_LARGAS);
        }
        if (registro.lineas() == null || registro.lineas().isEmpty()) {
            throw new AtencionException(TRATAMIENTOS_REQUERIDOS);
        }
        var lineas = new java.util.ArrayList<>(registro.lineas());
        var tratamientos = new HashSet<Integer>();
        for (var linea : lineas) {
            if (linea == null || linea.cantidad() <= 0) {
                throw new AtencionException(CANTIDAD_INVALIDA);
            }
            if (linea.tratamientoId() <= 0) {
                throw new AtencionException(TRATAMIENTO_NO_DISPONIBLE);
            }
            if (!tratamientos.add(linea.tratamientoId())) {
                throw new AtencionException(TRATAMIENTO_REPETIDO);
            }
        }
        var entrada = new Registro(registro.citaId(), registro.programacion(), observaciones, List.copyOf(lineas));
        return dao.registrar(propietario, entrada, precios -> calcularTotal(entrada.lineas(), precios));
    }

    private static BigDecimal calcularTotal(List<Linea> lineas, List<BigDecimal> precios) {
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        for (int i = 0; i < lineas.size(); i++) {
            BigDecimal precio = precios.get(i);
            if (precio == null || precio.signum() < 0 || precio.compareTo(MAXIMO) > 0) {
                throw new AtencionException(IMPORTE_INVALIDO);
            }
            try {
                precio = precio.setScale(2, RoundingMode.UNNECESSARY);
            } catch (ArithmeticException ex) {
                throw new AtencionException(IMPORTE_INVALIDO);
            }
            total = total.add(precio.multiply(BigDecimal.valueOf(lineas.get(i).cantidad())));
            if (total.compareTo(MAXIMO) > 0) {
                throw new AtencionException(IMPORTE_INVALIDO);
            }
        }
        return total;
    }

    private static Integer alcance(AuthenticatedUser usuario) {
        if (usuario == null || usuario.role() == null || usuario.id() <= 0) {
            throw new AtencionException(NO_AUTORIZADO);
        }
        return usuario.role() == Role.ODONTOLOGO ? usuario.id() : null;
    }

    private static int profesional(AuthenticatedUser usuario) {
        Integer propietario = alcance(usuario);
        if (propietario == null) {
            throw new AtencionException(NO_AUTORIZADO);
        }
        return propietario;
    }

    private static void validarPagina(int offset, int limite) {
        if (offset < 0 || limite < 1 || limite > 100) {
            throw new IllegalArgumentException("La página solicitada no es válida.");
        }
    }
}

