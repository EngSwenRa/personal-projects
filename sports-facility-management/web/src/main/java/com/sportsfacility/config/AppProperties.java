package com.sportsfacility.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings bound from the {@code app.*} configuration properties.
 *
 * @param dataDir directory that holds the JSON data files, {@code data} by default
 * @param demoMode whether demo accounts and sample data are enabled, {@code false} by default
 * @param ticketSecret secret used to sign tickets, empty if not configured
 * @param adminEmail address of the administrator to create or update at start-up, empty if none
 * @param adminPassword password of that administrator, empty if none
 * @param baseUrl public address written into verification links, empty to derive it from the request
 */
@ConfigurationProperties("app")
public record AppProperties(@DefaultValue("data") String dataDir, @DefaultValue("false") boolean demoMode,
        @DefaultValue("") String ticketSecret, @DefaultValue("") String adminEmail,
        @DefaultValue("") String adminPassword, @DefaultValue("") String baseUrl) {
}
