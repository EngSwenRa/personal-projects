package com.sportsfacility;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SportsFacilityApplication {
    public static void main(String[] args) {
        SpringApplication.run(SportsFacilityApplication.class, args);
    }
}
