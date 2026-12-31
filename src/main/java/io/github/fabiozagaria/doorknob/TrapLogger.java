package io.github.fabiozagaria.doorknob;

import java.util.Locale;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Writes trap visits, bait uses and rising suspicion to the log. Values chosen by the client are cleaned first, so that
 * nobody can add fake lines or fields to the log.
 */
class TrapLogger {

    private static final Logger log = LoggerFactory.getLogger(TrapLogger.class);

    private static final int MAX_LENGTH = 200;

    /** Control and invisible characters, plus the Unicode line and paragraph separators. */
    private static final Pattern UNSAFE = Pattern.compile("[\\p{C}\\p{Zl}\\p{Zp}]");

    private static final Pattern WHITESPACE = Pattern.compile("\\s");

    void trapVisited(TrapHit hit) {
        log.warn("[DOORKNOB] trap ip={} method={} path={} bait={} agent=\"{}\"",
                cleanIp(hit.ip()), hit.method(), hit.path(), hit.bait(), clean(hit.userAgent()));
    }

    void baitUsed(String ip, String bait, String username) {
        log.warn("[DOORKNOB] bait used ip={} bait={} user=\"{}\"", cleanIp(ip), bait, clean(username));
    }

    void suspicionRaised(Suspicion suspicion) {
        String readBy = suspicion.readBy() == null ? "" : " read_by=" + cleanIp(suspicion.readBy());
        log.warn("[DOORKNOB] suspect ip={} level={} trap_visits={} failed_logins={}{}",
                cleanIp(suspicion.ip()), suspicion.level().name().toLowerCase(Locale.ROOT),
                suspicion.trapVisits(), suspicion.failedLogins(), readBy);
    }

    private static String cleanIp(String ip) {
        return WHITESPACE.matcher(clean(ip)).replaceAll("_");
    }

    private static String clean(String value) {
        if (value == null || value.isEmpty()) {
            return "-";
        }
        String shortened = value.length() > MAX_LENGTH ? value.substring(0, MAX_LENGTH) : value;
        return UNSAFE.matcher(shortened).replaceAll("_").replace('"', '\'');
    }
}
