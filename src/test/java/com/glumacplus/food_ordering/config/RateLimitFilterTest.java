package com.glumacplus.food_ordering.config;

import com.glumacplus.food_ordering.PomerljiviSat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test bez Springa: filter pravimo ručno, a zahteve i odgovore glume
 * Mock objekti iz spring-test. MockFilterChain pamti da li je zahtev pušten
 * dalje (getRequest() nije null).
 */
class RateLimitFilterTest {

    private PomerljiviSat sat;
    private RateLimitFilter filter;

    @BeforeEach
    void setUp() {
        sat = new PomerljiviSat(Instant.parse("2026-12-18T12:00:00Z"));
        // 3 pokušaja odjednom, kofa se puni za 60 s (jedan žeton na 20 s).
        filter = new RateLimitFilter(sat, 3, 60, "");
    }

    private MockHttpServletRequest zahtev(String metoda, String putanja, String ip) {
        MockHttpServletRequest req = new MockHttpServletRequest(metoda, putanja);
        req.setRemoteAddr(ip);
        return req;
    }

    /** Pošalje zahtev kroz filter i vrati odgovor. */
    private MockHttpServletResponse posalji(MockHttpServletRequest req, MockFilterChain lanac) throws Exception {
        MockHttpServletResponse res = new MockHttpServletResponse();
        filter.doFilter(req, res, lanac);
        return res;
    }

    @Test
    void testPosleKapacitetaVraca429SaRetryAfter() throws Exception {
        for (int i = 0; i < 3; i++) {
            MockFilterChain lanac = new MockFilterChain();
            posalji(zahtev("POST", "/api/auth/login", "1.1.1.1"), lanac);
            assertNotNull(lanac.getRequest(), "zahtev " + (i + 1) + " treba da prođe");
        }

        MockFilterChain lanac = new MockFilterChain();
        MockHttpServletResponse res = posalji(zahtev("POST", "/api/auth/login", "1.1.1.1"), lanac);

        assertNull(lanac.getRequest(), "četvrti zahtev ne sme da stigne do kontrolera");
        assertEquals(429, res.getStatus());
        assertEquals("20", res.getHeader("Retry-After"));
        assertTrue(res.getContentAsString().contains("\"status\":429"));
    }

    @Test
    void testPosleCekanjaOpetPusta() throws Exception {
        for (int i = 0; i < 3; i++) {
            posalji(zahtev("POST", "/api/auth/login", "1.1.1.1"), new MockFilterChain());
        }

        sat.pomeri(Duration.ofSeconds(20));
        MockFilterChain lanac = new MockFilterChain();
        posalji(zahtev("POST", "/api/auth/login", "1.1.1.1"), lanac);

        assertNotNull(lanac.getRequest());
    }

    @Test
    void testRazliciteAdreseImajuRazliciteKofe() throws Exception {
        for (int i = 0; i < 3; i++) {
            posalji(zahtev("POST", "/api/auth/login", "1.1.1.1"), new MockFilterChain());
        }

        MockFilterChain lanac = new MockFilterChain();
        posalji(zahtev("POST", "/api/auth/login", "2.2.2.2"), lanac);

        assertNotNull(lanac.getRequest());
    }

    @Test
    void testPrijavaIRegistracijaImajuOdvojeneKofe() throws Exception {
        for (int i = 0; i < 3; i++) {
            posalji(zahtev("POST", "/api/auth/login", "1.1.1.1"), new MockFilterChain());
        }

        MockFilterChain lanac = new MockFilterChain();
        posalji(zahtev("POST", "/api/korisnici", "1.1.1.1"), lanac);

        assertNotNull(lanac.getRequest());
    }

    @Test
    void testOstaliZahteviSeNeOgranicavaju() throws Exception {
        for (int i = 0; i < 10; i++) {
            MockFilterChain meni = new MockFilterChain();
            posalji(zahtev("GET", "/api/proizvodi", "1.1.1.1"), meni);
            assertNotNull(meni.getRequest());

            // GET na /api/korisnici je druga stvar od registracije (POST).
            MockFilterChain lista = new MockFilterChain();
            posalji(zahtev("GET", "/api/korisnici", "1.1.1.1"), lista);
            assertNotNull(lista.getRequest());
        }
        assertEquals(0, filter.brojKofa());
    }

    @Test
    void testAdresaIzZaglavljaKadJePodeseno() {
        RateLimitFilter izaProxyja = new RateLimitFilter(sat, 3, 60, "X-Real-IP");
        MockHttpServletRequest req = zahtev("POST", "/api/auth/login", "10.0.0.1");
        req.addHeader("X-Real-IP", "93.86.1.2");

        assertEquals("93.86.1.2", izaProxyja.ipAdresa(req));
    }

    @Test
    void testListaAdresaUzimaPrvu() {
        RateLimitFilter izaProxyja = new RateLimitFilter(sat, 3, 60, "X-Forwarded-For");
        MockHttpServletRequest req = zahtev("POST", "/api/auth/login", "10.0.0.1");
        req.addHeader("X-Forwarded-For", "93.86.1.2, 10.0.0.5");

        assertEquals("93.86.1.2", izaProxyja.ipAdresa(req));
    }

    @Test
    void testBezZaglavljaKoristiAdresuVeze() {
        RateLimitFilter izaProxyja = new RateLimitFilter(sat, 3, 60, "X-Real-IP");

        assertEquals("10.0.0.1", izaProxyja.ipAdresa(zahtev("POST", "/api/auth/login", "10.0.0.1")));
    }

    @Test
    void testCiscenjeBrisePuneKofe() throws Exception {
        posalji(zahtev("POST", "/api/auth/login", "1.1.1.1"), new MockFilterChain());
        assertEquals(1, filter.brojKofa());

        filter.ocistiPuneKofe();
        assertEquals(1, filter.brojKofa(), "kofa nije puna, ostaje");

        sat.pomeri(Duration.ofSeconds(20));
        filter.ocistiPuneKofe();
        assertEquals(0, filter.brojKofa());
    }
}
