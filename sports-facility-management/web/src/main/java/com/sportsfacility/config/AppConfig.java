package com.sportsfacility.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.ZoneId;
import java.util.Base64;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;

import com.sportsfacility.service.TicketSigner;
import com.sportsfacility.store.AtomicFileWriter;
import com.sportsfacility.store.DataStore;

@Configuration
public class AppConfig {
    static final int MIN_SECRET_LENGTH = 32;

    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Asia/Riyadh"));
    }

    @Bean
    DataStore dataStore(AppProperties properties) {
        return new DataStore(Path.of(properties.dataDir()));
    }

    @Bean
    TicketSigner ticketSigner(AppProperties properties, DataStore store) {
        return new TicketSigner(ticketSecret(properties), store);
    }

    /** Outside demo mode the secret must be supplied. In demo mode a random one is kept in the data directory. */
    static String ticketSecret(AppProperties properties) {
        String secret = properties.ticketSecret().strip();
        if (!secret.isEmpty() || !properties.demoMode()) {
            if (secret.length() < MIN_SECRET_LENGTH) {
                throw new IllegalStateException("TICKET_SECRET must be set to at least " + MIN_SECRET_LENGTH
                        + " characters (required unless DEMO_MODE=true)");
            }
            return secret;
        }
        Path file = Path.of(properties.dataDir(), "ticket.secret");
        try {
            if (Files.notExists(file)) {
                byte[] random = new byte[32];
                new SecureRandom().nextBytes(random);
                new AtomicFileWriter().write(file,
                        Base64.getEncoder().encode(random));
            }
            String stored = Files.readString(file, StandardCharsets.US_ASCII).strip();
            if (stored.length() < MIN_SECRET_LENGTH) {
                throw new IllegalStateException("Corrupt secret file " + file);
            }
            return stored;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot prepare " + file, e);
        }
    }

    @Bean
    MessageSource messageSource() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("i18n/messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        return source;
    }
}
