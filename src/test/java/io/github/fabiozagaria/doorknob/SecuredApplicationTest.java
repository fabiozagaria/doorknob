package io.github.fabiozagaria.doorknob;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Configuration;

/** The trap in an application where every page requires a login, under a context path. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "server.servlet.context-path=/shop")
@ExtendWith(OutputCaptureExtension.class)
class SecuredApplicationTest {

    @LocalServerPort
    private int port;

    @Test
    void trapAnswersBeforeTheLogin(CapturedOutput output) throws Exception {
        assertThat(TestHttp.send("GET", port, "/shop/.env").statusCode()).isEqualTo(200);
        assertThat(output).contains("[DOORKNOB] trap").contains("path=/shop/.env");
    }

    @Test
    void otherPagesStillRequireTheLogin(CapturedOutput output) throws Exception {
        assertThat(TestHttp.send("GET", port, "/shop/private").statusCode()).isIn(302, 401);
        assertThat(output).doesNotContain("[DOORKNOB] trap");
    }

    /** With no rules of its own, Spring Boot protects every page. */
    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class SecuredApplication {
    }
}
