package io.github.fabiozagaria.doorknob;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Remembers who triggered Doorknob and reports each rise of their level once. Ordinary visitors
 * are never remembered: a failed login counts only for an address that is already here.
 */
class Suspects {

    private static final int PERSISTENT_AFTER = 5;

    private static final Duration FORGET_AFTER = Duration.ofHours(24);

    /** Without a limit, an attacker changing address could fill the application's memory. */
    private static final int MAX_SUSPECTS = 10_000;

    /** In access order, so the first one is always the visitor who has been quiet the longest. */
    private final Map<String, Suspect> suspects = new LinkedHashMap<>(16, 0.75f, true);

    private final TrapLogger trapLogger;

    private final InstantSource clock;

    Suspects(TrapLogger trapLogger, InstantSource clock) {
        this.trapLogger = trapLogger;
        this.clock = clock;
    }

    synchronized void trapVisited(String ip, String bait) {
        if (ip == null) {
            return;
        }
        Suspect suspect = remember(ip);
        suspect.trapVisits++;
        suspect.bait = bait;
    }

    void loginFailed(String ip) {
        report(countFailedLogin(ip));
    }

    void baitUsed(String ip, String bait) {
        report(markAttacker(ip, bait));
    }

    private synchronized Suspicion countFailedLogin(String ip) {
        forgetQuietOnes();
        Suspect suspect = suspects.get(ip);
        if (suspect == null) {
            return null;
        }
        suspect.lastSeen = clock.instant();
        suspect.failedLogins++;
        if (suspect.level != SuspicionLevel.SCANNER || suspect.failedLogins < PERSISTENT_AFTER) {
            return null;
        }
        suspect.level = SuspicionLevel.PERSISTENT;
        return suspect.toSuspicion(ip, null);
    }

    private synchronized Suspicion markAttacker(String ip, String bait) {
        if (ip == null) {
            return null;
        }
        Suspect suspect = remember(ip);
        if (suspect.level == SuspicionLevel.ATTACKER) {
            return null;
        }
        suspect.level = SuspicionLevel.ATTACKER;
        return suspect.toSuspicion(ip, whoRead(bait));
    }

    /** Called outside the lock: a slow log must not hold up other visitors. */
    private void report(Suspicion suspicion) {
        if (suspicion != null) {
            trapLogger.suspicionRaised(suspicion);
        }
    }

    private Suspect remember(String ip) {
        forgetQuietOnes();
        Suspect suspect = suspects.computeIfAbsent(ip, key -> new Suspect());
        suspect.lastSeen = clock.instant();
        if (suspects.size() > MAX_SUSPECTS) {
            suspects.remove(suspects.keySet().iterator().next());
        }
        return suspect;
    }

    private void forgetQuietOnes() {
        Instant limit = clock.instant().minus(FORGET_AFTER);
        Iterator<Suspect> quietestFirst = suspects.values().iterator();
        while (quietestFirst.hasNext() && !quietestFirst.next().lastSeen.isAfter(limit)) {
            quietestFirst.remove();
        }
    }

    private String whoRead(String bait) {
        for (Map.Entry<String, Suspect> entry : suspects.entrySet()) {
            if (bait.equals(entry.getValue().bait)) {
                return entry.getKey();
            }
        }
        return null;
    }

    private static final class Suspect {

        private SuspicionLevel level = SuspicionLevel.SCANNER;

        private int trapVisits;

        private int failedLogins;

        /** The id of the bait password this visitor read, if any. */
        private String bait;

        private Instant lastSeen;

        private Suspicion toSuspicion(String ip, String readBy) {
            return new Suspicion(ip, level, trapVisits, failedLogins, readBy);
        }
    }
}
