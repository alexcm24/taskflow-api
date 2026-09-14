package com.alexcanizares.taskflow;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Starts a throwaway PostgreSQL container for tests that load the full
 * application context. {@link ServiceConnection} points the datasource at it,
 * and Flyway builds the schema exactly as it does in production.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgresContainer() {
        // Same major version as docker-compose.yml and CI
        return new PostgreSQLContainer<>(DockerImageName.parse("postgres:15-alpine"));
    }
}
