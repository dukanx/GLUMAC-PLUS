package com.glumacplus.food_ordering.service;

import com.glumacplus.food_ordering.dto.PorudzbinaDto;
import com.glumacplus.food_ordering.dto.PorudzbinaViewDto;
import com.glumacplus.food_ordering.dto.StavkaDodatakDto;
import com.glumacplus.food_ordering.dto.StavkaPorudzbineDto;
import com.glumacplus.food_ordering.model.*;
import com.glumacplus.food_ordering.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PorudzbinaServiceTest {

    @Mock PorudzbinaRepository porudzbinaRepo;
    @Mock ProizvodRepository proizvodRepo;
    @Mock KorisnikRepository korisnikRepo;
    @Mock NotifikacijaService notifikacijaService;
    @Mock RadnoVremeService radnoVremeService;
    @Mock SmenaStanjeRepository smenaStanjeRepo;
    @Mock KarticaService karticaService;

    PorudzbinaService porudzbinaService;

    @BeforeEach
    void setUp() {
        porudzbinaService = new PorudzbinaService(
                porudzbinaRepo, proizvodRepo, korisnikRepo,
                notifikacijaService, radnoVremeService, smenaStanjeRepo, karticaService,
                Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneId.of("UTC"))
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void setupSecurityContext(String email) {
        Authentication auth = mock(Authentication.class);
        SecurityContext ctx = mock(SecurityContext.class);
        when(ctx.getAuthentication()).thenReturn(auth);
        when(auth.getName()).thenReturn(email);
        SecurityContextHolder.setContext(ctx);
    }

    private Korisnik korisnik(Long id, String email) {
        Korisnik k = new Korisnik("Nikola", email, "hash", 0, Uloga.KORISNIK);
        k.setId(id);
        return k;
    }

    private void mockRestoranOtvoren() {
        when(radnoVremeService.jeOtvorenoSada()).thenReturn(true);
    }

    // SO: create

    /** Nivo iz starog programa više ne spušta cenu: jedina pogodnost je pečat-kartica. */
    @Test
    void testCreateUspesnoObracunavaIznosBezPopustaNivoa() {
        setupSecurityContext("korisnik@gmail.com");

        LoyaltyProgram nivo = new LoyaltyProgram("Glavna uloga", 10.0, 500);
        Korisnik k = korisnik(1L, "korisnik@gmail.com");
        k.setLoyaltyProgram(nivo);

        Proizvod p = new Proizvod();
        p.setId(1L);
        p.setNaziv("Nutela");
        p.setCena(new BigDecimal("500.00"));

        StavkaPorudzbineDto stavkaDto = new StavkaPorudzbineDto();
        stavkaDto.setProizvodId(1L);
        stavkaDto.setKolicina(2);

        PorudzbinaDto dto = new PorudzbinaDto();
        dto.setStavke(List.of(stavkaDto));

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(k));
        mockRestoranOtvoren();
        when(porudzbinaRepo.countByKorisnik_IdAndStatusIn(eq(1L), any())).thenReturn(2L);
        when(proizvodRepo.findById(1L)).thenReturn(Optional.of(p));
        when(porudzbinaRepo.save(any(Porudzbina.class))).thenAnswer(inv -> inv.getArgument(0));

        PorudzbinaViewDto result = porudzbinaService.create(dto, null);


        assertEquals(new BigDecimal("1000"), result.getUkupanIznos());
    }

    /** Gratis palačinka se oduzima od ukupnog iznosa, a puna cena i njena stavka ostaju upisane. */
    @Test
    void testCreateSaGratisPalacinkomOduzimaNjenuCenu() {
        setupSecurityContext("korisnik@gmail.com");
        Korisnik k = korisnik(1L, "korisnik@gmail.com");
        Proizvod p = proizvod(1L, "Nutela", "Slatke", Ukus.SLATKO, "600.00");

        StavkaPorudzbineDto placena = stavkaSaDodacima(1L, 2);
        StavkaPorudzbineDto gratis = stavkaSaDodacima(1L, 1);
        gratis.setGratis(true);
        PorudzbinaDto dto = new PorudzbinaDto();
        dto.setStavke(List.of(placena, gratis));

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(k));
        mockRestoranOtvoren();
        when(porudzbinaRepo.countByKorisnik_IdAndStatusIn(eq(1L), any())).thenReturn(0L);
        when(proizvodRepo.findById(1L)).thenReturn(Optional.of(p));
        when(porudzbinaRepo.save(any(Porudzbina.class))).thenAnswer(inv -> inv.getArgument(0));

        PorudzbinaViewDto result = porudzbinaService.create(dto, null);

        assertEquals(new BigDecimal("1800"), result.getOriginalnaCena());
        assertEquals(new BigDecimal("1200"), result.getUkupanIznos());
        assertFalse(result.getStavke().get(0).isGratis());
        assertTrue(result.getStavke().get(1).isGratis());
        assertEquals(new BigDecimal("600"), result.getStavke().get(1).getIznosStavke());
        verify(karticaService).proveriGratis(p, 1);
        verify(karticaService).potrosiPecate(any(Porudzbina.class));
    }

    @Test
    void testCreateBezGratisPalacinkeNeDiraKarticu() {
        setupSecurityContext("korisnik@gmail.com");
        PorudzbinaDto dto = new PorudzbinaDto();
        dto.setStavke(List.of(stavkaSaDodacima(1L, 1)));

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(korisnik(1L, "korisnik@gmail.com")));
        mockRestoranOtvoren();
        when(porudzbinaRepo.countByKorisnik_IdAndStatusIn(eq(1L), any())).thenReturn(0L);
        when(proizvodRepo.findById(1L)).thenReturn(Optional.of(proizvod(1L, "Nutela", "Slatke", Ukus.SLATKO, "600.00")));
        when(porudzbinaRepo.save(any(Porudzbina.class))).thenAnswer(inv -> inv.getArgument(0));

        porudzbinaService.create(dto, null);

        verifyNoInteractions(karticaService);
    }

    @Test
    void testCreateBezLoyaltyProgramaPunaCena() {
        setupSecurityContext("korisnik@gmail.com");


        Korisnik k = korisnik(1L, "korisnik@gmail.com");
        k.setLoyaltyProgram(null);

        Proizvod p = new Proizvod();
        p.setId(1L);
        p.setNaziv("Nutela");
        p.setCena(new BigDecimal("500.00"));

        StavkaPorudzbineDto stavkaDto = new StavkaPorudzbineDto();
        stavkaDto.setProizvodId(1L);
        stavkaDto.setKolicina(2);

        PorudzbinaDto dto = new PorudzbinaDto();
        dto.setStavke(List.of(stavkaDto));

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(k));
        mockRestoranOtvoren();
        when(porudzbinaRepo.countByKorisnik_IdAndStatusIn(eq(1L), any())).thenReturn(2L);
        when(proizvodRepo.findById(1L)).thenReturn(Optional.of(p));
        when(porudzbinaRepo.save(any(Porudzbina.class))).thenAnswer(inv -> inv.getArgument(0));

        PorudzbinaViewDto result = porudzbinaService.create(dto, null);


        assertEquals(new BigDecimal("1000"), result.getUkupanIznos());
    }

    @Test
    void testCreateTriAktivneBaca409() {
        setupSecurityContext("korisnik@gmail.com");

        Korisnik k = korisnik(1L, "korisnik@gmail.com");

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(k));
        mockRestoranOtvoren();
        when(porudzbinaRepo.countByKorisnik_IdAndStatusIn(eq(1L), any())).thenReturn(3L);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> porudzbinaService.create(new PorudzbinaDto(), null)
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(porudzbinaRepo, never()).save(any());
    }

    /** Ponovljen zahtev vraća staru porudžbinu i ne pita ni da li je lokal otvoren. */
    @Test
    void testCreateIstiKljucVracaPostojecu() {
        setupSecurityContext("korisnik@gmail.com");
        Korisnik k = korisnik(1L, "korisnik@gmail.com");
        UUID kljuc = UUID.randomUUID();
        Porudzbina postojeca = new Porudzbina();
        postojeca.setId(42L);
        postojeca.setKorisnik(k);

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(k));
        when(porudzbinaRepo.findByKorisnik_IdAndKljucZahteva(1L, kljuc)).thenReturn(Optional.of(postojeca));

        PorudzbinaViewDto result = porudzbinaService.create(new PorudzbinaDto(), kljuc);

        assertEquals(42L, result.getPorudzbinaId());
        verify(porudzbinaRepo, never()).save(any());
        verifyNoInteractions(radnoVremeService);
    }

    @Test
    void testCreateVanRadnogVremenaBaca400() {
        setupSecurityContext("korisnik@gmail.com");

        Korisnik k = korisnik(1L, "korisnik@gmail.com");

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(k));
        when(radnoVremeService.jeOtvorenoSada()).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> porudzbinaService.create(new PorudzbinaDto(), null)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(porudzbinaRepo, never()).save(any());
    }

    @Test
    void testCreateProizvodNePostojiBaca404() {
        setupSecurityContext("korisnik@gmail.com");

        Korisnik k = korisnik(1L, "korisnik@gmail.com");

        StavkaPorudzbineDto stavkaDto = new StavkaPorudzbineDto();
        stavkaDto.setProizvodId(99L);
        stavkaDto.setKolicina(1);

        PorudzbinaDto dto = new PorudzbinaDto();
        dto.setStavke(List.of(stavkaDto));

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(k));
        mockRestoranOtvoren();
        when(porudzbinaRepo.countByKorisnik_IdAndStatusIn(eq(1L), any())).thenReturn(2L);
        when(proizvodRepo.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> porudzbinaService.create(dto, null)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(porudzbinaRepo, never()).save(any());
    }

    // SO: create sa dodacima

    private Proizvod proizvod(Long id, String naziv, String tip, Ukus ukus, String cena) {
        Proizvod p = new Proizvod();
        p.setId(id);
        p.setNaziv(naziv);
        p.setTip(tip);
        p.setUkus(ukus);
        p.setCena(new BigDecimal(cena));
        return p;
    }

    private StavkaPorudzbineDto stavkaSaDodacima(Long proizvodId, int kolicina, Long... dodatakIds) {
        StavkaPorudzbineDto s = new StavkaPorudzbineDto();
        s.setProizvodId(proizvodId);
        s.setKolicina(kolicina);
        s.setDodaci(java.util.Arrays.stream(dodatakIds).map(id -> {
            StavkaDodatakDto d = new StavkaDodatakDto();
            d.setProizvodId(id);
            d.setKolicina(1);
            return d;
        }).toList());
        return s;
    }

    @Test
    void testCreateSaDodacimaUracunavaCenuDodataka() {
        setupSecurityContext("korisnik@gmail.com");

        Korisnik k = korisnik(1L, "korisnik@gmail.com");
        k.setLoyaltyProgram(null);

        Proizvod palacinka = proizvod(1L, "Prazna", "Slatke", Ukus.SLATKO, "500.00");
        Proizvod nutela = proizvod(2L, "Nutela", Proizvod.TIP_DODACI, Ukus.SLATKO, "120.00");

        PorudzbinaDto dto = new PorudzbinaDto();
        dto.setStavke(List.of(stavkaSaDodacima(1L, 2, 2L)));

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(k));
        mockRestoranOtvoren();
        when(porudzbinaRepo.countByKorisnik_IdAndStatusIn(eq(1L), any())).thenReturn(2L);
        when(proizvodRepo.findById(1L)).thenReturn(Optional.of(palacinka));
        when(proizvodRepo.findById(2L)).thenReturn(Optional.of(nutela));
        when(porudzbinaRepo.save(any(Porudzbina.class))).thenAnswer(inv -> inv.getArgument(0));

        PorudzbinaViewDto result = porudzbinaService.create(dto, null);

        // (500 osnovna + 120 dodatak) * 2 komada = 1240
        assertEquals(new BigDecimal("1240"), result.getUkupanIznos());
        assertEquals(1, result.getStavke().size());
        assertEquals(1, result.getStavke().get(0).getDodaci().size());
        assertEquals("Nutela", result.getStavke().get(0).getDodaci().get(0).getNazivProizvoda());
    }

    @Test
    void testCreateDodatakPogresnogUkusaBaca400() {
        setupSecurityContext("korisnik@gmail.com");

        Korisnik k = korisnik(1L, "korisnik@gmail.com");

        Proizvod slanaPalacinka = proizvod(1L, "Pavlaka, kačkavalj", "Slane", Ukus.SLANO, "550.00");
        Proizvod nutela = proizvod(2L, "Nutela", Proizvod.TIP_DODACI, Ukus.SLATKO, "120.00");

        PorudzbinaDto dto = new PorudzbinaDto();
        dto.setStavke(List.of(stavkaSaDodacima(1L, 1, 2L)));

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(k));
        mockRestoranOtvoren();
        when(porudzbinaRepo.countByKorisnik_IdAndStatusIn(eq(1L), any())).thenReturn(2L);
        when(proizvodRepo.findById(1L)).thenReturn(Optional.of(slanaPalacinka));
        when(proizvodRepo.findById(2L)).thenReturn(Optional.of(nutela));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> porudzbinaService.create(dto, null)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(porudzbinaRepo, never()).save(any());
    }

    @Test
    void testCreateNedostupanDodatakBaca409() {
        setupSecurityContext("korisnik@gmail.com");

        Korisnik k = korisnik(1L, "korisnik@gmail.com");

        Proizvod palacinka = proizvod(1L, "Prazna", "Slatke", Ukus.SLATKO, "500.00");
        Proizvod nutela = proizvod(2L, "Nutela", Proizvod.TIP_DODACI, Ukus.SLATKO, "120.00");
        nutela.setDostupan(false);

        PorudzbinaDto dto = new PorudzbinaDto();
        dto.setStavke(List.of(stavkaSaDodacima(1L, 1, 2L)));

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(k));
        mockRestoranOtvoren();
        when(porudzbinaRepo.countByKorisnik_IdAndStatusIn(eq(1L), any())).thenReturn(2L);
        when(proizvodRepo.findById(1L)).thenReturn(Optional.of(palacinka));
        when(proizvodRepo.findById(2L)).thenReturn(Optional.of(nutela));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> porudzbinaService.create(dto, null)
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(porudzbinaRepo, never()).save(any());
    }

    // SO: changeStatus

    private Porudzbina spremna(String iznos) {
        Porudzbina por = new Porudzbina(new BigDecimal(iznos));
        por.setId(1L);
        por.setStatus(StatusPorudzbine.SPREMNA);
        por.setKorisnik(korisnik(1L, "nik@gmail.com"));
        when(porudzbinaRepo.findById(1L)).thenReturn(Optional.of(por));
        return por;
    }

    @Test
    void testChangeStatusURealizovanuUpisujePecat() {
        Porudzbina por = spremna("500.00");
        when(karticaService.dodeliPecat(por)).thenReturn(true);

        porudzbinaService.changeStatus(1L, StatusPorudzbine.REALIZOVANA);

        assertEquals(StatusPorudzbine.REALIZOVANA, por.getStatus());
        verify(notifikacijaService).createForUser(1L, NotifikacijaTip.PORUDZBINA_ZAVRSENA,
                "Vaša porudžbina #1 je preuzeta. Hvala! Stigao vam je pečat na kartici.");
    }

    @Test
    void testChangeStatusURealizovanuBezPecataNePominjeKarticu() {
        Porudzbina por = spremna("300.00");
        when(karticaService.dodeliPecat(por)).thenReturn(false);

        porudzbinaService.changeStatus(1L, StatusPorudzbine.REALIZOVANA);

        verify(notifikacijaService).createForUser(1L, NotifikacijaTip.PORUDZBINA_ZAVRSENA,
                "Vaša porudžbina #1 je preuzeta. Hvala!");
    }

    @Test
    void testChangeStatusUOtkazanuVracaPecate() {
        Porudzbina por = spremna("0");

        porudzbinaService.changeStatus(1L, StatusPorudzbine.OTKAZANA);

        verify(karticaService).vratiPecate(por);
        verify(karticaService, never()).dodeliPecat(any());
    }

    @Test
    void testChangeStatusNevalidnaTranzicijaBaca400() {
        Porudzbina por = new Porudzbina();
        por.setId(1L);
        por.setStatus(StatusPorudzbine.U_PRIPREMI);

        when(porudzbinaRepo.findById(1L)).thenReturn(Optional.of(por));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> porudzbinaService.changeStatus(1L, StatusPorudzbine.REALIZOVANA)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(porudzbinaRepo, never()).save(any());
    }

    @Test
    void testChangeStatusIstiStatusNeMenja() {
        Porudzbina por = new Porudzbina();
        por.setId(1L);
        por.setStatus(StatusPorudzbine.U_PRIPREMI);

        when(porudzbinaRepo.findById(1L)).thenReturn(Optional.of(por));

        porudzbinaService.changeStatus(1L, StatusPorudzbine.U_PRIPREMI);

        verify(porudzbinaRepo, never()).save(any());
        verify(notifikacijaService, never()).createForUser(any(), any(), any());
    }

    @Test
    void testChangeStatusOtkazanaSaljeNotifikaciju() {
        Korisnik k = korisnik(1L, "korisnik@gmail.com");

        Porudzbina por = new Porudzbina();
        por.setId(3L);
        por.setStatus(StatusPorudzbine.U_PRIPREMI);
        por.setKorisnik(k);

        when(porudzbinaRepo.findById(3L)).thenReturn(Optional.of(por));
        when(porudzbinaRepo.save(any(Porudzbina.class))).thenAnswer(inv -> inv.getArgument(0));

        porudzbinaService.changeStatus(3L, StatusPorudzbine.OTKAZANA);

        verify(notifikacijaService).createForUser(
                eq(1L),
                eq(NotifikacijaTip.PORUDZBINA_OTKAZANA),
                eq("Vaša porudžbina #3 je otkazana.")
        );
    }

    @Test
    void testChangeStatusZavrsenaPorudzbinaBaca400() {
        Porudzbina por = new Porudzbina();
        por.setId(1L);
        por.setStatus(StatusPorudzbine.REALIZOVANA);

        when(porudzbinaRepo.findById(1L)).thenReturn(Optional.of(por));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> porudzbinaService.changeStatus(1L, StatusPorudzbine.OTKAZANA)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(porudzbinaRepo, never()).save(any());
    }

    // SO: cancelMyOrder

    @Test
    void testCancelMyOrderUspesno() {
        setupSecurityContext("korisnik@gmail.com");

        Korisnik k = korisnik(1L, "korisnik@gmail.com");

        Porudzbina por = new Porudzbina();
        por.setId(10L);
        por.setKorisnik(k);
        por.setStatus(StatusPorudzbine.NOVA);

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(k));
        when(porudzbinaRepo.findById(10L)).thenReturn(Optional.of(por));
        when(porudzbinaRepo.save(any(Porudzbina.class))).thenAnswer(inv -> inv.getArgument(0));

        porudzbinaService.cancelMyOrder(10L);

        ArgumentCaptor<Porudzbina> captor = ArgumentCaptor.forClass(Porudzbina.class);
        verify(porudzbinaRepo).save(captor.capture());
        assertEquals(StatusPorudzbine.OTKAZANA, captor.getValue().getStatus());
        verify(notifikacijaService).createForUser(
                eq(1L),
                eq(NotifikacijaTip.PORUDZBINA_OTKAZANA),
                eq("Vaša porudžbina #10 je otkazana.")
        );
    }

    @Test
    void testCancelMyOrderTudjaBaca403() {
        setupSecurityContext("korisnik@gmail.com");

        Korisnik korisnik = korisnik(1L, "korisnik@gmail.com");

        Korisnik vlasnik = new Korisnik();
        vlasnik.setId(2L);

        Porudzbina por = new Porudzbina();
        por.setId(10L);
        por.setKorisnik(vlasnik);
        por.setStatus(StatusPorudzbine.U_PRIPREMI);

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(korisnik));
        when(porudzbinaRepo.findById(10L)).thenReturn(Optional.of(por));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> porudzbinaService.cancelMyOrder(10L)
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(porudzbinaRepo, never()).save(any());
    }

    @Test
    void testCancelMyOrderNijeUPripremiBaca400() {
        setupSecurityContext("korisnik@gmail.com");

        Korisnik k = korisnik(1L, "korisnik@gmail.com");

        Porudzbina por = new Porudzbina();
        por.setId(10L);
        por.setKorisnik(k);
        por.setStatus(StatusPorudzbine.SPREMNA);

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(k));
        when(porudzbinaRepo.findById(10L)).thenReturn(Optional.of(por));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> porudzbinaService.cancelMyOrder(10L)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(porudzbinaRepo, never()).save(any());
    }

    /** Prihvaćenu porudžbinu kupac više ne može da otkaže: palačinka je već na ringli. */
    @Test
    void testCancelMyOrderUPripremiBaca400() {
        setupSecurityContext("korisnik@gmail.com");

        Korisnik k = korisnik(1L, "korisnik@gmail.com");

        Porudzbina por = new Porudzbina();
        por.setId(10L);
        por.setKorisnik(k);
        por.setStatus(StatusPorudzbine.U_PRIPREMI);

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(k));
        when(porudzbinaRepo.findById(10L)).thenReturn(Optional.of(por));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> porudzbinaService.cancelMyOrder(10L)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(porudzbinaRepo, never()).save(any());
    }

    @Test
    void testCancelMyOrderNePostojiBaca404() {
        setupSecurityContext("korisnik@gmail.com");

        when(korisnikRepo.findByEmail("korisnik@gmail.com")).thenReturn(Optional.of(korisnik(1L, "korisnik@gmail.com")));
        when(porudzbinaRepo.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> porudzbinaService.cancelMyOrder(99L)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(porudzbinaRepo, never()).save(any());
    }

}
