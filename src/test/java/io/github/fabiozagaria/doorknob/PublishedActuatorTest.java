package io.github.fabiozagaria.doorknob;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;

/** When the application really publishes the env page, the trap must not hide it. */
@SpringBootTest(classes = FirstTrapTest.OpenApplication.class, webEnvironment = WebEnvironment.RANDOM_PORT,
        properties = "management.endpoints.web.exposure.include=env")
@ExtendWith(OutputCaptureExtension.class)
class PublishedActuatorTest {

    @LocalServerPort
    private int port;

    @Test
    void theRealPageAnswers(CapturedOutput output) throws Exception {
        assertThat(TestHttp.send("GET", port, "/actuator/env").body()).contains("systemProperties")
                .doesNotContain("SPRING_SECURITY_USER_PASSWORD");
        assertThat(output).doesNotContain("[DOORKNOB] trap");
    }

    @Test
    void theOtherTrapsStillWork() throws Exception {
        assertThat(TestHttp.send("GET", port, "/.git/config").body()).contains("[remote \"origin\"]");
    }
}
