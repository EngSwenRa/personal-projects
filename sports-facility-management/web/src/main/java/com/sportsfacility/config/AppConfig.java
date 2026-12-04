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

/** Defines the infrastructure beans of the application: clock, data store, ticket signer and message source. */
@Configuration
public class AppConfig {
    static final int MIN_SECRET_LENGTH = 32;

    /**
     * Provides the application clock in the Asia/Riyadh time zone.
     *
     * @return a system clock for Asia/Riyadh
     */
    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Asia/Riyadh"));
    }

    /**
     * Opens the file-backed data store in the configured data directory.
     *
     * @param properties the application properties
     * @return the loaded data store
     */
    @Bean
    DataStore dataStore(AppProperties properties) {
        return new DataStore(Path.of(properties.dataDir()));
    }

    /**
     * Creates the component that signs and verifies tickets.
     *
     * @param properties the application properties, used to obtain the signing secret
     * @param store the data store in which verified reservations are looked up
     * @return the ticket signer
     */
    @Bean
    TicketSigner ticketSigner(AppProperties properties, DataStore store) {
        return new TicketSigner(ticketSecret(properties), store);
    }

    /**
     * Resolves the ticket signing secret. A configured secret (stripped of surrounding white space) is used if
     * present. Outside demo mode it must be supplied. In demo mode without one, a random secret is generated once,
     * saved Base64 encoded as {@code ticket.secret} in the data directory and reused afterwards.
     *
     * @param properties the application properties
     * @return the secret, at least {@value #MIN_SECRET_LENGTH} characters long
     * @throws IllegalStateException if the secret is missing where required or too short, or if the secret file is
     *     corrupt or cannot be read or written
     */
    static String ticketSecret(AppProperties properties) {
        String secret = properties.ticketSecret().strip();
        // A secret that was supplied is validated even in demo mode; it is never silently replaced.
        if (!secret.isEmpty() || !properties.demoMode()) {
            if (secret.length() < MIN_SECRET_LENGTH) {
                throw new IllegalStateException("TICKET_SECRET must be set to at least " + MIN_SECRET_LENGTH
                        + " characters (required unless DEMO_MODE=true)");
            }
            return secret;
        }
        Path file = Path.of(properties.dataDir(), "ticket.secret");
        try {
            // Written atomically so that an interrupted start cannot leave half a secret behind.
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

    /**
     * Loads the translated texts from the {@code i18n/messages} bundles as UTF-8, without falling back to the system
     * locale.
     *
     * @return the message source
     */
    @Bean
    MessageSource messageSource() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("i18n/messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        return source;
    }
}
