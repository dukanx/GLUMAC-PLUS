package com.glumacplus.food_ordering.security;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class TokenBucketTest {

    @Test
    void testPunaKofaPustaKapacitetZahtevaPaOdbija() {
        TokenBucket kofa = new TokenBucket(3, Duration.ofMinutes(1), 0);

        assertTrue(kofa.pokusajUzmi(0));
        assertTrue(kofa.pokusajUzmi(0));
        assertTrue(kofa.pokusajUzmi(0));
        assertFalse(kofa.pokusajUzmi(0));
    }

    @Test
    void testZetoniSeVracajuRavnomerno() {
        // 3 žetona za 60 s = jedan žeton na svakih 20 s.
        TokenBucket kofa = new TokenBucket(3, Duration.ofSeconds(60), 0);
        for (int i = 0; i < 3; i++) {
            kofa.pokusajUzmi(0);
        }

        assertFalse(kofa.pokusajUzmi(19_999));
        assertTrue(kofa.pokusajUzmi(20_000));
        assertFalse(kofa.pokusajUzmi(20_000));
    }

    @Test
    void testKofaSeNePuniPrekoKapaciteta() {
        TokenBucket kofa = new TokenBucket(2, Duration.ofSeconds(10), 0);

        // Sat ide sat vremena unapred, ali u kofu i dalje staju samo 2 žetona.
        long kasnije = Duration.ofHours(1).toMillis();
        assertTrue(kofa.pokusajUzmi(kasnije));
        assertTrue(kofa.pokusajUzmi(kasnije));
        assertFalse(kofa.pokusajUzmi(kasnije));
    }

    @Test
    void testMilisekundiDoSledecegZetona() {
        TokenBucket kofa = new TokenBucket(1, Duration.ofSeconds(10), 0);
        assertEquals(0, kofa.milisekundiDoSledecegZetona(0));

        kofa.pokusajUzmi(0);

        assertEquals(10_000, kofa.milisekundiDoSledecegZetona(0));
        assertEquals(4_000, kofa.milisekundiDoSledecegZetona(6_000));
    }

    @Test
    void testJePuna() {
        TokenBucket kofa = new TokenBucket(2, Duration.ofSeconds(10), 0);
        assertTrue(kofa.jePuna(0));

        kofa.pokusajUzmi(0);

        assertFalse(kofa.jePuna(0));
        assertTrue(kofa.jePuna(5_000));
    }

    @Test
    void testNeispravanKapacitetBacaIzuzetak() {
        assertThrows(IllegalArgumentException.class,
                () -> new TokenBucket(0, Duration.ofSeconds(1), 0));
        assertThrows(IllegalArgumentException.class,
                () -> new TokenBucket(1, Duration.ZERO, 0));
    }
}
