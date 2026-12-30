package com.glumacplus.food_ordering.model;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KorisnikTest {

    Korisnik k;

    @BeforeEach
    void setUp() {
        k = new Korisnik();
    }

    @AfterEach
    void tearDown() {
        k = null;
    }

    @Test
    void testKonstruktor() {
        Korisnik noviK = new Korisnik("Nikola Dukić", "nikola@gmail.com", "lozinka123", Uloga.KORISNIK);

        assertEquals("Nikola Dukić", noviK.getIme());
        assertEquals("nikola@gmail.com", noviK.getEmail());
        assertEquals("lozinka123", noviK.getLozinka());
        assertEquals(Uloga.KORISNIK, noviK.getUloga());
    }

    @Test
    void testSetIme() {
        k.setIme("Nikola");
        assertEquals("Nikola", k.getIme());
    }

    @Test
    void testSetImeNullBacaIzuzetak() {
        assertThrows(IllegalArgumentException.class, () -> k.setIme(null));
    }

    @Test
    void testSetImePraznoBacaIzuzetak() {
        assertThrows(IllegalArgumentException.class, () -> k.setIme("   "));
    }

    @Test
    void testSetEmail() {
        k.setEmail("nikola@gmail.com");
        assertEquals("nikola@gmail.com", k.getEmail());
    }

    @Test
    void testSetEmailNullBacaIzuzetak() {
        assertThrows(IllegalArgumentException.class, () -> k.setEmail(null));
    }

    @Test
    void testSetEmailPrazanBacaIzuzetak() {
        assertThrows(IllegalArgumentException.class, () -> k.setEmail(""));
    }

    @Test
    void testSetLozinka() {
        k.setLozinka("lozinka123");
        assertEquals("lozinka123", k.getLozinka());
    }

    @Test
    void testSetLozinkaNullBacaIzuzetak() {
        assertThrows(IllegalArgumentException.class, () -> k.setLozinka(null));
    }

    @Test
    void testSetUloga() {
        k.setUloga(Uloga.ZAPOSLENI);
        assertEquals(Uloga.ZAPOSLENI, k.getUloga());
    }

    @Test
    void testSetUlogaNullBacaIzuzetak() {
        assertThrows(IllegalArgumentException.class, () -> k.setUloga(null));
    }
}
