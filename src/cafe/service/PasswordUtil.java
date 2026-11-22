package cafe.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

// This class makes the hash of a password.
// We never save the real password, we only save the SHA-256 hash of it.
final class PasswordUtil {

    // private so no one can make an object of this class
    private PasswordUtil() {
    }

    // turn the username and password into a hash text
    // the same username and password always give the same hash
    static String hash(String username, String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            // mix the username (lowercase) and the password, then hash them
            byte[] bytes = digest.digest((username.toLowerCase() + ":" + password).getBytes(StandardCharsets.UTF_8));
            // change each byte into 2 hex letters and join them
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // this should not happen because SHA-256 is always there
            throw new IllegalStateException(e);
        }
    }
}