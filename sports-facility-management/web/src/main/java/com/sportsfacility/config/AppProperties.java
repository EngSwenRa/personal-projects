package com.sportsfacility.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app")
public record AppProperties(@DefaultValue("data") String dataDir, @DefaultValue("false") boolean demoMode,
        @DefaultValue("") String ticketSecret, @DefaultValue("") String adminEmail,
        @DefaultValue("") String adminPassword, @DefaultValue("") String baseUrl) {
}
