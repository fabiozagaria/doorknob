package io.github.fabiozagaria.doorknob;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

class DoorknobAutoConfigurationTest {

    private static final AutoConfigurations DOORKNOB = AutoConfigurations.of(DoorknobAutoConfiguration.class);

    @Test
    void isActiveByDefault() {
        new WebApplicationContextRunner().withConfiguration(DOORKNOB)
                .run(context -> assertThat(context).hasBean("doorknobTrapFilter"));
    }

    @Test
    void canBeSwitchedOff() {
        new WebApplicationContextRunner().withConfiguration(DOORKNOB)
                .withPropertyValues("doorknob.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean("doorknobTrapFilter"));
    }

    @Test
    void staysOutOfNonWebApplications() {
        new ApplicationContextRunner().withConfiguration(DOORKNOB)
                .run(context -> assertThat(context).hasNotFailed().doesNotHaveBean("doorknobTrapFilter"));
    }
}
