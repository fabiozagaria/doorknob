package io.github.fabiozagaria.doorknob;

import jakarta.servlet.DispatcherType;

import java.time.InstantSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication.Type;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;

/** Activates the traps in servlet web applications, unless {@code doorknob.enabled=false}. */
@AutoConfiguration
@ConditionalOnWebApplication(type = Type.SERVLET)
@ConditionalOnBooleanProperty(name = "doorknob.enabled", matchIfMissing = true)
public class DoorknobAutoConfiguration {

    /**
     * Lower numbers run first and Spring Security's default is -100. Running before it lets the
     * trap answer even when the application requires a login.
     */
    static final int FILTER_ORDER = -200;

    @Bean
    Baits doorknobBaits(@Value("${doorknob.secret:}") String secret) {
        return new Baits(BaitSecret.from(secret));
    }

    @Bean
    TrapLogger doorknobTrapLogger() {
        return new TrapLogger();
    }

    @Bean
    Suspects doorknobSuspects(TrapLogger trapLogger) {
        return new Suspects(trapLogger, InstantSource.system());
    }

    @Bean
    FilterRegistrationBean<TrapFilter> doorknobTrapFilter(Baits baits, TrapLogger trapLogger,
            Suspects suspects) {
        FilterRegistrationBean<TrapFilter> registration = new FilterRegistrationBean<>(
                new TrapFilter(baits, trapLogger, suspects));
        registration.setOrder(FILTER_ORDER);
        registration.setDispatcherTypes(DispatcherType.REQUEST);
        return registration;
    }

    /** Without Spring Security there are no failed logins to listen to, but the trap still works. */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(AbstractAuthenticationFailureEvent.class)
    static class LoginConfiguration {

        @Bean
        BaitLoginListener doorknobBaitLoginListener(Baits baits, TrapLogger trapLogger, Suspects suspects) {
            return new BaitLoginListener(baits, trapLogger, suspects);
        }
    }
}
