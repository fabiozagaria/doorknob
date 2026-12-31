package io.github.fabiozagaria.doorknob;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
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
    void worksWithoutSpringSecurity() {
        new WebApplicationContextRunner().withConfiguration(DOORKNOB)
                .withClassLoader(new FilteredClassLoader("org.springframework.security"))
                .run(context -> assertThat(context).hasNotFailed()
                        .hasBean("doorknobTrapFilter")
                        .doesNotHaveBean(BaitLoginListener.class));
    }

    @Test
    void configuredSecretSurvivesARestart() {
        WebApplicationContextRunner runner = new WebApplicationContextRunner().withConfiguration(DOORKNOB)
                .withPropertyValues("doorknob.secret=0123456789abcdef0123456789abcdef");

        runner.run(first -> {
            String password = first.getBean(Baits.class).passwordFor("203.0.113.7");
            runner.run(second -> assertThat(second.getBean(Baits.class).findId(password)).isPresent());
        });
    }

    @Test
    void worksWithoutActuator() {
        new WebApplicationContextRunner().withConfiguration(DOORKNOB)
                .withClassLoader(new FilteredClassLoader("org.springframework.boot.actuate"))
                .run(context -> assertThat(context).hasNotFailed().getBeans(Trap.class).hasSize(4));
    }

    @ParameterizedTest
    @CsvSource({ "env-file, /.env", "actuator-env, /actuator/env", "git-config, /.git/config",
            "wp-login, /wp-login.php" })
    void everySwitchTurnsOffOnlyItsOwnTrap(String name, String path) {
        new WebApplicationContextRunner().withConfiguration(DOORKNOB)
                .withPropertyValues("doorknob.traps." + name + "=false")
                .run(context -> assertThat(context.getBeansOfType(Trap.class).values())
                        .extracting(Trap::path).hasSize(3).doesNotContain(path));
    }

    @Test
    void allTrapsCanBeTurnedOff() {
        new WebApplicationContextRunner().withConfiguration(DOORKNOB)
                .withPropertyValues("doorknob.traps.env-file=false", "doorknob.traps.actuator-env=false",
                        "doorknob.traps.git-config=false", "doorknob.traps.wp-login=false")
                .run(context -> assertThat(context).hasNotFailed().doesNotHaveBean(Trap.class));
    }

    @Test
    void staysOutOfNonWebApplications() {
        new ApplicationContextRunner().withConfiguration(DOORKNOB)
                .run(context -> assertThat(context).hasNotFailed().doesNotHaveBean("doorknobTrapFilter"));
    }
}
