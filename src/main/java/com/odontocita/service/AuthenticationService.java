package com.odontocita.service;

import com.odontocita.model.Usuario;
import com.odontocita.security.AuthenticatedUser;
import com.odontocita.security.PasswordHashes;
import com.odontocita.security.Role;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

public final class AuthenticationService {

    private final Function<String, Optional<Usuario>> users;
    private final String dummyHash = PasswordHashes.generate(UUID.randomUUID().toString());

    public AuthenticationService(Function<String, Optional<Usuario>> users) {
        this.users = users;
    }

    public Optional<AuthenticatedUser> authenticate(String username, String password) {
        if (username == null || username.isBlank() || username.length() > 60 || !PasswordHashes.accepts(password)) {
            return Optional.empty();
        }
        Usuario user = users.apply(username.strip()).orElse(null);
        String hash = user == null ? null : user.getPasswordHash();
        boolean usableHash = PasswordHashes.supports(hash);
        boolean matches = PasswordHashes.matches(password, usableHash ? hash : dummyHash);
        if (!matches || !usableHash || !Boolean.TRUE.equals(user.getActivo())
                || user.getId() == null || user.getRol() == null || user.getRol().getCodigo() == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(new AuthenticatedUser(user.getId(), user.getUsername(),
                    Role.valueOf(user.getRol().getCodigo())));
        } catch (IllegalArgumentException unknownRole) {
            return Optional.empty();
        }
    }
}
