package com.glumacplus.food_ordering;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Proverava da se cela aplikacija podiže: sve migracije prolaze od prazne
 * baze, entiteti se poklapaju sa šemom i svi beanovi se uspešno prave.
 * <p>
 * Profil "test" znači da se ne pokreće DataSeeder (on je samo za "dev"), a
 * baza je Postgres iz {@link TestcontainersConfiguration}, ne Neon.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class FoodOrderingApplicationTests {

	@Test
	void contextLoads() {
	}

}
