package com.tf.event_catalog_service;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Starts a throwaway Postgres, so tests never touch your local catalog_db. Needs Docker. */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfig {

    @Bean
    @ServiceConnection   // points spring.datasource at the container
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:16");
    }
}
