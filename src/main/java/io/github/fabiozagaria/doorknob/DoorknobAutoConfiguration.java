package io.github.fabiozagaria.doorknob;

import jakarta.servlet.DispatcherType;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication.Type;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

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
    FilterRegistrationBean<TrapFilter> doorknobTrapFilter() {
        FilterRegistrationBean<TrapFilter> registration = new FilterRegistrationBean<>(
                new TrapFilter(new TrapLogger()));
        registration.setOrder(FILTER_ORDER);
        registration.setDispatcherTypes(DispatcherType.REQUEST);
        return registration;
    }
}
