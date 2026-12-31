package io.github.fabiozagaria.doorknob;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationFailureLockedEvent;
import org.springframework.security.core.Authentication;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Decides which failed logins count against a visitor who already opened a trap. */
@ExtendWith(OutputCaptureExtension.class)
class BaitLoginListenerTest {

    private static final Authentication PASSWORD = new UsernamePasswordAuthenticationToken("bob", "wrong");

    private final TrapLogger trapLogger = new TrapLogger();

    private final Suspects suspects = new Suspects(trapLogger, Instant::now);

    private final BaitLoginListener listener = new BaitLoginListener(
            new Baits("secret".getBytes(StandardCharsets.UTF_8)), trapLogger, suspects);

    @BeforeEach
    void visitATrap() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        suspects.trapVisited(request.getRemoteAddr(), "bait-1");
    }

    @AfterEach
    void leaveTheRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void wrongPasswordsCount(CapturedOutput output) {
        publishFiveTimes(new AuthenticationFailureBadCredentialsEvent(PASSWORD, new BadCredentialsException("")));

        assertThat(output).contains("level=persistent");
    }

    @Test
    void rejectedTokensDoNotCount(CapturedOutput output) {
        publishFiveTimes(new AuthenticationFailureBadCredentialsEvent(
                new TestingAuthenticationToken("bob", "expired-token"), new BadCredentialsException("")));

        assertThat(output).isEmpty();
    }

    @Test
    void lockedAccountsDoNotCount(CapturedOutput output) {
        publishFiveTimes(new AuthenticationFailureLockedEvent(PASSWORD, new LockedException("")));

        assertThat(output).isEmpty();
    }

    private void publishFiveTimes(AbstractAuthenticationFailureEvent event) {
        for (int i = 0; i < 5; i++) {
            listener.onApplicationEvent(event);
        }
    }
}
