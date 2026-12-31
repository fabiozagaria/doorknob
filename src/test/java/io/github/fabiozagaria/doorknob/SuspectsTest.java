package io.github.fabiozagaria.doorknob;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

import org.junit.jupiter.api.Test;

class SuspectsTest {

    private static final String IP = "203.0.113.7";

    private static final String OTHER_IP = "198.51.100.20";

    private Instant now = Instant.parse("2026-12-31T10:00:00Z");

    private final List<Suspicion> reported = Collections.synchronizedList(new ArrayList<>());

    private final Suspects suspects = new Suspects(new TrapLogger() {
        @Override
        void suspicionRaised(Suspicion suspicion) {
            reported.add(suspicion);
        }
    }, () -> now);

    @Test
    void aVisitAloneIsNotReported() {
        suspects.trapVisited(IP, "bait-1");
        failLogins(IP, 4);

        assertThat(reported).isEmpty();
    }

    @Test
    void fifthFailedLoginAfterATrapIsReportedOnce() {
        suspects.trapVisited(IP, "bait-1");
        suspects.trapVisited(IP, "bait-1");
        failLogins(IP, 5);
        failLogins(IP, 20);

        assertThat(reported).containsExactly(new Suspicion(IP, SuspicionLevel.PERSISTENT, 2, 5, null));
    }

    @Test
    void failedLoginsOfOrdinaryVisitorsAreNotRemembered() {
        failLogins(IP, 5);
        suspects.trapVisited(IP, "bait-1");
        failLogins(IP, 4);

        assertThat(reported).isEmpty();
    }

    @Test
    void usingABaitIsReportedOnceWithWhoReadIt() {
        suspects.trapVisited(IP, "bait-1");
        suspects.baitUsed(OTHER_IP, "bait-1");
        suspects.baitUsed(OTHER_IP, "bait-1");

        assertThat(reported).containsExactly(new Suspicion(OTHER_IP, SuspicionLevel.ATTACKER, 0, 0, IP));
    }

    @Test
    void theReaderMayBeUnknown() {
        suspects.baitUsed(OTHER_IP, "bait-1");

        assertThat(reported).containsExactly(new Suspicion(OTHER_IP, SuspicionLevel.ATTACKER, 0, 0, null));
    }

    @Test
    void theLevelNeverGoesDown() {
        suspects.baitUsed(IP, "bait-1");
        reported.clear();
        suspects.trapVisited(IP, "bait-1");
        failLogins(IP, 10);

        assertThat(reported).isEmpty();
    }

    @Test
    void aPersistentVisitorCanBecomeAnAttacker() {
        suspects.trapVisited(IP, "bait-1");
        failLogins(IP, 5);
        suspects.baitUsed(IP, "bait-1");

        assertThat(reported).extracting(Suspicion::level)
                .containsExactly(SuspicionLevel.PERSISTENT, SuspicionLevel.ATTACKER);
    }

    @Test
    void aQuietDayIsForgotten() {
        suspects.trapVisited(IP, "bait-1");
        failLogins(IP, 4);
        now = now.plus(Duration.ofHours(24));
        failLogins(IP, 5);
        suspects.baitUsed(OTHER_IP, "bait-1");

        assertThat(reported).containsExactly(new Suspicion(OTHER_IP, SuspicionLevel.ATTACKER, 0, 0, null));
    }

    @Test
    void everySignalRestartsTheDay() {
        suspects.trapVisited(IP, "bait-1");
        for (int i = 0; i < 5; i++) {
            now = now.plus(Duration.ofHours(23));
            suspects.loginFailed(IP);
        }

        assertThat(reported).hasSize(1);
    }

    @Test
    void whenFullTheQuietestVisitorIsForgotten() {
        for (int i = 0; i < 10_000; i++) {
            suspects.trapVisited("visitor-" + i, "bait-" + i);
        }
        suspects.trapVisited("visitor-0", "bait-0");
        suspects.trapVisited("one-more", "bait");
        failLogins("visitor-0", 5);
        failLogins("visitor-1", 5);
        failLogins("visitor-2", 5);

        assertThat(reported).extracting(Suspicion::ip).containsExactly("visitor-0", "visitor-2");
    }

    /** Five failed logins for each visitor: losing even one signal would leave a visitor unreported. */
    @Test
    void simultaneousSignalsAreAllCountedAndReportedOnce() throws Exception {
        int visitors = 5_000;
        inParallel(visitors, i -> suspects.trapVisited("visitor-" + i, "bait-" + i));
        inParallel(visitors * 5, i -> suspects.loginFailed("visitor-" + i % visitors));

        assertThat(reported).hasSize(visitors).extracting(Suspicion::ip).doesNotHaveDuplicates();
    }

    @Test
    void anUnknownAddressIsIgnored() {
        suspects.trapVisited(null, "bait-1");
        failLogins(null, 5);
        suspects.baitUsed(null, "bait-1");

        assertThat(reported).isEmpty();
    }

    private static void inParallel(int times, IntConsumer signal) throws Exception {
        int threads = 8;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try {
            CyclicBarrier start = new CyclicBarrier(threads);
            List<Future<?>> running = new ArrayList<>();
            for (int thread = 0; thread < threads; thread++) {
                int first = thread;
                running.add(executor.submit(() -> {
                    start.await();
                    for (int i = first; i < times; i += threads) {
                        signal.accept(i);
                    }
                    return null;
                }));
            }
            for (Future<?> thread : running) {
                thread.get(30, TimeUnit.SECONDS);
            }
        }
        finally {
            executor.shutdownNow();
        }
    }

    private void failLogins(String ip, int times) {
        for (int i = 0; i < times; i++) {
            suspects.loginFailed(ip);
        }
    }
}
