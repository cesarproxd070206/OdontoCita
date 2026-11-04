package com.odontocita.service;

import com.odontocita.dao.OdontologoDao;
import com.odontocita.model.OdontologoData.*;
import com.odontocita.model.OdontologoException;
import static com.odontocita.model.OdontologoException.Motivo.*;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import java.util.List;
import java.util.Optional;

public final class OdontologoService {

    private static final int PAGE_SIZE = 20;
    private final OdontologoDao dao;

    public OdontologoService(OdontologoDao dao) {
        this.dao = dao;
    }

    public Pagina listar(AuthenticatedUser user, String texto, Integer especialidad, Boolean activo, int pagina) {
        autenticar(user);
        if (user.role() == Role.ODONTOLOGO) {
            throw new OdontologoException(NO_AUTORIZADO);
        }
        if (pagina < 1 || pagina > Integer.MAX_VALUE / PAGE_SIZE
                || especialidad != null && especialidad < 1) {
            throw new OdontologoException(DATOS_INVALIDOS);
        }
        var registros = dao.listar(texto == null ? "" : texto.strip(), especialidad, activo,
                (pagina - 1) * PAGE_SIZE, PAGE_SIZE + 1);
        return new Pagina(registros.subList(0, Math.min(registros.size(), PAGE_SIZE)), registros.size() > PAGE_SIZE);
    }

    public Optional<Ficha> consultar(AuthenticatedUser user, int id) {
        autenticar(user);
        return dao.consultar(positivo(id), user.role() == Role.ODONTOLOGO ? user.id() : null);
    }

    public Optional<Ficha> consultarPropia(AuthenticatedUser user) {
        autenticar(user);
        if (user.role() != Role.ODONTOLOGO) {
            throw new OdontologoException(NO_AUTORIZADO);
        }
        return dao.consultarPropia(user.id());
    }

    public List<Opcion> especialidadesActivas(AuthenticatedUser user) {
        autenticar(user);
        if (user.role() == Role.ODONTOLOGO) {
            throw new OdontologoException(NO_AUTORIZADO);
        }
        return dao.especialidadesActivas();
    }

    public List<Opcion> cuentasElegibles(AuthenticatedUser user) {
        admin(user);
        return dao.cuentasElegibles();
    }

    public int registrar(AuthenticatedUser user, Registro registro) {
        admin(user);
        if (registro == null || registro.usuarioId() < 1) {
            throw new OdontologoException(CUENTA_NO_ELEGIBLE);
        }
        return dao.registrar(new Registro(validar(registro.datos()), registro.usuarioId()));
    }

    public void editar(AuthenticatedUser user, int id, Datos datos) {
        admin(user);
        dao.editar(positivo(id), validar(datos));
    }

    public void cambiarEstado(AuthenticatedUser user, int id, boolean activo) {
        admin(user);
        dao.cambiarEstado(positivo(id), activo);
    }

    private static Datos validar(Datos datos) {
        if (datos == null) {
            throw new OdontologoException(DATOS_INVALIDOS);
        }
        if (datos.especialidadId() < 1) {
            throw new OdontologoException(ESPECIALIDAD_NO_DISPONIBLE);
        }
        return new Datos(campo(datos.nombres(), 80), campo(datos.apellidos(), 80),
                campo(datos.cop(), 20), datos.especialidadId());
    }

    private static String campo(String valor, int maximo) {
        String limpio = valor == null ? "" : valor.strip();
        if (limpio.isEmpty() || limpio.codePointCount(0, limpio.length()) > maximo) {
            throw new OdontologoException(DATOS_INVALIDOS);
        }
        return limpio;
    }

    private static int positivo(int id) {
        if (id < 1) {
            throw new OdontologoException(DATOS_INVALIDOS);
        }
        return id;
    }

    private static void autenticar(AuthenticatedUser user) {
        if (user == null || user.id() < 1 || user.role() == null) {
            throw new OdontologoException(NO_AUTORIZADO);
        }
    }

    private static void admin(AuthenticatedUser user) {
        autenticar(user);
        if (user.role() != Role.ADMIN) {
            throw new OdontologoException(NO_AUTORIZADO);
        }
    }
}

