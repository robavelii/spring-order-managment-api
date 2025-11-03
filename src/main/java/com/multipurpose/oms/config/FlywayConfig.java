package com.multipurpose.oms.config;

import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FlywayConfig {

    @Bean
    public FlywayMigrationStrategy flywayMigrationStrategy() {
        return flyway -> {
            // Clean up any existing locks
            try {
                flyway.repair();
            } catch (Exception e) {
                // Ignore repair errors
            }
            
            // Run migration
            flyway.migrate();
        };
    }
}