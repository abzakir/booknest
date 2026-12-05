package booknest.bl.service;

import org.mindrot.jbcrypt.BCrypt;

/** Passwords are stored only as BCrypt hashes (UC security requirement). */
public final class PasswordHasher {

    private static final int COST = 10;

    private PasswordHasher() {
    }

    public static String hash(String plain) {
        return BCrypt.hashpw(plain, BCrypt.gensalt(COST));
    }

    public static boolean matches(String plain, String hash) {
        if (plain == null || hash == null || !hash.startsWith("$2")) {
            return false;
        }
        try {
            return BCrypt.checkpw(plain, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
