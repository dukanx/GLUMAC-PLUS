package com.glumacplus.food_ordering.service;

import com.glumacplus.food_ordering.dto.SmenaStatDto;
import com.glumacplus.food_ordering.model.Proizvod;
import com.glumacplus.food_ordering.model.RazlogNedostupnosti;
import com.glumacplus.food_ordering.model.SmenaStanje;
import com.glumacplus.food_ordering.model.StatusPorudzbine;
import com.glumacplus.food_ordering.repository.PorudzbinaRepository;
import com.glumacplus.food_ordering.repository.PorudzbinaRepository.SmenaProjekcija;
import com.glumacplus.food_ordering.repository.ProizvodRepository;
import com.glumacplus.food_ordering.repository.SmenaStanjeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SmenaServiceTest {

    @Mock ProizvodRepository proizvodRepo;
    @Mock PorudzbinaRepository porudzbinaRepo;
    @Mock RadnoVremeService radnoVremeService;
    @Mock SmenaStanjeRepository smenaStanjeRepo;

    SmenaService smenaService;

    @BeforeEach
    void setUp() {
        smenaService = new SmenaService(proizvodRepo, porudzbinaRepo, radnoVremeService, smenaStanjeRepo,
                Clock.fixed(Instant.parse("2026-07-27T10:00:00Z"), ZoneId.of("UTC")));
    }

    private Proizvod skinut(String naziv) {
        Proizvod p = new Proizvod();
        p.setNaziv(naziv);
        p.setDostupan(false);
        p.setNedostupanRazlog(RazlogNedostupnosti.DO_KRAJA_SMENE);
        return p;
    }

    /**
     * Backend ugašen pre kraja radnog vremena, pa pokrenut sutradan usred smene:
     * trenutak zatvaranja se nikad nije desio dok je proces radio. Roba skinuta
     * "do kraja smene" mora da se vrati na početku nove smene, inače ostaje
     * skinuta zauvek.
     */
    @Test
    void testPrviTikUTokuRadnogVremenaVracaProizvodeSkinuteDoKrajaSmene() {
        Proizvod ananas = skinut("Ananas");

        when(radnoVremeService.jeOtvorenoSada()).thenReturn(true);
        when(proizvodRepo.findAllByNedostupanRazlog(RazlogNedostupnosti.DO_KRAJA_SMENE))
                .thenReturn(List.of(ananas));
        when(smenaStanjeRepo.findById(1L)).thenReturn(Optional.of(new SmenaStanje()));

        smenaService.automatskaSmena();

        assertTrue(ananas.isDostupan());
        assertNull(ananas.getNedostupanRazlog());
        verify(proizvodRepo).saveAll(anyList());
    }

    /** Kraj radnog vremena i dalje vraća robu (postojeće ponašanje). */
    @Test
    void testPrelazUZatvorenoVracaProizvode() {
        Proizvod ananas = skinut("Ananas");

        when(radnoVremeService.jeOtvorenoSada()).thenReturn(false);
        when(proizvodRepo.findAllByNedostupanRazlog(RazlogNedostupnosti.DO_KRAJA_SMENE))
                .thenReturn(List.of(ananas));

        smenaService.automatskaSmena();

        assertTrue(ananas.isDostupan());
        assertNull(ananas.getNedostupanRazlog());
    }

    /**
     * Dok smena traje (drugi i svaki naredni tik) ne sme se dirati roba — inače
     * bi se proizvod skinut u 11h sam vratio u 11:01.
     */
    @Test
    void testTikUTokuOtvoreneSmeneNeVracaProizvode() {
        when(radnoVremeService.jeOtvorenoSada()).thenReturn(true);
        when(proizvodRepo.findAllByNedostupanRazlog(RazlogNedostupnosti.DO_KRAJA_SMENE))
                .thenReturn(List.of());
        when(smenaStanjeRepo.findById(1L)).thenReturn(Optional.of(new SmenaStanje()));

        smenaService.automatskaSmena();   // prvi tik — nova smena
        clearInvocations(proizvodRepo);

        smenaService.automatskaSmena();   // drugi tik — smena već traje

        verify(proizvodRepo, never()).findAllByNedostupanRazlog(any());
        verify(proizvodRepo, never()).saveAll(anyList());
    }

    private static SmenaProjekcija sazetak(BigDecimal promet, long broj, Double prosek) {
        return new SmenaProjekcija() {
            public BigDecimal getPromet() { return promet; }
            public long getBroj() { return broj; }
            public Double getProsecnaPriprema() { return prosek; }
        };
    }

    /** Pita bazu za tačno današnji dan, od ponoći do sledeće ponoći, i zaokružuje prosek. */
    @Test
    void testPregledPitaBazuZaDanasnjiDan() {
        when(proizvodRepo.findAllByNedostupanRazlog(RazlogNedostupnosti.DO_KRAJA_SMENE)).thenReturn(List.of());
        when(porudzbinaRepo.sazetakSmene(StatusPorudzbine.REALIZOVANA,
                LocalDateTime.of(2026, 7, 27, 0, 0), LocalDateTime.of(2026, 7, 28, 0, 0)))
                .thenReturn(sazetak(new BigDecimal("2450.00"), 3, 12.6));

        SmenaStatDto stat = smenaService.pregled();

        assertEquals(3, stat.brojPorudzbina());
        assertEquals(new BigDecimal("2450.00"), stat.promet());
        assertEquals(13, stat.prosecnaPriprema());
    }

    /** Dan bez porudžbina: sum i avg vraćaju NULL, panel mora dobiti nule. */
    @Test
    void testPregledBezPorudzbinaVracaNule() {
        when(proizvodRepo.findAllByNedostupanRazlog(RazlogNedostupnosti.DO_KRAJA_SMENE)).thenReturn(List.of());
        when(porudzbinaRepo.sazetakSmene(any(), any(), any())).thenReturn(sazetak(null, 0, null));

        SmenaStatDto stat = smenaService.pregled();

        assertEquals(0, stat.brojPorudzbina());
        assertEquals(BigDecimal.ZERO, stat.promet());
        assertEquals(0, stat.prosecnaPriprema());
    }

    /** Pauza je samo zastavica — roba skinuta "do kraja smene" ostaje skinuta. */
    @Test
    void testPauzaNeVracaProizvode() {
        when(smenaStanjeRepo.findById(1L)).thenReturn(Optional.of(new SmenaStanje()));

        smenaService.setPauza(true);

        verify(proizvodRepo, never()).saveAll(anyList());
    }
}
