package io.github.fabiozagaria.doorknob;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class BaitsTest {

    private static final String IP = "203.0.113.7";

    private final Baits baits = withSecret("first secret");

    @Test
    void sameVisitorAlwaysGetsTheSamePassword() {
        assertThat(baits.passwordFor(IP)).hasSize(19)
                .isEqualTo(baits.passwordFor(IP))
                .isEqualTo(withSecret("first secret").passwordFor(IP));
    }

    @Test
    void otherVisitorsAndOtherSecretsGetOtherPasswords() {
        assertThat(baits.passwordFor(IP)).isNotEqualTo(baits.passwordFor("203.0.113.8"))
                .isNotEqualTo(withSecret("second secret").passwordFor(IP));
    }

    @Test
    void recognisesItsOwnPassword() {
        assertThat(baits.findId(baits.passwordFor(IP))).hasValue(baits.idFor(IP));
        assertThat(baits.idFor(IP)).hasSize(8);
    }

    @Test
    void rejectsAPasswordWithAnyCharacterChanged() {
        String password = baits.passwordFor(IP);
        for (int i = 0; i < password.length(); i++) {
            for (char other : new char[] { 'A', 'B', (char) (password.charAt(i) + 1) }) {
                if (other != password.charAt(i)) {
                    String changed = password.substring(0, i) + other + password.substring(i + 1);
                    assertThat(baits.findId(changed)).as(changed).isEmpty();
                }
            }
        }
    }

    @Test
    void rejectsEverythingElse() {
        assertThat(baits.findId("")).isEmpty();
        assertThat(baits.findId("hunter2")).isEmpty();
        assertThat(baits.findId("nineteen characters")).isEmpty();
        assertThat(baits.findId("\u00e8".repeat(19))).isEmpty();
        assertThat(baits.findId(baits.idFor(IP))).isEmpty();
        assertThat(baits.findId(withSecret("second secret").passwordFor(IP))).isEmpty();
    }

    private static Baits withSecret(String secret) {
        return new Baits(secret.getBytes(StandardCharsets.UTF_8));
    }
}
