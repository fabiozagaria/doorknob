package io.github.fabiozagaria.doorknob;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Chooses the secret behind the bait passwords. A bad setting never stops the application. */
final class BaitSecret {

    private static final Logger log = LoggerFactory.getLogger(BaitSecret.class);

    private static final int MIN_LENGTH = 32;

    private BaitSecret() {
    }

    static byte[] from(String configured) {
        if (configured == null || configured.isBlank()) {
            log.info("[DOORKNOB] doorknob.secret is not set, using a random one: "
                    + "bait passwords will not be recognised after a restart");
            return random();
        }
        if (configured.length() < MIN_LENGTH) {
            log.warn("[DOORKNOB] doorknob.secret is ignored because it is shorter than {} characters, "
                    + "using a random one: bait passwords will not be recognised after a restart", MIN_LENGTH);
            return random();
        }
        return configured.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] random() {
        byte[] secret = new byte[32];
        new SecureRandom().nextBytes(secret);
        return secret;
    }
}
