package com.glumacplus.food_ordering.config;

import com.glumacplus.food_ordering.model.Korisnik;
import com.glumacplus.food_ordering.model.LoyaltyProgram;
import com.glumacplus.food_ordering.model.Uloga;
import com.glumacplus.food_ordering.repository.KorisnikRepository;
import com.glumacplus.food_ordering.repository.LoyaltyProgramRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Pravi prvog admina na novoj bazi, iz promenljivih okruženja.
 * <p>
 * Zašto ne kroz migraciju: lozinka bi tada bila u gitu (i hash je loša ideja
 * u javnom repou). Zašto ne kroz DataSeeder: on radi samo u profilu "dev" i
 * pravi naloge sa poznatim lozinkama kao admin123.
 * <p>
 * Radi pri svakom pokretanju, ali pravi admina samo ako su postavljene obe
 * promenljive ({@code ADMIN_EMAIL} i {@code ADMIN_LOZINKA}) i u bazi još nema
 * nijednog admina. Posle prvog pokretanja promenljive mogu (i treba) da se
 * obrišu sa hostinga; admin ostaje u bazi.
 *
 * @author Nikola Dukić
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private static final int MIN_DUZINA_LOZINKE = 12;

    private final KorisnikRepository korisnikRepository;
    private final LoyaltyProgramRepository loyaltyProgramRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String lozinka;

    public AdminBootstrap(KorisnikRepository korisnikRepository,
                          LoyaltyProgramRepository loyaltyProgramRepository,
                          PasswordEncoder passwordEncoder,
                          @Value("${ADMIN_EMAIL:}") String email,
                          @Value("${ADMIN_LOZINKA:}") String lozinka) {
        this.korisnikRepository = korisnikRepository;
        this.loyaltyProgramRepository = loyaltyProgramRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email.trim();
        this.lozinka = lozinka;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isEmpty() || lozinka.isEmpty()) {
            return;
        }
        if (korisnikRepository.existsByUloga(Uloga.ADMIN)) {
            log.info("Admin već postoji, ADMIN_EMAIL i ADMIN_LOZINKA se ne koriste i mogu da se obrišu.");
            return;
        }
        // Admin lozinka štiti ceo panel, pa je prag viši od 8 koliko traži registracija.
        if (lozinka.length() < MIN_DUZINA_LOZINKE) {
            throw new IllegalStateException(
                    "ADMIN_LOZINKA mora imati bar " + MIN_DUZINA_LOZINKE + " znakova.");
        }
        if (korisnikRepository.existsByEmail(email)) {
            throw new IllegalStateException(
                    "Korisnik sa ADMIN_EMAIL već postoji, a nije admin. Promeni mu ulogu ili uzmi drugi email.");
        }

        // Nova zvezda dolazi iz migracije V23, pa na ispravnoj bazi uvek postoji.
        LoyaltyProgram pocetniNivo = loyaltyProgramRepository.findByNivo("Nova zvezda")
                .orElseThrow(() -> new IllegalStateException("Loyalty nivo 'Nova zvezda' ne postoji."));

        Korisnik admin = new Korisnik("Admin", email, passwordEncoder.encode(lozinka), 0, Uloga.ADMIN);
        admin.setLoyaltyProgram(pocetniNivo);
        korisnikRepository.save(admin);

        // U log ide samo email, nikad lozinka.
        log.info("Napravljen prvi admin: {}", email);
    }
}
