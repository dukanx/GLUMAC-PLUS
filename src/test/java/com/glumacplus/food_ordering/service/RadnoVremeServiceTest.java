package com.glumacplus.food_ordering.service;

import com.glumacplus.food_ordering.dto.RadnoVremeDto;
import com.glumacplus.food_ordering.dto.RadnoVremeViewDto;
import com.glumacplus.food_ordering.model.DanUNedelji;
import com.glumacplus.food_ordering.model.RadnoVreme;
import com.glumacplus.food_ordering.repository.RadnoVremeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RadnoVremeServiceTest {

    @Mock
    RadnoVremeRepository repository;

    RadnoVremeService radnoVremeService;

    // Clock fiksiran na 2026-01-01T10:00 UTC (četvrtak, 10h).
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneId.of("UTC"));

    @BeforeEach
    void setUp() {
        radnoVremeService = new RadnoVremeService(repository, CLOCK);
    }

    @AfterEach
    void tearDown() {
        radnoVremeService = null;
    }

    private RadnoVreme radnoVreme(Long id, DanUNedelji dan) {
        RadnoVreme rv = new RadnoVreme(dan, LocalTime.of(8, 0), LocalTime.of(22, 0), true);
        rv.setId(id);
        return rv;
    }

    private RadnoVremeDto dto(DanUNedelji dan, LocalTime od, LocalTime doV, Boolean aktivno) {
        RadnoVremeDto dto = new RadnoVremeDto();
        dto.setDan(dan);
        dto.setOdVremena(od);
        dto.setDoVremena(doV);
        dto.setAktivno(aktivno);
        return dto;
    }

    // SO: getById

    @Test
    void testGetByIdUspesno() {
        RadnoVreme rv = radnoVreme(1L, DanUNedelji.PONEDELJAK);
        when(repository.findById(1L)).thenReturn(Optional.of(rv));

        RadnoVremeViewDto result = radnoVremeService.getById(1L);

        assertEquals(DanUNedelji.PONEDELJAK, result.getDan());
        assertEquals(LocalTime.of(8, 0), result.getOdVremena());
        assertEquals(LocalTime.of(22, 0), result.getDoVremena());
    }

    @Test
    void testGetByIdNePostojiBaca404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> radnoVremeService.getById(99L)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    // SO: create

    @Test
    void testCreateUspesno() {
        RadnoVremeDto dto = dto(DanUNedelji.UTORAK, LocalTime.of(9, 0), LocalTime.of(17, 0), true);
        when(repository.save(any(RadnoVreme.class))).thenAnswer(inv -> inv.getArgument(0));

        RadnoVremeViewDto result = radnoVremeService.create(dto);

        ArgumentCaptor<RadnoVreme> captor = ArgumentCaptor.forClass(RadnoVreme.class);
        verify(repository).save(captor.capture());
        RadnoVreme zaSnimanje = captor.getValue();

        assertEquals(DanUNedelji.UTORAK, zaSnimanje.getDan());
        assertEquals(LocalTime.of(9, 0), zaSnimanje.getOdVremena());
        assertEquals(LocalTime.of(17, 0), zaSnimanje.getDoVremena());
        assertTrue(zaSnimanje.getAktivno());
        assertEquals(DanUNedelji.UTORAK, result.getDan());
    }

    // SO: update

    @Test
    void testUpdateUspesno() {
        RadnoVreme postojece = radnoVreme(1L, DanUNedelji.SREDA);

        RadnoVremeDto dto = dto(DanUNedelji.SREDA, LocalTime.of(10, 0), LocalTime.of(20, 0), false);

        when(repository.findById(1L)).thenReturn(Optional.of(postojece));
        when(repository.save(any(RadnoVreme.class))).thenAnswer(inv -> inv.getArgument(0));

        RadnoVremeViewDto result = radnoVremeService.update(1L, dto);

        assertEquals(LocalTime.of(10, 0), result.getOdVremena());
        assertEquals(LocalTime.of(20, 0), result.getDoVremena());
        assertFalse(result.getAktivno());

        ArgumentCaptor<RadnoVreme> captor = ArgumentCaptor.forClass(RadnoVreme.class);
        verify(repository).save(captor.capture());
        assertEquals(LocalTime.of(10, 0), captor.getValue().getOdVremena());
    }

    @Test
    void testUpdateAktivnoNullZadrzavaStaro() {
        RadnoVreme postojece = radnoVreme(1L, DanUNedelji.SREDA);

        RadnoVremeDto dto = dto(DanUNedelji.SREDA, LocalTime.of(10, 0), LocalTime.of(20, 0), null);

        when(repository.findById(1L)).thenReturn(Optional.of(postojece));
        when(repository.save(any(RadnoVreme.class))).thenAnswer(inv -> inv.getArgument(0));

        RadnoVremeViewDto result = radnoVremeService.update(1L, dto);

        // ostalo se promenilo, ali aktivno je ostalo true jer je u dto bilo null
        assertEquals(LocalTime.of(10, 0), result.getOdVremena());
        assertTrue(result.getAktivno());
    }

    @Test
    void testUpdateNePostojiBaca404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> radnoVremeService.update(99L, new RadnoVremeDto())
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(repository, never()).save(any());
    }

    // SO: delete

    @Test
    void testDeleteUspesno() {
        when(repository.existsById(1L)).thenReturn(true);

        radnoVremeService.delete(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void testDeleteNePostojiBaca404() {
        when(repository.existsById(99L)).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> radnoVremeService.delete(99L)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(repository, never()).deleteById(any());
    }

    // SO: jeOtvorenoSada

    @Test
    void testJeOtvorenoSadaBezAktivnogRadnogVremenaVracaFalse() {
        when(repository.findByAktivno(true)).thenReturn(List.of());

        assertFalse(radnoVremeService.jeOtvorenoSada());
    }

    @Test
    void testJeOtvorenoSadaUnutarIntervalaVracaTrue() {
        // Clock je četvrtak 10h; interval 08–22 pokriva ovo vreme.
        when(repository.findByAktivno(true)).thenReturn(List.of(radnoVreme(1L, DanUNedelji.CETVRTAK)));

        assertTrue(radnoVremeService.jeOtvorenoSada());
    }

    @Test
    void testJeOtvorenoSadaVanIntervalaVracaFalse() {
        // Clock je četvrtak 10h; interval 14–22 ne pokriva ovo vreme.
        RadnoVreme cetvrtak = new RadnoVreme(DanUNedelji.CETVRTAK, LocalTime.of(14, 0), LocalTime.of(22, 0), true);
        when(repository.findByAktivno(true)).thenReturn(List.of(cetvrtak));

        assertFalse(radnoVremeService.jeOtvorenoSada());
    }

    @Test
    void testJeOtvorenoSadaDrugiDanSeNeRacuna() {
        // Četvrtak 10h, a radi samo sreda 08–22 (ne prelazi ponoć).
        when(repository.findByAktivno(true)).thenReturn(List.of(radnoVreme(1L, DanUNedelji.SREDA)));

        assertFalse(radnoVremeService.jeOtvorenoSada());
    }

    // Interval preko ponoći pripada danu u kom počinje.

    /** Servis sa satom podešenim na zadati trenutak (UTC). */
    private RadnoVremeService uTrenutku(String instant) {
        return new RadnoVremeService(repository, Clock.fixed(Instant.parse(instant), ZoneId.of("UTC")));
    }

    @Test
    void testPetakPrekoPonociRadiISubotomUJedanIakoSubotaNeRadi() {
        // 2026-01-03 je subota. Petak 18–02, subota nije radni dan.
        RadnoVreme petak = new RadnoVreme(DanUNedelji.PETAK, LocalTime.of(18, 0), LocalTime.of(2, 0), true);
        when(repository.findByAktivno(true)).thenReturn(List.of(petak));

        assertTrue(uTrenutku("2026-01-03T01:00:00Z").jeOtvorenoSada());
        assertFalse(uTrenutku("2026-01-03T03:00:00Z").jeOtvorenoSada());
    }

    @Test
    void testRepSubotnjegIntervalaNeOtvaraSubotuPosleNormalnogPetka() {
        // Petak 10–22, subota 18–02. Subota u 01h je rep PETKA, a petak je zatvorio u 22h.
        RadnoVreme petak = new RadnoVreme(DanUNedelji.PETAK, LocalTime.of(10, 0), LocalTime.of(22, 0), true);
        RadnoVreme subota = new RadnoVreme(DanUNedelji.SUBOTA, LocalTime.of(18, 0), LocalTime.of(2, 0), true);
        when(repository.findByAktivno(true)).thenReturn(List.of(petak, subota));

        assertFalse(uTrenutku("2026-01-03T01:00:00Z").jeOtvorenoSada());
        assertTrue(uTrenutku("2026-01-03T19:00:00Z").jeOtvorenoSada());
    }

    @Test
    void testNedeljaPrekoPonociPrelaziUPonedeljak() {
        // 2026-01-05 je ponedeljak; prelaz nedelja → ponedeljak (DayOfWeek.minus kruži).
        RadnoVreme nedelja = new RadnoVreme(DanUNedelji.NEDELJA, LocalTime.of(20, 0), LocalTime.of(1, 30), true);
        when(repository.findByAktivno(true)).thenReturn(List.of(nedelja));

        assertTrue(uTrenutku("2026-01-05T01:00:00Z").jeOtvorenoSada());
    }
}
