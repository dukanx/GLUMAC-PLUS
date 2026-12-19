package com.glumacplus.food_ordering;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Baza za integracione testove: pravi Postgres u Docker kontejneru, nov za
 * svako pokretanje testova.
 * <p>
 * Zašto ovako, a ne Neon: testovi ne smeju da diraju bazu u kojoj su pravi
 * podaci, i moraju da rade i na računaru bez .env fajla (na primer u CI-ju).
 * Zašto Postgres, a ne H2: migracije su pisane za Postgres, pa bi H2 testirao
 * nešto što nikad ne ide u produkciju.
 * <p>
 * {@code @ServiceConnection} je ključni deo: Spring Boot sam pročita adresu,
 * korisnika i lozinku iz kontejnera i podesi DataSource, pa
 * {@code spring.datasource.*} iz .env fajla više ne važi u testovima.
 *
 * @author Nikola Dukić
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    /**
     * Verzija treba da bude ista kao u produkcionoj bazi (Neon konzola je
     * prikazuje na stranici projekta). Ako je tamo druga, upiši nju ovde.
     */
    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgresContainer() {
        return new PostgreSQLContainer<>(DockerImageName.parse("postgres:17-alpine"));
    }
}
