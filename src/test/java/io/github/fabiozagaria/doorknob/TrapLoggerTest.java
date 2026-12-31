package io.github.fabiozagaria.doorknob;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class TrapLoggerTest {

    private final TrapLogger trapLogger = new TrapLogger();

    @Test
    void writesOneReadableWarning(CapturedOutput output) {
        log("203.0.113.7", "curl/8.5.0");

        assertThat(output).contains("WARN")
                .contains("[DOORKNOB] trap ip=203.0.113.7 method=GET path=/.env bait=K3f9aQxZ agent=\"curl/8.5.0\"");
    }

    @Test
    void lineBreaksCannotCreateFakeLines(CapturedOutput output) {
        log("203.0.113.7", "a\r\nb\u2028c\u001b[31md");

        assertThat(output.toString().lines()).hasSize(1);
        assertThat(output).contains("agent=\"a__b_c_[31md\"");
    }

    @Test
    void quotesCannotCloseTheField(CapturedOutput output) {
        log("203.0.113.7", "x\" ip=\"1.1.1.1");

        assertThat(output).contains("agent=\"x' ip='1.1.1.1\"");
    }

    @Test
    void longUserAgentIsCut(CapturedOutput output) {
        log("203.0.113.7", "a".repeat(5000));

        assertThat(output).contains("agent=\"" + "a".repeat(200) + "\"");
    }

    @Test
    void missingUserAgentIsShownAsDash(CapturedOutput output) {
        log("203.0.113.7", null);

        assertThat(output).contains("agent=\"-\"");
    }

    @Test
    void forgedIpCannotAddFields(CapturedOutput output) {
        log("1.1.1.1 method=POST\nfake", "curl");

        assertThat(output.toString().lines()).hasSize(1);
        assertThat(output).contains("ip=1.1.1.1_method=POST_fake method=GET");
    }

    @Test
    void baitUseIsOneCleanLine(CapturedOutput output) {
        trapLogger.baitUsed("198.51.100.20", "K3f9aQxZ", "ad\nmin\"");

        assertThat(output.toString().lines()).hasSize(1);
        assertThat(output).contains("WARN")
                .contains("[DOORKNOB] bait used ip=198.51.100.20 bait=K3f9aQxZ user=\"ad_min'\"");
    }

    private void log(String ip, String userAgent) {
        trapLogger.trapVisited(new TrapHit(ip, "GET", "/.env", "K3f9aQxZ", userAgent));
    }
}
