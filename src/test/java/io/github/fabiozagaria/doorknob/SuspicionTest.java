package io.github.fabiozagaria.doorknob;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Follows one visitor through a real application. The property gives this test a context of its own:
 * visitors are remembered, so a shared one would carry over the levels reached by other tests.
 */
@SpringBootTest(classes = BaitLoginTest.ApplicationWithLogin.class, webEnvironment = WebEnvironment.RANDOM_PORT,
        properties = "spring.application.name=suspicion-test")
@ExtendWith(OutputCaptureExtension.class)
class SuspicionTest {

    @LocalServerPort
    private int port;

    @Test
    void levelRisesFromOrdinaryVisitorToAttacker(CapturedOutput output) throws Exception {
        failLogins(5);
        Matcher file = Pattern.compile("ADMIN_PASSWORD=(\\S+)").matcher(TestHttp.send("GET", port, "/.env").body());
        assertThat(file.find()).isTrue();
        failLogins(4);
        assertThat(output).doesNotContain("suspect");

        failLogins(3);
        assertThat(output.toString()).containsOnlyOnce("suspect")
                .contains("[DOORKNOB] suspect ip=127.0.0.1 level=persistent trap_visits=1 failed_logins=5"
                        + System.lineSeparator());

        TestHttp.login(port, "/login", "admin", file.group(1));
        TestHttp.login(port, "/login", "admin", file.group(1));
        assertThat(output.toString()).containsOnlyOnce("level=attacker")
                .contains("[DOORKNOB] suspect ip=127.0.0.1 level=attacker trap_visits=1 failed_logins=7"
                        + " read_by=127.0.0.1");
    }

    private void failLogins(int times) throws Exception {
        for (int i = 0; i < times; i++) {
            TestHttp.login(port, "/login", "bob", "wrong");
        }
    }
}
