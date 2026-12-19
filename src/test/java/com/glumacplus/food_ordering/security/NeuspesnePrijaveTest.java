package com.glumacplus.food_ordering.security;

import com.glumacplus.food_ordering.PomerljiviSat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class NeuspesnePrijaveTest {

    private PomerljiviSat sat;
    private NeuspesnePrijave prijave;

    @BeforeEach
    void setUp() {
        sat = new PomerljiviSat(Instant.parse("2026-12-18T12:00:00Z"));
        prijave = new NeuspesnePrijave(sat, 3, 15);
    }

    @Test
    void testIspodLimitaNijeZakljucano() {
        prijave.zabeleziNeuspeh("pera@gmail.com");
        prijave.zabeleziNeuspeh("pera@gmail.com");

        assertEquals(0, prijave.minutaDoOtkljucavanja("pera@gmail.com"));
    }

    @Test
    void testNaLimituJeZakljucanoDoKrajaProzora() {
        for (int i = 0; i < 3; i++) {
            prijave.zabeleziNeuspeh("pera@gmail.com");
        }
        assertEquals(15, prijave.minutaDoOtkljucavanja("pera@gmail.com"));

        sat.pomeri(Duration.ofMinutes(10));
        assertEquals(5, prijave.minutaDoOtkljucavanja("pera@gmail.com"));

        sat.pomeri(Duration.ofMinutes(5));
        assertEquals(0, prijave.minutaDoOtkljucavanja("pera@gmail.com"));
    }

    @Test
    void testPosleProzoraBrojanjeKreceIspocetka() {
        prijave.zabeleziNeuspeh("pera@gmail.com");
        prijave.zabeleziNeuspeh("pera@gmail.com");

        sat.pomeri(Duration.ofMinutes(16));
        prijave.zabeleziNeuspeh("pera@gmail.com");

        assertEquals(0, prijave.minutaDoOtkljucavanja("pera@gmail.com"));
    }

    @Test
    void testResetPosleUspesnePrijave() {
        prijave.zabeleziNeuspeh("pera@gmail.com");
        prijave.zabeleziNeuspeh("pera@gmail.com");
        prijave.resetuj("pera@gmail.com");
        prijave.zabeleziNeuspeh("pera@gmail.com");
        prijave.zabeleziNeuspeh("pera@gmail.com");

        assertEquals(0, prijave.minutaDoOtkljucavanja("pera@gmail.com"));
    }

    @Test
    void testVelikaSlovaIRazmaciSuIstaAdresa() {
        prijave.zabeleziNeuspeh("Pera@Gmail.com");
        prijave.zabeleziNeuspeh(" pera@gmail.com ");
        prijave.zabeleziNeuspeh("PERA@GMAIL.COM");

        assertTrue(prijave.minutaDoOtkljucavanja("pera@gmail.com") > 0);
    }

    @Test
    void testRazliciteAdreseSeBrojeOdvojeno() {
        for (int i = 0; i < 3; i++) {
            prijave.zabeleziNeuspeh("pera@gmail.com");
        }

        assertEquals(0, prijave.minutaDoOtkljucavanja("mika@gmail.com"));
    }

    @Test
    void testCiscenjeBriseIstekleZapise() {
        for (int i = 0; i < 3; i++) {
            prijave.zabeleziNeuspeh("pera@gmail.com");
        }
        sat.pomeri(Duration.ofMinutes(15));
        prijave.ocistiIstekle();
        sat.pomeri(Duration.ofMinutes(-15));

        // Zapis je obrisan, pa ni vraćanje sata unazad ne vraća zaključavanje.
        assertEquals(0, prijave.minutaDoOtkljucavanja("pera@gmail.com"));
    }
}
