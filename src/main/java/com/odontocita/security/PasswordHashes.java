package com.odontocita.security;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.mindrot.jbcrypt.BCrypt;

public final class PasswordHashes {

    private static final Pattern FORMAT = Pattern.compile("\\$2a\\$(10|11|12)\\$[./A-Za-z0-9]{53}");

    private PasswordHashes() {
    }

    public static boolean accepts(String password) {
        return password != null && !password.isBlank() && password.length() <= 72
                && password.indexOf('\0') < 0 && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    public static String generate(String password) {
        if (!accepts(password)) {
            throw new IllegalArgumentException("BCrypt requiere una contraseña válida de hasta 72 bytes UTF-8.");
        }
        return BCrypt.hashpw(password, BCrypt.gensalt(12));
    }

    public static boolean supports(String hash) {
        return hash != null && FORMAT.matcher(hash).matches();
    }

    public static boolean matches(String password, String hash) {
        if (!accepts(password) || !supports(hash)) {
            return false;
        }
        try {
            return BCrypt.checkpw(password, hash);
        } catch (IllegalArgumentException invalidHash) {
            return false;
        }
    }
}
