package com.glumacplus.food_ordering.service;

import com.glumacplus.food_ordering.dto.RadnoVremeDto;
import com.glumacplus.food_ordering.dto.RadnoVremeMapper;
import com.glumacplus.food_ordering.dto.RadnoVremeViewDto;
import com.glumacplus.food_ordering.model.DanUNedelji;
import com.glumacplus.food_ordering.model.RadnoVreme;
import com.glumacplus.food_ordering.repository.RadnoVremeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Servis za upravljanje radnim vremenom restorana.
 *
 * @author Nikola Dukić
 * @version 1.0
 */
@Service
@Transactional
public class RadnoVremeService {

    private final RadnoVremeRepository repository;
    private final Clock clock;

    /**
     * Kreira servis sa potrebnim zavisnostima.
     *
     * @param repository repozitorijum radnog vremena
     * @param clock sat aplikacije (za proveru trenutnog radnog vremena)
     */
    public RadnoVremeService(RadnoVremeRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /**
     * Da li je restoran trenutno u radnom vremenu. Ako nijedan dan nije
     * označen kao radni, lokal je <b>zatvoren</b>. Ranije je u tom slučaju bio
     * „otvoren 0–24", pa bi vlasnik koji isključi sve dane (npr. zbog odmora)
     * dobio suprotno od onoga što je hteo. Jedinstveno mesto istine —
     * koriste ga i {@link PorudzbinaService} (blokada poručivanja van radnog
     * vremena) i {@link SmenaService} (automatsko otvaranje/zatvaranje smene).
     *
     * <p>Interval preko ponoći pripada danu u kom <b>počinje</b>: petak 18–02
     * znači da je otvoreno i u subotu do 02h, bez obzira na to da li subota
     * uopšte radi. Zato se posle ponoći gleda i jučerašnji raspored. Ranije se
     * gledao samo današnji dan, pa je rep petka zavisio od subotnjeg reda.</p>
     *
     * @return {@code true} ako je trenutno u okviru nekog aktivnog intervala
     */
    public boolean jeOtvorenoSada() {
        LocalDateTime now = LocalDateTime.now(clock);
        DanUNedelji danas = mapDan(now.getDayOfWeek());
        DanUNedelji juce = mapDan(now.getDayOfWeek().minus(1));
        LocalTime vreme = now.toLocalTime();

        // Jedan upit za sve aktivne dane (najviše 7 redova), pa filtriranje u Javi.
        return repository.findByAktivno(true).stream().anyMatch(interval ->
                (interval.getDan() == danas && pocinjeDanas(vreme, interval))
                || (interval.getDan() == juce && trajeOdJuce(vreme, interval)));
    }

    /** Deo intervala koji pada u dan u kom interval počinje. */
    private boolean pocinjeDanas(LocalTime vreme, RadnoVreme interval) {
        LocalTime od = interval.getOdVremena();
        LocalTime doV = interval.getDoVremena();
        if (!od.isAfter(doV)) {
            return !vreme.isBefore(od) && !vreme.isAfter(doV);
        }
        // Prelazi ponoć: danas važi samo od početka do kraja dana.
        return !vreme.isBefore(od);
    }

    /** Rep jučerašnjeg intervala koji je prešao ponoć. */
    private boolean trajeOdJuce(LocalTime vreme, RadnoVreme interval) {
        LocalTime od = interval.getOdVremena();
        LocalTime doV = interval.getDoVremena();
        return od.isAfter(doV) && !vreme.isAfter(doV);
    }

    private DanUNedelji mapDan(DayOfWeek dow) {
        return switch (dow) {
            case MONDAY -> DanUNedelji.PONEDELJAK;
            case TUESDAY -> DanUNedelji.UTORAK;
            case WEDNESDAY -> DanUNedelji.SREDA;
            case THURSDAY -> DanUNedelji.CETVRTAK;
            case FRIDAY -> DanUNedelji.PETAK;
            case SATURDAY -> DanUNedelji.SUBOTA;
            case SUNDAY -> DanUNedelji.NEDELJA;
        };
    }

    /**
     * Vraća sve unose radnog vremena.
     *
     * @return lista svih unosa radnog vremena
     */
    public List<RadnoVremeViewDto> getAll() {
        return repository.findAll().stream()
                .map(RadnoVremeMapper::toViewDto)
                .collect(Collectors.toList());
    }

    /**
     * Vraća sve aktivne unose radnog vremena.
     *
     * @return lista aktivnih unosa radnog vremena
     */
    public List<RadnoVremeViewDto> getAktivna() {
        return repository.findByAktivno(true).stream()
                .map(RadnoVremeMapper::toViewDto)
                .collect(Collectors.toList());
    }

    /**
     * Vraća radno vreme po identifikatoru.
     *
     * @param id identifikator radnog vremena
     * @return pronađeno radno vreme
     * @throws ResponseStatusException sa statusom 404 ako radno vreme ne postoji
     */
    public RadnoVremeViewDto getById(Long id) {
        RadnoVreme radnoVreme = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radno vreme nije pronađeno"));
        return RadnoVremeMapper.toViewDto(radnoVreme);
    }

    /**
     * Vraća radno vreme za zadati dan u nedelji.
     *
     * @param dan dan u nedelji
     * @return pronađeno radno vreme
     * @throws ResponseStatusException sa statusom 404 ako radno vreme za dan ne postoji
     */
    public RadnoVremeViewDto getByDan(DanUNedelji dan) {
        RadnoVreme radnoVreme = repository.findByDan(dan)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radno vreme za dan " + dan + " nije pronađeno"));
        return RadnoVremeMapper.toViewDto(radnoVreme);
    }

    /**
     * Kreira novi unos radnog vremena.
     *
     * @param radnoVremeDto podaci o novom radnom vremenu
     * @return kreirano radno vreme
     */
    public RadnoVremeViewDto create(RadnoVremeDto radnoVremeDto) {
        RadnoVreme radnoVreme = RadnoVremeMapper.toEntity(radnoVremeDto);
        radnoVreme = repository.save(radnoVreme);
        return RadnoVremeMapper.toViewDto(radnoVreme);
    }

    /**
     * Ažurira postojeći unos radnog vremena.
     *
     * @param id identifikator radnog vremena koje se ažurira
     * @param radnoVremeData novi podaci o radnom vremenu
     * @return ažurirano radno vreme
     * @throws ResponseStatusException sa statusom 404 ako radno vreme ne postoji
     */
    public RadnoVremeViewDto update(Long id, RadnoVremeDto radnoVremeData) {
        RadnoVreme existing = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radno vreme nije pronađeno"));

        existing.setDan(radnoVremeData.getDan());
        existing.setOdVremena(radnoVremeData.getOdVremena());
        existing.setDoVremena(radnoVremeData.getDoVremena());
        if (radnoVremeData.getAktivno() != null) {
            existing.setAktivno(radnoVremeData.getAktivno());
        }

        existing = repository.save(existing);
        return RadnoVremeMapper.toViewDto(existing);
    }

    /**
     * Briše unos radnog vremena po identifikatoru.
     *
     * @param id identifikator radnog vremena koje se briše
     * @throws ResponseStatusException sa statusom 404 ako radno vreme ne postoji
     */
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Radno vreme nije pronađeno");
        }
        repository.deleteById(id);
    }
}
