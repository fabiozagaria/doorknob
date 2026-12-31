package io.github.fabiozagaria.doorknob;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The trap in an application without login. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class FirstTrapTest {

    @LocalServerPort
    private int port;

    @Test
    void getReturnsTheFakeFileAndWarnsOnce(CapturedOutput output) throws Exception {
        HttpResponse<String> response = TestHttp.send("GET", port, "/.env");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(
                type -> assertThat(type).startsWith("text/plain"));
        assertThat(response.body()).contains("DB_PASSWORD=");
        assertThat(output.toString()).containsOnlyOnce("[DOORKNOB] trap")
                .containsPattern("trap ip=127\\.0\\.0\\.1 method=GET path=/\\.env bait=\\S{8} agent=\"test-agent\"");
    }

    @Test
    void headReturnsNoBodyAndWarns(CapturedOutput output) throws Exception {
        HttpResponse<String> response = TestHttp.send("HEAD", port, "/.env");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEmpty();
        assertThat(output).contains("method=HEAD path=/.env");
    }

    @Test
    void encodedPathAndQueryStringStillTrigger(CapturedOutput output) throws Exception {
        assertThat(TestHttp.send("GET", port, "/%2eenv?x=1").body()).contains("DB_PASSWORD=");
        assertThat(output).contains("[DOORKNOB] trap");
    }

    @Test
    void postIsLeftAlone(CapturedOutput output) throws Exception {
        assertThat(TestHttp.send("POST", port, "/.env").body()).doesNotContain("DB_PASSWORD=");
        assertThat(output).doesNotContain("[DOORKNOB] trap");
    }

    @Test
    void normalPagesAreUntouched(CapturedOutput output) throws Exception {
        HttpResponse<String> response = TestHttp.send("GET", port, "/hello");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("hello");
        assertThat(TestHttp.send("GET", port, "/.env.example").statusCode()).isEqualTo(404);
        assertThat(output).doesNotContain("[DOORKNOB] trap");
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @Import(HelloController.class)
    static class OpenApplication {

        @Bean
        SecurityFilterChain openToEveryone(HttpSecurity http) throws Exception {
            return http.authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                    .csrf(csrf -> csrf.disable())
                    .build();
        }
    }

    @RestController
    static class HelloController {

        @GetMapping("/hello")
        String hello() {
            return "hello";
        }
    }
}
