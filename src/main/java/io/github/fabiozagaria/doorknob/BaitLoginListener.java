package io.github.fabiozagaria.doorknob;

import org.springframework.context.ApplicationListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.core.Authentication;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Reports failed logins that use a bait password. These events also carry the mistyped passwords
 * of real users: a password must never be logged, stored or passed on from here.
 */
class BaitLoginListener implements ApplicationListener<AbstractAuthenticationFailureEvent> {

    private final Baits baits;

    private final TrapLogger trapLogger;

    BaitLoginListener(Baits baits, TrapLogger trapLogger) {
        this.baits = baits;
        this.trapLogger = trapLogger;
    }

    @Override
    public void onApplicationEvent(AbstractAuthenticationFailureEvent event) {
        Authentication login = event.getAuthentication();
        if (login.getCredentials() instanceof String password) {
            baits.findId(password).ifPresent(bait -> trapLogger.baitUsed(currentIp(), bait, login.getName()));
        }
    }

    /** Returns {@code null} when the login does not come from a web request. */
    private static String currentIp() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest().getRemoteAddr() : null;
    }
}
