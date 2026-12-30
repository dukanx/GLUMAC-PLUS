package com.glumacplus.food_ordering;

import com.fasterxml.jackson.databind.JsonNode;
import com.glumacplus.food_ordering.model.*;
import com.glumacplus.food_ordering.repository.*;
import com.glumacplus.food_ordering.security.CustomUserDetailsService;
import com.glumacplus.food_ordering.service.JwtService;
import com.glumacplus.food_ordering.service.RadnoVremeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Pečat-kartica od porudžbine do gratis palačinke, preko HTTP-a i pravog
 * Postgresa. Ovde se vidi ono što Mockito ne može: da brava, {@code @Version}
 * i UNIQUE ne daju dva pečata ni dve gratis palačinke kad zahtevi stignu
 * u istom trenutku.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class KarticaIntegracioniTest {

    private static final int BROJ_NITI = 6;

    @Autowired TestRestTemplate rest;
    @Autowired PorudzbinaRepository porudzbinaRepo;
    @Autowired ProizvodRepository proizvodRepo;
    @Autowired KorisnikRepository korisnikRepo;
    @Autowired LoyaltyProgramRepository loyaltyRepo;
    @Autowired PecatRepository pecatRepo;
    @Autowired CustomUserDetailsService userDetailsService;
    @Autowired JwtService jwtService;

    @MockitoBean RadnoVremeService radnoVremeService;

    private Korisnik gost;
    private Korisnik radnik;
    private Long palacinka;   // 600, može gratis
    private Long skupa;       // 800, preko granice
    private Long dodatak;     // 120

    @BeforeEach
    void setUp() {
        when(radnoVremeService.jeOtvorenoSada()).thenReturn(true);
        gost = korisnik(Uloga.KORISNIK);
        radnik = korisnik(Uloga.ZAPOSLENI);
        palacinka = proizvod("Slatke", "600");
        skupa = proizvod("Slane", "800");
        dodatak = proizvod("Dodaci", "120");
    }

    @Test
    void petPorudzbinaPuniKarticuAGratisJePrazni() {
        for (int i = 0; i < 5; i++) {
            preuzmi(naruci(stavka(palacinka, false)));
        }
        proveriKarticu(0, 1);

        JsonNode gratis = naruci(stavka(palacinka, true), stavka(palacinka, false));

        assertEquals(1200, gratis.get("originalnaCena").asInt());
        assertEquals(600, gratis.get("ukupanIznos").asInt());
        assertTrue(gratis.get("stavke").get(0).get("gratis").asBoolean());
        proveriKarticu(0, 0);

        // Plaćenih 600 u istoj porudžbini donosi prvi pečat nove kartice.
        preuzmi(gratis);
        proveriKarticu(1, 0);
    }

    @Test
    void dodaciNaGratisPalacinkiSePlacaju() {
        dodajPecate(5);

        JsonNode p = naruci("{\"proizvodId\":" + palacinka + ",\"kolicina\":1,\"gratis\":true,"
                + "\"dodaci\":[{\"proizvodId\":" + dodatak + ",\"kolicina\":1}]}");

        assertEquals(120, p.get("ukupanIznos").asInt());
    }

    /** Porudžbina sa samo gratis palačinkom je 0 RSD i ne donosi pečat. */
    @Test
    void samoGratisPalacinkaJeNulaIBezPecata() {
        dodajPecate(5);

        JsonNode p = naruci(stavka(palacinka, true));

        assertEquals(0, p.get("ukupanIznos").asInt());
        preuzmi(p);
        proveriKarticu(0, 0);
    }

    @Test
    void otkazivanjeVracaPotrosenePecate() {
        dodajPecate(6);

        JsonNode kupacOtkazuje = naruci(stavka(palacinka, true));
        proveriKarticu(1, 0);
        assertEquals(HttpStatus.NO_CONTENT, posalji(HttpMethod.POST,
                "/api/porudzbine/" + kupacOtkazuje.get("porudzbinaId").asLong() + "/otkazi", null, gost).getStatusCode());
        proveriKarticu(1, 1);

        JsonNode radnikOtkazuje = naruci(stavka(palacinka, true));
        proveriKarticu(1, 0);
        status(radnikOtkazuje, StatusPorudzbine.OTKAZANA);
        proveriKarticu(1, 1);
    }

    @Test
    void neispravanGratisSeOdbijaINistaNeOstaje() {
        assertEquals(HttpStatus.CONFLICT, pokusaj(stavka(palacinka, true)).getStatusCode(), "kartica nije puna");
        assertEquals(0, porudzbinaRepo.findByKorisnik_Id(gost.getId(),
                org.springframework.data.domain.Pageable.unpaged()).getTotalElements(), "porudžbina ne sme da ostane");

        dodajPecate(10);
        assertEquals(HttpStatus.BAD_REQUEST, pokusaj(stavka(skupa, true)).getStatusCode(), "preko granice");
        assertEquals(HttpStatus.BAD_REQUEST,
                pokusaj(stavka(palacinka, true), stavka(palacinka, true)).getStatusCode(), "dve gratis");
        proveriKarticu(0, 2);
    }

    /** Dupli dodir na „Preuzeto": jedan prolazi, ostali su 409 (ne 500), a pečat je jedan. */
    @Test
    void istovremenoPreuzetoDajeJedanPecat() throws Exception {
        long id = naruci(stavka(palacinka, false)).get("porudzbinaId").asLong();
        spremi(id);

        List<HttpStatusCode> kodovi = istovremeno(() -> posalji(HttpMethod.PATCH,
                "/api/porudzbine/" + id + "/status?status=REALIZOVANA", null, radnik));

        assertTrue(kodovi.stream().allMatch(k -> k == HttpStatus.OK || k == HttpStatus.CONFLICT), kodovi.toString());
        proveriKarticu(1, 0);
    }

    /** Pet pečata, više istovremenih porudžbina sa gratis palačinkom: prolazi samo jedna. */
    @Test
    void istaKarticaNeMozeDvaputUIstomTrenutku() throws Exception {
        dodajPecate(5);

        List<HttpStatusCode> kodovi = istovremeno(() -> pokusaj(stavka(palacinka, true)));

        assertEquals(1, kodovi.stream().filter(k -> k == HttpStatus.CREATED).count(), kodovi.toString());
        assertEquals(BROJ_NITI - 1, kodovi.stream().filter(k -> k == HttpStatus.CONFLICT).count(), kodovi.toString());
        proveriKarticu(0, 0);
    }

    /** Istorija i praćenje kažu gostu koja porudžbina je donela pečat. */
    @Test
    void istorijaPokazujeKojaPorudzbinaJeDonelaPecat() {
        JsonNode saPecatom = naruci(stavka(palacinka, false));
        preuzmi(saPecatom);
        JsonNode uToku = naruci(stavka(palacinka, false));

        JsonNode moje = posalji(HttpMethod.GET, "/api/porudzbine/moje", null, gost).getBody().get("content");
        assertEquals(uToku.get("porudzbinaId"), moje.get(0).get("porudzbinaId"));
        assertFalse(moje.get(0).get("pecat").asBoolean());
        assertTrue(moje.get(1).get("pecat").asBoolean());

        assertTrue(posalji(HttpMethod.GET, "/api/porudzbine/" + saPecatom.get("porudzbinaId").asLong(), null, gost)
                .getBody().get("pecat").asBoolean());
    }

    /** Poslednja odbrana je u bazi, nezavisno od servisa. */
    @Test
    void bazaOdbijaDrugiPecatZaIstuPorudzbinu() {
        Porudzbina p = porudzbinaRepo.findById(
                naruci(stavka(palacinka, false)).get("porudzbinaId").asLong()).orElseThrow();
        pecatRepo.saveAndFlush(new Pecat(gost, p, LocalDateTime.now()));

        assertThrows(DataIntegrityViolationException.class,
                () -> pecatRepo.saveAndFlush(new Pecat(gost, p, LocalDateTime.now())));
    }

    @Test
    void pravilaSuJavnaAKarticaNije() {
        ResponseEntity<JsonNode> pravila = rest.getForEntity("/api/kartica/pravila", JsonNode.class);
        assertEquals(HttpStatus.OK, pravila.getStatusCode());
        assertEquals(5, pravila.getBody().get("pecataZaGratis").asInt());
        assertEquals(400, pravila.getBody().get("minimalanIznos").asInt());
        assertEquals(700, pravila.getBody().get("najvisaCena").asInt());

        assertEquals(HttpStatus.UNAUTHORIZED, rest.getForEntity("/api/kartica", JsonNode.class).getStatusCode());
    }

    // Pomoćne metode

    private String stavka(Long proizvodId, boolean gratis) {
        return "{\"proizvodId\":" + proizvodId + ",\"kolicina\":1,\"gratis\":" + gratis + "}";
    }

    private ResponseEntity<JsonNode> pokusaj(String... stavke) {
        return posalji(HttpMethod.POST, "/api/porudzbine",
                "{\"tipPorudzbine\":\"U_LOKALU\",\"stavke\":[" + String.join(",", stavke) + "]}", gost);
    }

    private JsonNode naruci(String... stavke) {
        ResponseEntity<JsonNode> o = pokusaj(stavke);
        assertEquals(HttpStatus.CREATED, o.getStatusCode(), String.valueOf(o.getBody()));
        return o.getBody();
    }

    private void spremi(long id) {
        for (StatusPorudzbine s : List.of(StatusPorudzbine.U_PRIPREMI, StatusPorudzbine.SPREMNA)) {
            posalji(HttpMethod.PATCH, "/api/porudzbine/" + id + "/status?status=" + s, null, radnik);
        }
    }

    private void preuzmi(JsonNode porudzbina) {
        spremi(porudzbina.get("porudzbinaId").asLong());
        status(porudzbina, StatusPorudzbine.REALIZOVANA);
    }

    private void status(JsonNode porudzbina, StatusPorudzbine s) {
        assertEquals(HttpStatus.OK, posalji(HttpMethod.PATCH,
                "/api/porudzbine/" + porudzbina.get("porudzbinaId").asLong() + "/status?status=" + s,
                null, radnik).getStatusCode());
    }

    private void proveriKarticu(int pecata, int gratisPalacinki) {
        JsonNode k = posalji(HttpMethod.GET, "/api/kartica", null, gost).getBody();
        assertEquals(pecata, k.get("pecata").asInt(), "pečata na kartici");
        assertEquals(gratisPalacinki, k.get("gratisPalacinki").asInt(), "gratis palačinki");
    }

    private void dodajPecate(int broj) {
        for (int i = 0; i < broj; i++) {
            pecatRepo.save(new Pecat(gost, null, LocalDateTime.now()));
        }
    }

    private ResponseEntity<JsonNode> posalji(HttpMethod metoda, String putanja, String telo, Korisnik ko) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(jwtService.generateToken(userDetailsService.loadUserByUsername(ko.getEmail())));
        return rest.exchange(putanja, metoda, new HttpEntity<>(telo, h), JsonNode.class);
    }

    private List<HttpStatusCode> istovremeno(Callable<ResponseEntity<JsonNode>> poziv) throws Exception {
        ExecutorService niti = Executors.newFixedThreadPool(BROJ_NITI);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<ResponseEntity<JsonNode>>> cekaju = new ArrayList<>();
            for (int i = 0; i < BROJ_NITI; i++) {
                cekaju.add(niti.submit(() -> {
                    start.await();
                    return poziv.call();
                }));
            }
            start.countDown();
            List<HttpStatusCode> kodovi = new ArrayList<>();
            for (Future<ResponseEntity<JsonNode>> f : cekaju) {
                kodovi.add(f.get(30, TimeUnit.SECONDS).getStatusCode());
            }
            return kodovi;
        } finally {
            niti.shutdownNow();
        }
    }

    private Korisnik korisnik(Uloga uloga) {
        Korisnik k = new Korisnik("Test", UUID.randomUUID() + "@test.rs", "hash", 0, uloga);
        k.setLoyaltyProgram(loyaltyRepo.findByNivo("Nova zvezda").orElseThrow());
        return korisnikRepo.save(k);
    }

    private Long proizvod(String tip, String cena) {
        Proizvod p = new Proizvod();
        p.setNaziv("Test " + UUID.randomUUID());
        p.setTip(tip);
        p.setCena(new BigDecimal(cena));
        return proizvodRepo.save(p).getId();
    }
}
