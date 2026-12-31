package io.github.fabiozagaria.doorknob;

import java.util.Optional;

import org.springframework.context.ApplicationListener;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.core.Authentication;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Reports failed logins that use a bait password, and counts the others against known suspects. These events also carry the mistyped passwords
 * of real users: a password must never be logged, stored or passed on from here.
 */
class BaitLoginListener implements ApplicationListener<AbstractAuthenticationFailureEvent> {

    private final Baits baits;

    private final TrapLogger trapLogger;

    private final Suspects suspects;

    BaitLoginListener(Baits baits, TrapLogger trapLogger, Suspects suspects) {
        this.baits = baits;
        this.trapLogger = trapLogger;
        this.suspects = suspects;
    }

    @Override
    public void onApplicationEvent(AbstractAuthenticationFailureEvent event) {
        Authentication login = event.getAuthentication();
        String ip = currentIp();
        Optional<String> bait = login.getCredentials() instanceof String password
                ? baits.findId(password) : Optional.empty();
        if (bait.isPresent()) {
            trapLogger.baitUsed(ip, bait.get(), login.getName());
            suspects.baitUsed(ip, bait.get());
        }
        else if (isWrongPassword(event)) {
            suspects.loginFailed(ip);
        }
    }

    /**
     * Spring Security publishes the same event for an expired access token, which an application
     * may retry many times by itself, so the kind of login matters too.
     */
    private static boolean isWrongPassword(AbstractAuthenticationFailureEvent event) {
        return event instanceof AuthenticationFailureBadCredentialsEvent
                && event.getAuthentication() instanceof UsernamePasswordAuthenticationToken;
    }

    /** Returns {@code null} when the login does not come from a web request. */
    private static String currentIp() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest().getRemoteAddr() : null;
    }
}
