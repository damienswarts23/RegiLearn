package za.ac.mycput.studentregistrationsystembackend.Config;

import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/** Holds a newly generated desktop bootstrap credential only until the launcher presents it. */
public final class AdminBootstrapCredentials {
    private static final AtomicReference<Credentials> PENDING = new AtomicReference<>();

    private AdminBootstrapCredentials() {}

    public static void publish(String username, String password) {
        Credentials credentials = new Credentials(username, password.toCharArray());
        Credentials previous = PENDING.getAndSet(credentials);
        if (previous != null) previous.close();
    }

    public static Optional<Credentials> take() {
        return Optional.ofNullable(PENDING.getAndSet(null));
    }

    public static final class Credentials implements AutoCloseable {
        private final String username;
        private final char[] password;

        private Credentials(String username, char[] password) {
            this.username = username;
            this.password = password;
        }

        public String username() { return username; }

        public synchronized char[] password() { return password.clone(); }

        @Override
        public synchronized void close() { Arrays.fill(password, '\0'); }

        @Override
        public String toString() { return "Credentials[username=" + username + ", password=<redacted>]"; }
    }
}
