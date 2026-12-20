package com.glumacplus.food_ordering;

import com.glumacplus.food_ordering.model.Uloga;
import com.glumacplus.food_ordering.repository.KorisnikRepository;
import com.glumacplus.food_ordering.repository.LoyaltyProgramRepository;
import com.glumacplus.food_ordering.repository.RadnoVremeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Nova baza, samo migracije (bez DataSeedera, jer je profil "test"), plus
 * ADMIN_EMAIL i ADMIN_LOZINKA kao na hostingu. Ovo je ista situacija kao prvo
 * pokretanje u produkciji.
 */
@SpringBootTest(properties = {
        "ADMIN_EMAIL=admin-test@glumac.rs",
        "ADMIN_LOZINKA=test-lozinka-dovoljno-duga"
})
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class PocetniPodaciTest {

    @Autowired
    LoyaltyProgramRepository loyaltyProgramRepository;

    @Autowired
    RadnoVremeRepository radnoVremeRepository;

    @Autowired
    KorisnikRepository korisnikRepository;

    @Test
    void testMigracijaPraviCetiriLoyaltyNivoa() {
        assertEquals(4, loyaltyProgramRepository.count());
        assertTrue(loyaltyProgramRepository.findByNivo("Nova zvezda").isPresent(),
                "bez ovog nivoa registracija pada");
    }

    @Test
    void testMigracijaPraviRadnoVremeZaSvihSedamDana() {
        assertEquals(7, radnoVremeRepository.count());
    }

    @Test
    void testPrviAdminJeNapravljenIzPromenljivih() {
        assertTrue(korisnikRepository.existsByUloga(Uloga.ADMIN));
        assertTrue(korisnikRepository.findByEmail("admin-test@glumac.rs").isPresent());
    }
}
