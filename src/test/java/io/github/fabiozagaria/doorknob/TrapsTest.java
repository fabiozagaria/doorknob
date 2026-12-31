package io.github.fabiozagaria.doorknob;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Every trap in an application that requires a login. Actuator is present, but its env page is not
 * published. The property gives this test a context of its own, because visitors are remembered.
 */
@SpringBootTest(classes = BaitLoginTest.ApplicationWithLogin.class, webEnvironment = WebEnvironment.RANDOM_PORT,
        properties = "spring.application.name=traps-test")
@ExtendWith(OutputCaptureExtension.class)
class TrapsTest {

    @LocalServerPort
    private int port;

    @ParameterizedTest
    @CsvSource({
            "/.env,          text/plain;charset=UTF-8",
            "/actuator/env,  application/vnd.spring-boot.actuator.v3+json",
            "/.git/config,   text/plain;charset=UTF-8",
            "/wp-login.php,  text/html;charset=UTF-8" })
    void everyTrapAnswersAndWarnsOnce(String path, String contentType, CapturedOutput output) throws Exception {
        HttpResponse<String> get = TestHttp.send("GET", port, path);

        assertThat(get.statusCode()).isEqualTo(200);
        assertThat(get.headers().firstValue("Content-Type")).hasValueSatisfying(
                type -> assertThat(type).isEqualToIgnoringCase(contentType));
        assertThat(get.headers().firstValue("X-Robots-Tag")).hasValue("noindex");
        assertThat(get.headers().firstValue("Cache-Control")).hasValue("no-store");
        assertThat(get.body()).isNotBlank().doesNotContain("{password}");
        assertThat(output.toString()).containsOnlyOnce("[DOORKNOB] trap")
                .contains("method=GET path=" + path + " bait=");

        HttpResponse<String> head = TestHttp.send("HEAD", port, path);
        assertThat(head.statusCode()).isEqualTo(200);
        assertThat(head.body()).isEmpty();
        assertThat(output).contains("method=HEAD path=" + path + " bait=");
    }

    @Test
    void aVisitorFindsTheSamePasswordEverywhere() throws Exception {
        String password = find("ADMIN_PASSWORD=(\\S+)", "/.env");

        assertThat(find("https://admin:([^@]+)@", "/.git/config")).isEqualTo(password);
        assertThat(passwordFromActuator()).isEqualTo(password);
    }

    @Test
    void usingThePasswordFromActuatorRevealsTheAttacker(CapturedOutput output) throws Exception {
        TestHttp.login(port, "/login", "admin", passwordFromActuator());

        assertThat(output).contains("bait used").contains("level=attacker");
    }

    @Test
    void theLoginPageGivesNothingAway() throws Exception {
        String password = find("ADMIN_PASSWORD=(\\S+)", "/.env");

        assertThat(TestHttp.send("GET", port, "/wp-login.php").body())
                .contains("name=\"log\"", "name=\"pwd\"")
                .doesNotContain(password)
                .doesNotContainIgnoringCase("wordpress");
    }

    @ParameterizedTest
    @ValueSource(strings = { "/actuator", "/actuator/env/PATH", "/.git/HEAD", "/.git", "/wp-login", "/wp-admin" })
    void nearbyAddressesAreLeftAlone(String path, CapturedOutput output) throws Exception {
        TestHttp.send("GET", port, path);

        assertThat(output).doesNotContain("[DOORKNOB] trap");
    }

    @Test
    void whatIsSentToTheLoginPageGoesToTheApplication(CapturedOutput output) throws Exception {
        HttpResponse<String> response = TestHttp.login(port, "/wp-login.php", "bob", "my-real-password");

        assertThat(response.body()).doesNotContain("name=\"pwd\"");
        assertThat(output).doesNotContain("[DOORKNOB] trap").doesNotContain("my-real-password");
    }

    /** Follows the structure of the real page, which also proves that the JSON is valid. */
    @SuppressWarnings("unchecked")
    private String passwordFromActuator() throws Exception {
        Map<String, Object> page = JsonParserFactory.getJsonParser()
                .parseMap(TestHttp.send("GET", port, "/actuator/env").body());
        assertThat(page).containsOnlyKeys("activeProfiles", "defaultProfiles", "propertySources");
        Map<String, Object> source = ((List<Map<String, Object>>) page.get("propertySources")).get(0);
        Map<String, Map<String, String>> properties = (Map<String, Map<String, String>>) source.get("properties");
        return properties.get("SPRING_SECURITY_USER_PASSWORD").get("value");
    }

    private String find(String pattern, String path) throws Exception {
        Matcher matcher = Pattern.compile(pattern).matcher(TestHttp.send("GET", port, path).body());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }
}
