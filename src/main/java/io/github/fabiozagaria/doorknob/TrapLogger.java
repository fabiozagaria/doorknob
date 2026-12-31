package io.github.fabiozagaria.doorknob;

import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Writes trap hits to the log. Values chosen by the client are cleaned first, so that
 * nobody can add fake lines or fields to the log.
 */
class TrapLogger {

    private static final Logger log = LoggerFactory.getLogger(TrapLogger.class);

    private static final int MAX_LENGTH = 200;

    /** Control and invisible characters, plus the Unicode line and paragraph separators. */
    private static final Pattern UNSAFE = Pattern.compile("[\\p{C}\\p{Zl}\\p{Zp}]");

    private static final Pattern WHITESPACE = Pattern.compile("\\s");

    void log(TrapHit hit) {
        log.warn("[TRAPPOLA] ip={} metodo={} percorso={} agente=\"{}\"",
                WHITESPACE.matcher(clean(hit.ip())).replaceAll("_"), hit.method(), hit.path(),
                clean(hit.userAgent()));
    }

    private static String clean(String value) {
        if (value == null || value.isEmpty()) {
            return "-";
        }
        String shortened = value.length() > MAX_LENGTH ? value.substring(0, MAX_LENGTH) : value;
        return UNSAFE.matcher(shortened).replaceAll("_").replace('"', '\'');
    }
}
