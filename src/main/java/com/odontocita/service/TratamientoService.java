package com.odontocita.service;

import com.odontocita.dao.TratamientoDao;
import com.odontocita.model.Tratamiento;
import com.odontocita.model.TratamientoException;
import static com.odontocita.model.TratamientoException.Motivo.*;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.Role;
import java.math.BigDecimal;
import java.util.List;

public final class TratamientoService {

    private static final int TAMANO = 10;
    private final TratamientoDao dao;

    public record Datos(String nombre, String descripcion, String precio) {}
    public record Pagina(List<Tratamiento> tratamientos, boolean siguiente) {}

    public TratamientoService(TratamientoDao dao) {
        this.dao = dao;
    }

    public Pagina listar(AuthenticatedUser usuario, String texto, Boolean activo, int pagina) {
        exigirAdmin(usuario);
        if (pagina < 1 || pagina > Integer.MAX_VALUE / TAMANO) {
            throw new IllegalArgumentException();
        }
        String busqueda = texto.strip();
        if (longitud(busqueda) > 250) {
            throw new IllegalArgumentException();
        }
        var filas = dao.buscar(busqueda, activo, (pagina - 1) * TAMANO, TAMANO + 1);
        return new Pagina(List.copyOf(filas.subList(0, Math.min(filas.size(), TAMANO))), filas.size() > TAMANO);
    }

    public TratamientoDao.Indicadores indicadores(AuthenticatedUser usuario) {
        exigirAdmin(usuario);
        return dao.indicadores();
    }

    public Tratamiento consultar(AuthenticatedUser usuario, int id) {
        exigirAdmin(usuario);
        return dao.consultar(id).orElseThrow(() ->
                new TratamientoException(NO_ENCONTRADO, "No se encontró el tratamiento."));
    }

    public int guardar(AuthenticatedUser usuario, Integer id, Datos datos) {
        exigirAdmin(usuario);
        String nombre = datos.nombre().strip();
        String descripcion = datos.descripcion().strip();
        String precio = datos.precio().strip();
        if (nombre.isEmpty() || longitud(nombre) > 100) {
            throw new TratamientoException(NOMBRE_INVALIDO, "Ingresa un nombre de hasta 100 caracteres.");
        }
        if (longitud(descripcion) > 250) {
            throw new TratamientoException(DESCRIPCION_INVALIDA, "La descripción admite hasta 250 caracteres.");
        }
        if (!precio.matches("[0-9]{1,8}([.,][0-9]{1,2})?")) {
            throw new TratamientoException(PRECIO_INVALIDO,
                    "Ingresa un precio entre 0 y 99999999.99, con hasta dos decimales.");
        }
        return dao.guardar(id, nombre, descripcion.isEmpty() ? null : descripcion,
                new BigDecimal(precio.replace(',', '.')).setScale(2));
    }

    public void cambiarEstado(AuthenticatedUser usuario, int id, boolean activo) {
        exigirAdmin(usuario);
        dao.cambiarEstado(id, activo);
    }

    private static int longitud(String texto) {
        return texto.codePointCount(0, texto.length());
    }

    private static void exigirAdmin(AuthenticatedUser usuario) {
        if (usuario == null || usuario.role() != Role.ADMIN) {
            throw new TratamientoException(NO_AUTORIZADO, "Operación restringida a administración.");
        }
    }
}
