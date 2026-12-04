package com.sportsfacility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.core.userdetails.UserDetailsService;

import com.sportsfacility.config.StartupSeeder;
import com.sportsfacility.domain.Role;
import com.sportsfacility.service.AccountService;
import com.sportsfacility.service.BookingService;

class StartupTest {
    @TempDir
    Path directory;

    private ConfigurableApplicationContext start(String... properties) {
        String[] arguments = new String[properties.length + 1];
        arguments[0] = "--app.data-dir=" + directory;
        for (int i = 0; i < properties.length; i++) {
            arguments[i + 1] = "--" + properties[i];
        }
        return new SpringApplicationBuilder(SportsFacilityApplication.class).web(WebApplicationType.SERVLET)
                .run(concat(arguments, "--server.port=0"));
    }

    private static String[] concat(String[] first, String last) {
        String[] all = java.util.Arrays.copyOf(first, first.length + 1);
        all[first.length] = last;
        return all;
    }

    @Test
    void ticketSecretIsRequiredOutsideDemoMode() {
        assertThatThrownBy(() -> start("app.demo-mode=false", "app.ticket-secret="))
                .hasStackTraceContaining("TICKET_SECRET");
        assertThatThrownBy(() -> start("app.demo-mode=false", "app.ticket-secret=too-short"))
                .hasStackTraceContaining("TICKET_SECRET");
    }

    @Test
    void weakAdministratorPasswordStopsStartUp() {
        assertThatThrownBy(() -> start("app.demo-mode=true", "app.admin-email=a@example.com",
                "app.admin-password=short")).hasStackTraceContaining("ADMIN_PASSWORD");
    }

    @Test
    void demoModeSeedsOnceAndDemoAccountsStopWorkingAfterwards() {
        int count;
        try (var context = start("app.demo-mode=true")) {
            var accounts = context.getBean(AccountService.class);
            assertThat(accounts.findByEmail(StartupSeeder.DEMO_ADMIN_EMAIL).orElseThrow().getRole())
                    .isEqualTo(Role.ADMIN);
            count = context.getBean(BookingService.class).all().size();
            assertThat(count).isGreaterThan(40);
            assertThat(context.getBean(UserDetailsService.class)
                    .loadUserByUsername(StartupSeeder.DEMO_ADMIN_EMAIL).isEnabled()).isTrue();
        }
        try (var context = start("app.demo-mode=true")) {
            assertThat(context.getBean(BookingService.class).all()).hasSize(count);
        }
        try (var context = start("app.demo-mode=false", "app.ticket-secret=0123456789012345678901234567890123")) {
            assertThat(context.getBean(UserDetailsService.class)
                    .loadUserByUsername(StartupSeeder.DEMO_ADMIN_EMAIL).isEnabled()).isFalse();
        }
    }
}
