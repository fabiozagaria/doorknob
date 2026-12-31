package io.github.fabiozagaria.doorknob;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class BaitSecretTest {

    @Test
    void longSecretIsUsedSilently(CapturedOutput output) {
        String secret = "x".repeat(32);

        assertThat(BaitSecret.from(secret)).isEqualTo(secret.getBytes());
        assertThat(output).isEmpty();
    }

    @Test
    void missingSecretIsReplacedByARandomOne(CapturedOutput output) {
        assertThat(BaitSecret.from(null)).hasSize(32).isNotEqualTo(BaitSecret.from(" "));
        assertThat(output).contains("INFO").contains("doorknob.secret is not set");
    }

    @Test
    void shortSecretIsIgnoredWithoutShowingIt(CapturedOutput output) {
        assertThat(BaitSecret.from("too-short")).isNotEqualTo("too-short".getBytes());
        assertThat(output).contains("WARN").contains("doorknob.secret").doesNotContain("too-short");
    }
}
