package io.github.fabiozagaria.doorknob;

import jakarta.servlet.DispatcherType;

import java.time.InstantSource;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication.Type;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;

/** Activates the traps in servlet web applications, unless {@code doorknob.enabled=false}. */
@AutoConfiguration(afterName = "org.springframework.boot.actuate.autoconfigure.env.EnvironmentEndpointAutoConfiguration")
@ConditionalOnWebApplication(type = Type.SERVLET)
@ConditionalOnBooleanProperty(name = "doorknob.enabled", matchIfMissing = true)
public class DoorknobAutoConfiguration {

    /**
     * Lower numbers run first and Spring Security's default is -100. Running before it lets the
     * trap answer even when the application requires a login.
     */
    static final int FILTER_ORDER = -200;

    /** Spring Boot creates it only when {@code /actuator/env} is published on the web. */
    private static final String REAL_ENV_PAGE = "org.springframework.boot.actuate.env.EnvironmentEndpointWebExtension";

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
    @ConditionalOnBooleanProperty(name = "doorknob.traps.env-file", matchIfMissing = true)
    Trap doorknobEnvFileTrap() {
        return Trap.ENV_FILE;
    }

    /** Steps aside when the application really publishes that page, or the trap would hide it. */
    @Bean
    @ConditionalOnBooleanProperty(name = "doorknob.traps.actuator-env", matchIfMissing = true)
    @ConditionalOnMissingBean(type = REAL_ENV_PAGE)
    Trap doorknobActuatorEnvTrap() {
        return Trap.ACTUATOR_ENV;
    }

    @Bean
    @ConditionalOnBooleanProperty(name = "doorknob.traps.git-config", matchIfMissing = true)
    Trap doorknobGitConfigTrap() {
        return Trap.GIT_CONFIG;
    }

    @Bean
    @ConditionalOnBooleanProperty(name = "doorknob.traps.wp-login", matchIfMissing = true)
    Trap doorknobWpLoginTrap() {
        return Trap.WP_LOGIN;
    }

    @Bean
    FilterRegistrationBean<TrapFilter> doorknobTrapFilter(ObjectProvider<Trap> traps, Baits baits,
            TrapLogger trapLogger, Suspects suspects) {
        FilterRegistrationBean<TrapFilter> registration = new FilterRegistrationBean<>(
                new TrapFilter(traps.stream().toList(), baits, trapLogger, suspects));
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
