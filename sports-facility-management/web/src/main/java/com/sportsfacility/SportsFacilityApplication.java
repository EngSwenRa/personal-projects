package com.sportsfacility;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of the sports facility booking web application. Enables Spring Boot auto-configuration and scans for
 * configuration properties classes.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class SportsFacilityApplication {
    /**
     * Starts the Spring application.
     *
     * @param args command line arguments, passed on to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(SportsFacilityApplication.class, args);
    }
}
