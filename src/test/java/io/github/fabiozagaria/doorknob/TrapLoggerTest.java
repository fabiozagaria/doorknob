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
                .contains("[TRAPPOLA] ip=203.0.113.7 metodo=GET percorso=/.env agente=\"curl/8.5.0\"");
    }

    @Test
    void lineBreaksCannotCreateFakeLines(CapturedOutput output) {
        log("203.0.113.7", "a\r\nb\u2028c\u001b[31md");

        assertThat(output.toString().lines()).hasSize(1);
        assertThat(output).contains("agente=\"a__b_c_[31md\"");
    }

    @Test
    void quotesCannotCloseTheField(CapturedOutput output) {
        log("203.0.113.7", "x\" ip=\"1.1.1.1");

        assertThat(output).contains("agente=\"x' ip='1.1.1.1\"");
    }

    @Test
    void longUserAgentIsCut(CapturedOutput output) {
        log("203.0.113.7", "a".repeat(5000));

        assertThat(output).contains("agente=\"" + "a".repeat(200) + "\"");
    }

    @Test
    void missingUserAgentIsShownAsDash(CapturedOutput output) {
        log("203.0.113.7", null);

        assertThat(output).contains("agente=\"-\"");
    }

    @Test
    void forgedIpCannotAddFields(CapturedOutput output) {
        log("1.1.1.1 metodo=POST\nfake", "curl");

        assertThat(output.toString().lines()).hasSize(1);
        assertThat(output).contains("ip=1.1.1.1_metodo=POST_fake metodo=GET");
    }

    private void log(String ip, String userAgent) {
        trapLogger.log(new TrapHit(ip, "GET", "/.env", userAgent));
    }
}
