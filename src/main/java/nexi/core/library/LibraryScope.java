package nexi.core.library;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

/** Profile-local filenames never embed world paths or server addresses, nor depend on display names. */
public final class LibraryScope {
    private LibraryScope() {}

    public static String world(String path) { return key("world", path); }
    public static String server(String address) { return key("server", address.trim().toLowerCase(Locale.ROOT)); }

    private static String key(String type, String identity) {
        if (identity.isBlank()) {
            throw new IllegalArgumentException("Missing scope identity");
        }
        try {
            return type + "-" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(identity.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
