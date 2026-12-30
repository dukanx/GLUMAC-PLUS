package com.glumacplus.food_ordering.service;

import com.glumacplus.food_ordering.config.KarticaPravila;
import com.glumacplus.food_ordering.model.*;
import com.glumacplus.food_ordering.repository.KorisnikRepository;
import com.glumacplus.food_ordering.repository.PecatRepository;
import com.glumacplus.food_ordering.repository.PorudzbinaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Pravila pečat-kartice, bez baze. Brave i UNIQUE proverava {@code KarticaIntegracioniTest}. */
@ExtendWith(MockitoExtension.class)
class KarticaServiceTest {

    @Mock PecatRepository pecatRepo;
    @Mock KorisnikRepository korisnikRepo;
    @Mock PorudzbinaRepository porudzbinaRepo;

    KarticaService service;

    @BeforeEach
    void setUp() {
        service = new KarticaService(pecatRepo, porudzbinaRepo, korisnikRepo, new KarticaPravila(5, 400, 700),
                Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneId.of("UTC")));
    }

    /** Granica je uključena: porudžbina od tačno 400 donosi pečat. */
    @ParameterizedTest
    @CsvSource({"399,false", "400,true", "401,true", "0,false"})
    void pecatDonosiPorudzbinaOdMinimalnogIznosa(String iznos, boolean ocekivano) {
        assertEquals(ocekivano, service.dodeliPecat(porudzbina(iznos)));
        verify(pecatRepo, times(ocekivano ? 1 : 0)).save(any(Pecat.class));
    }

    @ParameterizedTest
    @CsvSource({"Slane", "Slatke", "Posno slano", "Posno slatko", "Premium kremovi"})
    void svakaPalacinkaDoGraniceMozeDaBudeGratis(String tip) {
        assertDoesNotThrow(() -> service.proveriGratis(proizvod(tip, "700"), 1));
    }

    @ParameterizedTest
    @CsvSource({"Slane,701,1", "Pohovano,300,1", "Piće,220,1", "Dodaci,100,1", "Slatke,500,2"})
    void ostaloNeMozeDaBudeGratis(String tip, String cena, int kolicina) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.proveriGratis(proizvod(tip, cena), kolicina));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void trosiPetPecata() {
        Porudzbina p = porudzbina("0");
        List<Pecat> pecati = pecati(5);
        when(pecatRepo.findByKorisnik_IdAndPotrosenUIsNullOrderByIdAsc(eq(1L), any())).thenReturn(pecati);

        service.potrosiPecate(p);

        assertTrue(pecati.stream().allMatch(x -> x.getPotrosenU() == p));
    }

    @Test
    void bezPuneKarticeNemaGratisPalacinke() {
        List<Pecat> pecati = pecati(4);
        when(pecatRepo.findByKorisnik_IdAndPotrosenUIsNullOrderByIdAsc(eq(1L), any())).thenReturn(pecati);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.potrosiPecate(porudzbina("0")));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(pecati.stream().allMatch(x -> x.getPotrosenU() == null));
    }

    @Test
    void neispravnaPravilaNePustajuAplikaciju() {
        assertThrows(IllegalArgumentException.class, () -> new KarticaPravila(0, 400, 700));
    }

    private Porudzbina porudzbina(String iznos) {
        Korisnik k = new Korisnik();
        k.setId(1L);
        Porudzbina p = new Porudzbina(new BigDecimal(iznos));
        p.setId(7L);
        p.setKorisnik(k);
        return p;
    }

    private List<Pecat> pecati(int broj) {
        return Stream.generate(() -> new Pecat(new Korisnik(), null, LocalDateTime.now())).limit(broj).toList();
    }

    private Proizvod proizvod(String tip, String cena) {
        Proizvod p = new Proizvod();
        p.setNaziv("Test");
        p.setTip(tip);
        p.setCena(new BigDecimal(cena));
        return p;
    }
}
