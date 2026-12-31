package io.github.fabiozagaria.doorknob;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;
import java.util.Optional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Creates and recognises bait passwords without storing them. A password is an id derived from
 * the visitor's address, followed by a signature of that id. Only who knows the secret can
 * compute the signature, so a password with a valid one must come from a trap.
 */
class Baits {

    private static final String ALGORITHM = "HmacSHA256";

    private static final int ID_BYTES = 6;

    private static final int SIGNATURE_BYTES = 8;

    /** Six bytes are exactly eight Base64 characters. */
    private static final int ID_LENGTH = 8;

    private final SecretKeySpec key;

    Baits(byte[] secret) {
        this.key = new SecretKeySpec(secret, ALGORITHM);
    }

    /** The same address always gets the same password: a changing one would reveal the trap. */
    String passwordFor(String ip) {
        return sign(idFor(ip));
    }

    /** Safe to log: the password cannot be rebuilt from it. */
    String idFor(String ip) {
        return encode(hmac("id:" + ip, ID_BYTES));
    }

    /** Returns the id of the bait, or empty if the password did not come from a trap. */
    Optional<String> findId(String password) {
        if (password.length() < ID_LENGTH) {
            return Optional.empty();
        }
        String id = password.substring(0, ID_LENGTH);
        // Unlike equals, isEqual does not reveal through its timing how much of the signature is right.
        boolean genuine = MessageDigest.isEqual(bytes(sign(id)), bytes(password));
        return genuine ? Optional.of(id) : Optional.empty();
    }

    private String sign(String id) {
        return id + encode(hmac("sig:" + id, SIGNATURE_BYTES));
    }

    private byte[] hmac(String message, int length) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return Arrays.copyOf(mac.doFinal(bytes(message)), length);
        }
        catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Every Java platform must support " + ALGORITHM, ex);
        }
    }

    private static String encode(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
