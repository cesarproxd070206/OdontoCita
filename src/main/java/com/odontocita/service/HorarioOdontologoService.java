package com.odontocita.service;

import com.odontocita.dao.HorarioOdontologoDao;
import com.odontocita.model.HorarioOdontologoData.*;
import com.odontocita.model.HorarioOdontologoException;
import static com.odontocita.model.HorarioOdontologoException.Motivo.*;
import com.odontocita.model.OdontologoData.Opcion;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

public final class HorarioOdontologoService {

    private final HorarioOdontologoDao dao;

    public HorarioOdontologoService(HorarioOdontologoDao dao) {
        this.dao = dao;
    }

    public List<Bloque> listar(AuthenticatedUser user, int odontologoId, Boolean activo) {
        return dao.listar(id(odontologoId), alcance(user), activo);
    }

    public Optional<Bloque> consultar(AuthenticatedUser user, int bloqueId) {
        return dao.consultar(id(bloqueId), alcance(user));
    }

    public List<Dia> semanal(AuthenticatedUser user, int odontologoId, Boolean activo) {
        var bloques = listar(user, odontologoId, activo);
        return IntStream.rangeClosed(1, 7)
                .mapToObj(dia -> new Dia(dia, bloques.stream().filter(b -> b.dia() == dia).toList()))
                .toList();
    }

    public List<Opcion> profesionalesElegibles(AuthenticatedUser user) {
        return dao.profesionalesElegibles(alcance(user));
    }

    public List<Opcion> profesionales(AuthenticatedUser user) {
        return dao.profesionales(alcance(user), false);
    }

    public int registrar(AuthenticatedUser user, int odontologoId, Franja franja) {
        admin(user);
        validarFranja(franja);
        return dao.guardar(id(odontologoId), null, franja, true, HorarioOdontologoService::validarCambio);
    }

    public void editar(AuthenticatedUser user, int odontologoId, int bloqueId, Franja franja) {
        admin(user);
        validarFranja(franja);
        dao.guardar(id(odontologoId), id(bloqueId), franja, null, HorarioOdontologoService::validarCambio);
    }

    public void cambiarEstado(AuthenticatedUser user, int odontologoId, int bloqueId, boolean activo) {
        admin(user);
        dao.guardar(id(odontologoId), id(bloqueId), null, activo, HorarioOdontologoService::validarCambio);
    }

    private static void validarCambio(Bloque anterior, Bloque nuevo, List<Bloque> otros,
            List<CitaProtegida> citas) {
        if (anterior == null || nuevo.activo() || !nuevo.franja().equals(anterior.franja())) {
            Bloque inactivoIdentico = null;
            for (var otro : otros) {
                if (otro.franja().equals(nuevo.franja())) {
                    if (otro.activo()) {
                        throw new HorarioOdontologoException(DUPLICADO, otro.id(), List.of());
                    }
                    inactivoIdentico = otro;
                }
                if (otro.activo() && otro.dia() == nuevo.dia()
                        && otro.inicio().isBefore(nuevo.fin()) && nuevo.inicio().isBefore(otro.fin())) {
                    throw new HorarioOdontologoException(SOLAPAMIENTO, otro.id(), List.of());
                }
            }
            if (anterior == null && inactivoIdentico != null) {
                throw new HorarioOdontologoException(REACTIVAR_EXISTENTE, inactivoIdentico.id(), List.of());
            }
        }
        if (anterior != null && anterior.activo()) {
            var afectadas = citas.stream().filter(cita -> cubre(anterior, cita) && !cubre(nuevo, cita)
                    && otros.stream().noneMatch(otro -> cubre(otro, cita))).toList();
            if (!afectadas.isEmpty()) {
                throw new HorarioOdontologoException(CITAS_PROTEGIDAS, null, afectadas);
            }
        }
    }

    private static boolean cubre(Bloque bloque, CitaProtegida cita) {
        return bloque.activo() && bloque.dia() == cita.fecha().getDayOfWeek().getValue()
                && !cita.inicio().isBefore(bloque.inicio()) && !cita.fin().isAfter(bloque.fin());
    }

    private static void validarFranja(Franja f) {
        if (f == null || f.dia() < 1 || f.dia() > 7 || f.inicio() == null || f.fin() == null
                || !f.inicio().isBefore(f.fin()) || f.inicio().getNano() != 0 || f.fin().getNano() != 0) {
            throw new HorarioOdontologoException(FRANJA_INVALIDA);
        }
    }

    private static int id(int id) {
        if (id < 1) throw new HorarioOdontologoException(NO_ENCONTRADO);
        return id;
    }

    private static Integer alcance(AuthenticatedUser user) {
        if (user == null || user.id() < 1 || user.role() == null) {
            throw new HorarioOdontologoException(NO_AUTORIZADO);
        }
        return user.role() == Role.ODONTOLOGO ? user.id() : null;
    }

    private static void admin(AuthenticatedUser user) {
        alcance(user);
        if (user.role() != Role.ADMIN) throw new HorarioOdontologoException(NO_AUTORIZADO);
    }
}

