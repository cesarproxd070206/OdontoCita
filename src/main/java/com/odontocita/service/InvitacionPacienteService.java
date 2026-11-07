package com.odontocita.service;

import com.odontocita.dao.InvitacionPacienteDao;
import com.odontocita.dao.InvitacionPacienteDao.Ficha;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.PasswordHashes;
import com.odontocita.security.Role;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Pattern;

public final class InvitacionPacienteService {

    public enum Resultado { COMPLETADA, CODIGO_INVALIDO, USUARIO_DUPLICADO, USUARIO_INVALIDO, PASSWORD_INVALIDA }

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern CODIGO = Pattern.compile("[A-Za-z0-9_-]{43}");
    private static final Pattern USUARIO = Pattern.compile("[A-Za-z0-9._-]{3,60}");
    private final InvitacionPacienteDao dao;

    public InvitacionPacienteService(InvitacionPacienteDao dao) {
        this.dao = dao;
    }

    public Ficha consultar(AuthenticatedUser administrador, int paciente) {
        exigirAdmin(administrador);
        return dao.consultar(paciente);
    }

    public Optional<String> emitir(AuthenticatedUser administrador, int paciente) {
        exigirAdmin(administrador);
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return dao.emitir(paciente, administrador.id(), huella(codigo)) ? Optional.of(codigo) : Optional.empty();
    }

    public boolean revocar(AuthenticatedUser administrador, int paciente, long invitacion) {
        exigirAdmin(administrador);
        return dao.revocar(paciente, invitacion, administrador.id());
    }

    public Resultado activar(String codigo, String usuario, String password, String confirmacion) {
        if (codigo == null || !CODIGO.matcher(codigo.strip()).matches()) return Resultado.CODIGO_INVALIDO;
        if (usuario == null || !USUARIO.matcher(usuario.strip()).matches()) return Resultado.USUARIO_INVALIDO;
        if (!PasswordHashes.accepts(password) || password.codePointCount(0, password.length()) < 12
                || !password.equals(confirmacion)) {
            return Resultado.PASSWORD_INVALIDA;
        }
        return switch (dao.activar(huella(codigo.strip()), usuario.strip(), PasswordHashes.generate(password))) {
            case COMPLETADA -> Resultado.COMPLETADA;
            case CODIGO_INVALIDO -> Resultado.CODIGO_INVALIDO;
            case USUARIO_DUPLICADO -> Resultado.USUARIO_DUPLICADO;
        };
    }

    private static byte[] huella(String codigo) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(codigo.getBytes(StandardCharsets.US_ASCII));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException(unavailable);
        }
    }

    private static void exigirAdmin(AuthenticatedUser usuario) {
        if (usuario == null || usuario.role() != Role.ADMIN || usuario.id() < 1) throw new SecurityException();
    }
}
