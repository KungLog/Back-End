package com.kunglog;

import static org.assertj.core.api.Assertions.assertThat;

import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Tag("integration")
@ActiveProfiles("test")
@SpringBootTest
@Import(PostgresStartupTest.Database.class)
class PostgresStartupTest {
    @TestConfiguration(proxyBeanMethods = false)
    static class Database {
        @Bean
        PostgreSQLContainer postgres() {
            var database = new PostgreSQLContainer("postgres:18.7-bookworm");
            database.start();
            return database;
        }

        @Bean
        DataSource dataSource(PostgreSQLContainer database) {
            var pool = new com.zaxxer.hikari.HikariDataSource();
            pool.setJdbcUrl(database.getJdbcUrl());
            pool.setUsername(database.getUsername());
            pool.setPassword(database.getPassword());
            return pool;
        }
    }

    @Test
    void postgresAndFlywayAreReady(@org.springframework.beans.factory.annotation.Autowired Flyway flyway) {
        flyway.validate();
        assertThat(flyway.info().pending()).isEmpty();
    }
}
