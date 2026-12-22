package com.glumacplus.food_ordering;

import com.fasterxml.jackson.databind.JsonNode;
import com.glumacplus.food_ordering.config.JwtAuthenticationFilter;
import com.glumacplus.food_ordering.model.Korisnik;
import com.glumacplus.food_ordering.model.Porudzbina;
import com.glumacplus.food_ordering.model.Proizvod;
import com.glumacplus.food_ordering.model.StatusPorudzbine;
import com.glumacplus.food_ordering.model.Uloga;
import com.glumacplus.food_ordering.repository.KorisnikRepository;
import com.glumacplus.food_ordering.repository.LoyaltyProgramRepository;
import com.glumacplus.food_ordering.repository.NotifikacijaRepository;
import com.glumacplus.food_ordering.repository.PorudzbinaRepository;
import com.glumacplus.food_ordering.repository.ProizvodRepository;
import com.glumacplus.food_ordering.security.CustomUserDetailsService;
import com.glumacplus.food_ordering.service.JwtService;
import com.glumacplus.food_ordering.service.PorudzbinaService;
import com.glumacplus.food_ordering.service.RadnoVremeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Istovremeni zahtevi nad porudžbinom, sa pravim nitima, pravim HTTP-om i
 * pravim Postgresom.
 * <p>
 * Mockito ovde ne pomaže: brava i {@code @Version} postoje samo u bazi, pa bi
 * test sa lažnim repozitorijumom prošao i da ih nema.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class PorudzbinaKonkurentnostTest {

    private static final int BROJ_NITI = 8;

    @Autowired TestRestTemplate rest;
    @Autowired ServletWebServerApplicationContext ctx;
    @Autowired PorudzbinaRepository porudzbinaRepo;
    @Autowired ProizvodRepository proizvodRepo;
    @Autowired KorisnikRepository korisnikRepo;
    @Autowired LoyaltyProgramRepository loyaltyRepo;
    @Autowired NotifikacijaRepository notifikacijaRepo;
    @Autowired PorudzbinaService porudzbinaService;
    @Autowired CustomUserDetailsService userDetailsService;
    @Autowired JwtService jwtService;
    @Autowired TransactionTemplate transakcija;

    /** Da test ne zavisi od toga u koliko sati se pokreće. */
    @MockitoBean RadnoVremeService radnoVremeService;

    private Korisnik kupac;
    private Korisnik radnik;
    private Long proizvodId;

    @BeforeEach
    void setUp() {
        when(radnoVremeService.jeOtvorenoSada()).thenReturn(true);
        // Novi nalozi za svaki test, pa testovi ne vide porudžbine jedan drugog.
        kupac = napraviKorisnika(Uloga.KORISNIK);
        radnik = napraviKorisnika(Uloga.ZAPOSLENI);
        Proizvod p = new Proizvod();
        p.setNaziv("Test palačinka " + UUID.randomUUID());
        p.setTip("Slatke");
        p.setCena(new BigDecimal("500"));
        proizvodId = proizvodRepo.save(p).getId();
    }

    @Test
    void istiKljucPoslatIstovremenoPraviJednuPorudzbinu() throws Exception {
        UUID kljuc = UUID.randomUUID();

        List<ResponseEntity<JsonNode>> odgovori = istovremeno(i -> naruci(kljuc));

        for (ResponseEntity<JsonNode> o : odgovori) {
            assertEquals(HttpStatus.CREATED, o.getStatusCode());
        }
        assertEquals(1, odgovori.stream().map(o -> o.getBody().get("porudzbinaId").asLong()).distinct().count());
        assertEquals(1, brojPorudzbina());
    }

    @Test
    void razlicitiKljuceviIstovremenoNePrelazeTriAktivne() throws Exception {
        List<ResponseEntity<JsonNode>> odgovori = istovremeno(i -> naruci(UUID.randomUUID()));

        assertEquals(3, odgovori.stream().filter(o -> o.getStatusCode() == HttpStatus.CREATED).count());
        assertEquals(BROJ_NITI - 3, odgovori.stream().filter(o -> o.getStatusCode() == HttpStatus.CONFLICT).count());
        assertEquals(3, brojPorudzbina());

        ResponseEntity<JsonNode> aktivne = rest.exchange("/api/porudzbine/aktivne", HttpMethod.GET,
                new HttpEntity<>(zaglavlja(kupac)), JsonNode.class);
        assertEquals(3, aktivne.getBody().size());
    }

    /** Osam puta „Preuzeto" odjednom: bodovi i notifikacija smeju da stignu samo jednom. */
    @Test
    void visestrukoPreuzetoSeIzvrsiJednom() throws Exception {
        Long id = napraviPorudzbinu(StatusPorudzbine.SPREMNA);

        List<ResponseEntity<JsonNode>> odgovori = istovremeno(i -> rest.exchange(
                "/api/porudzbine/" + id + "/status?status=REALIZOVANA", HttpMethod.PATCH,
                new HttpEntity<>(zaglavlja(radnik)), JsonNode.class));

        for (ResponseEntity<JsonNode> o : odgovori) {
            assertTrue(o.getStatusCode() == HttpStatus.OK || o.getStatusCode() == HttpStatus.CONFLICT,
                    "neočekivan status " + o.getStatusCode());
        }
        assertEquals(1, notifikacijaRepo.findByKorisnikIdOrderByDatumDesc(kupac.getId(), Pageable.unpaged())
                .getTotalElements());
        assertEquals(5, korisnikRepo.findById(kupac.getId()).orElseThrow().getBrojBodova());
    }

    /**
     * Isto bez oslanjanja na sreću: radnik pročita porudžbinu, kupac je u
     * međuvremenu otkaže, pa radnik pokuša da je prihvati na osnovu starog stanja.
     */
    @Test
    void izmenaNaOsnovuZastarelogStanjaSeOdbija() {
        Long id = napraviPorudzbinu(StatusPorudzbine.NOVA);

        assertThrows(OptimisticLockingFailureException.class, () -> transakcija.executeWithoutResult(tx -> {
            porudzbinaRepo.findById(id).orElseThrow();

            // Druga nit = druga transakcija, i završi se pre nego što se ova nastavi.
            CompletableFuture.runAsync(() ->
                    porudzbinaService.changeStatus(id, StatusPorudzbine.OTKAZANA)).join();

            porudzbinaService.changeStatus(id, StatusPorudzbine.U_PRIPREMI);
        }));

        assertEquals(StatusPorudzbine.OTKAZANA, porudzbinaRepo.findById(id).orElseThrow().getStatus());
    }

    @Test
    void jwtFilterNijeRegistrovanUTomcatu() {
        var filteri = ctx.getServletContext().getFilterRegistrations().values();

        assertTrue(filteri.stream().noneMatch(f -> f.getClassName().equals(JwtAuthenticationFilter.class.getName())));
        assertTrue(filteri.stream().anyMatch(f -> f.getName().equals("rateLimitFilter")));
    }

    // Pomoćne metode

    private interface Poziv {
        ResponseEntity<JsonNode> izvrsi(int i) throws Exception;
    }

    /** Pušta sve niti u istom trenutku i čeka sve odgovore. */
    private List<ResponseEntity<JsonNode>> istovremeno(Poziv poziv) throws Exception {
        ExecutorService niti = Executors.newFixedThreadPool(BROJ_NITI);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<ResponseEntity<JsonNode>>> cekaju = new ArrayList<>();
            for (int i = 0; i < BROJ_NITI; i++) {
                final int redni = i;
                Callable<ResponseEntity<JsonNode>> posao = () -> {
                    start.await();
                    return poziv.izvrsi(redni);
                };
                cekaju.add(niti.submit(posao));
            }
            start.countDown();

            List<ResponseEntity<JsonNode>> odgovori = new ArrayList<>();
            for (Future<ResponseEntity<JsonNode>> f : cekaju) {
                odgovori.add(f.get(30, TimeUnit.SECONDS));
            }
            return odgovori;
        } finally {
            niti.shutdownNow();
        }
    }

    private ResponseEntity<JsonNode> naruci(UUID kljuc) {
        HttpHeaders h = zaglavlja(kupac);
        h.set("Idempotency-Key", kljuc.toString());
        String telo = "{\"tipPorudzbine\":\"U_LOKALU\",\"stavke\":[{\"proizvodId\":" + proizvodId + ",\"kolicina\":1}]}";
        return rest.exchange("/api/porudzbine", HttpMethod.POST, new HttpEntity<>(telo, h), JsonNode.class);
    }

    private HttpHeaders zaglavlja(Korisnik k) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setBearerAuth(jwtService.generateToken(userDetailsService.loadUserByUsername(k.getEmail())));
        return h;
    }

    private long brojPorudzbina() {
        return porudzbinaRepo.findByKorisnik_Id(kupac.getId(), Pageable.unpaged()).getTotalElements();
    }

    private Korisnik napraviKorisnika(Uloga uloga) {
        Korisnik k = new Korisnik("Test", UUID.randomUUID() + "@test.rs", "hash", 0, uloga);
        // Kao pri pravoj registraciji: svaki nalog počinje od nivoa Nova zvezda
        // (iz migracije V23). Bez toga bi prvo "Preuzeto" slalo i notifikaciju
        // "Prešli ste u loyalty nivo: Nova zvezda", pa bi bile dve umesto jedne.
        k.setLoyaltyProgram(loyaltyRepo.findByNivo("Nova zvezda").orElseThrow());
        return korisnikRepo.save(k);
    }

    private Long napraviPorudzbinu(StatusPorudzbine status) {
        Porudzbina p = new Porudzbina(new BigDecimal("500"));
        p.setOriginalnaCena(new BigDecimal("500"));
        p.setKorisnik(kupac);
        p.setDatum(LocalDateTime.now());
        p.setStatus(status);
        return porudzbinaRepo.save(p).getId();
    }
}
