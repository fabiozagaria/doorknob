package io.github.fabiozagaria.doorknob;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Steals the password from the fake file and tries it on real logins. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class BaitLoginTest {

    @LocalServerPort
    private int port;

    private String stolen;

    @BeforeEach
    void stealThePassword() throws Exception {
        Matcher matcher = Pattern.compile("ADMIN_PASSWORD=(\\S+)")
                .matcher(TestHttp.send("GET", port, "/.env").body());
        assertThat(matcher.find()).isTrue();
        stolen = matcher.group(1);
    }

    @Test
    void loginPageRevealsTheThief(CapturedOutput output) throws Exception {
        TestHttp.login(port, "/login", "admin", stolen);

        assertRevealedOnce(output);
    }

    @Test
    void basicAuthenticationRevealsTheThief(CapturedOutput output) throws Exception {
        TestHttp.basic(port, "/private", "admin", stolen);

        assertRevealedOnce(output);
    }

    @Test
    void loginControllerRevealsTheThief(CapturedOutput output) throws Exception {
        TestHttp.login(port, "/api/login", "admin", stolen);

        assertRevealedOnce(output);
    }

    @Test
    void ordinaryWrongPasswordsAreForgotten(CapturedOutput output) throws Exception {
        TestHttp.login(port, "/login", "bob", "my-almost-right-password");
        TestHttp.basic(port, "/private", "bob", "my-almost-right-password");

        assertThat(output).doesNotContain("bait used").doesNotContain("my-almost-right-password");
    }

    @Test
    void theThiefSeesAnOrdinaryFailure() throws Exception {
        assertSameAnswer(TestHttp.login(port, "/login", "admin", stolen),
                TestHttp.login(port, "/login", "admin", "wrong"));
        assertSameAnswer(TestHttp.basic(port, "/private", "admin", stolen),
                TestHttp.basic(port, "/private", "admin", "wrong"));
    }

    @Test
    void usernameCannotCreateFakeLines(CapturedOutput output) throws Exception {
        TestHttp.login(port, "/login", "ad\nmin", stolen);

        assertThat(output).contains("user=\"ad_min\"");
    }

    private void assertRevealedOnce(CapturedOutput output) {
        String bait = stolen.substring(0, 8);
        assertThat(output.toString()).contains("path=/.env bait=" + bait + " ")
                .containsOnlyOnce("bait used")
                .contains("[DOORKNOB] bait used ip=127.0.0.1 bait=" + bait + " user=\"admin\"")
                .doesNotContain(stolen);
    }

    private static void assertSameAnswer(HttpResponse<String> actual, HttpResponse<String> expected) {
        assertThat(actual.statusCode()).isEqualTo(expected.statusCode());
        assertThat(actual.body()).isEqualTo(expected.body());
        assertThat(stableHeaders(actual)).isEqualTo(stableHeaders(expected));
    }

    private static Map<String, List<String>> stableHeaders(HttpResponse<String> response) {
        Map<String, List<String>> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        headers.putAll(response.headers().map());
        headers.remove("Date");
        headers.remove("Set-Cookie");
        return headers;
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @Import(LoginController.class)
    static class ApplicationWithLogin {

        @Bean
        SecurityFilterChain security(HttpSecurity http) throws Exception {
            return http.csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(requests -> requests.requestMatchers("/api/login").permitAll()
                            .anyRequest().authenticated())
                    .formLogin(Customizer.withDefaults())
                    .httpBasic(Customizer.withDefaults())
                    .build();
        }

        @Bean
        UserDetailsService users() {
            return new InMemoryUserDetailsManager(User.withUsername("bob").password("{noop}right").build());
        }

        @Bean
        AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
            return configuration.getAuthenticationManager();
        }
    }

    @RestController
    static class LoginController {

        private final AuthenticationManager authenticationManager;

        LoginController(AuthenticationManager authenticationManager) {
            this.authenticationManager = authenticationManager;
        }

        @PostMapping("/api/login")
        ResponseEntity<Void> login(@RequestParam("username") String username,
                @RequestParam("password") String password) {
            try {
                authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));
                return ResponseEntity.ok().build();
            }
            catch (AuthenticationException ex) {
                return ResponseEntity.status(401).build();
            }
        }
    }
}
