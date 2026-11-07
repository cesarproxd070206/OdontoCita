package com.odontocita.security;

import java.io.Console;
import java.util.Arrays;

public class GenerarClaveAdmin {

    public static void main(String[] args) {
        Console console = System.console();

        if (console == null) {
            System.out.println("Ejecuta esta clase desde una terminal.");
            return;
        }

        char[] clave = console.readPassword("Nueva contraseña admin: ");

        try {
            String hash = PasswordHashes.generate(new String(clave));
            System.out.println("HASH_BCRYPT=" + hash);
        } finally {
            Arrays.fill(clave, '\0');
        }
    }
}
