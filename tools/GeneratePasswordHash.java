import com.odontocita.security.PasswordHashes;
import java.util.Arrays;

class GeneratePasswordHash {

    public static void main(String[] args) {
        var console = System.console();
        if (console == null || args.length != 0) {
            System.err.println("Ejecuta el generador en una consola interactiva y sin argumentos.");
            System.exit(1);
            return;
        }

        System.err.print("Nueva contraseña: ");
        System.err.flush();
        char[] password = console.readPassword();
        if (password == null) {
            System.exit(1);
            return;
        }

        int status = 0;
        try {
            System.out.println(PasswordHashes.generate(new String(password)));
        } catch (IllegalArgumentException invalidPassword) {
            System.err.println(invalidPassword.getMessage());
            status = 1;
        } finally {
            Arrays.fill(password, '\0');
        }
        if (status != 0) {
            System.exit(status);
        }
    }
}
