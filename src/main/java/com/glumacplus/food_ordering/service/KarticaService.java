package com.glumacplus.food_ordering.service;

import com.glumacplus.food_ordering.config.KarticaPravila;
import com.glumacplus.food_ordering.dto.KarticaViewDto;
import com.glumacplus.food_ordering.model.Korisnik;
import com.glumacplus.food_ordering.model.Pecat;
import com.glumacplus.food_ordering.model.Porudzbina;
import com.glumacplus.food_ordering.model.Proizvod;
import com.glumacplus.food_ordering.repository.KorisnikRepository;
import com.glumacplus.food_ordering.repository.PecatRepository;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Pečat-kartica: dodela pečata, trošenje na gratis palačinku i vraćanje kad se
 * porudžbina otkaže.
 *
 * <p>Metode koje menjaju pečate zove {@link PorudzbinaService} unutar svoje
 * transakcije, pa se porudžbina i njeni pečati uvek upišu zajedno ili nikako.</p>
 *
 * @author Nikola Dukić
 * @version 1.0
 */
@Service
@Transactional
public class KarticaService {

    private final PecatRepository pecatRepo;
    private final KorisnikRepository korisnikRepo;
    private final KarticaPravila pravila;
    private final Clock appClock;

    public KarticaService(PecatRepository pecatRepo, KorisnikRepository korisnikRepo,
                          KarticaPravila pravila, Clock appClock) {
        this.pecatRepo = pecatRepo;
        this.korisnikRepo = korisnikRepo;
        this.pravila = pravila;
        this.appClock = appClock;
    }

    /** Pravila kartice, ista za sve goste. */
    public KarticaPravila pravila() {
        return pravila;
    }

    /**
     * Stanje kartice prijavljenog gosta.
     *
     * @return pečati na kartici koja se puni i broj punih kartica
     * @throws ResponseStatusException sa statusom 401 ako korisnik nije prijavljen
     */
    @Transactional(readOnly = true)
    public KarticaViewDto mojaKartica() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Korisnik k = korisnikRepo.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Niste ulogovani"));

        int slobodni = Math.toIntExact(pecatRepo.countByKorisnik_IdAndPotrosenUIsNull(k.getId()));
        int puna = pravila.pecataZaGratis();
        return new KarticaViewDto(slobodni % puna, puna, slobodni / puna);
    }

    /**
     * Upisuje pečat za preuzetu porudžbinu, ako je plaćeno dovoljno. Gleda se
     * plaćen iznos, dakle bez gratis palačinke.
     *
     * @param porudzbina upravo preuzeta porudžbina
     * @return {@code true} ako je pečat upisan
     */
    public boolean dodeliPecat(Porudzbina porudzbina) {
        if (porudzbina.getUkupanIznos().compareTo(BigDecimal.valueOf(pravila.minimalanIznos())) < 0) {
            return false;
        }
        pecatRepo.save(new Pecat(porudzbina.getKorisnik(), porudzbina, LocalDateTime.now(appClock)));
        return true;
    }

    /**
     * Koje od zadatih porudžbina su donele pečat, za prikaz u istoriji. Čita se
     * iz pečata, a ne računa iz iznosa, da istorija ostane tačna i kad se
     * najmanji iznos promeni.
     *
     * @param porudzbinaIds identifikatori porudžbina
     * @return identifikatori onih koje su donele pečat
     */
    @Transactional(readOnly = true)
    public Set<Long> donelePecat(Collection<Long> porudzbinaIds) {
        return porudzbinaIds.isEmpty() ? Set.of() : pecatRepo.nadjiPorudzbineSaPecatom(porudzbinaIds);
    }

    /**
     * Proverava da li izabrani proizvod sme da bude gratis. Gleda se cena same
     * palačinke; dodaci se plaćaju, pa ne ulaze u granicu.
     *
     * @param proizvod izabrani proizvod
     * @param kolicina broj komada na gratis stavci
     * @throws ResponseStatusException sa statusom 400 ako ne sme
     */
    public void proveriGratis(Proizvod proizvod, int kolicina) {
        if (kolicina != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Gratis je jedna palačinka po porudžbini.");
        }
        if (!proizvod.jePalacinka()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "'" + proizvod.getNaziv() + "' nije palačinka, pa ne može da bude gratis.");
        }
        if (proizvod.getCena().compareTo(BigDecimal.valueOf(pravila.najvisaCena())) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Gratis može da bude palačinka do " + pravila.najvisaCena() + " RSD.");
        }
    }

    /**
     * Troši najstarije pečate na gratis palačinku u ovoj porudžbini.
     *
     * <p>Mora da se pozove dok je red korisnika zaključan
     * ({@link KorisnikRepository#zakljucaj}). Bez brave bi dve istovremene
     * porudžbine videle istih 5 pečata i obe dobile gratis palačinku.</p>
     *
     * @param porudzbina upisana porudžbina sa gratis stavkom
     * @throws ResponseStatusException sa statusom 409 ako gost nema punu karticu
     */
    public void potrosiPecate(Porudzbina porudzbina) {
        List<Pecat> slobodni = pecatRepo.findByKorisnik_IdAndPotrosenUIsNullOrderByIdAsc(
                porudzbina.getKorisnikId(), Limit.of(pravila.pecataZaGratis()));
        if (slobodni.size() < pravila.pecataZaGratis()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Kartica još nije puna, pa gratis palačinka ne može da se iskoristi.");
        }
        slobodni.forEach(p -> p.potrosi(porudzbina));
    }

    /**
     * Vraća pečate potrošene u otkazanoj porudžbini. Ako porudžbina nije imala
     * gratis palačinku, ne radi ništa.
     *
     * @param porudzbina otkazana porudžbina
     */
    public void vratiPecate(Porudzbina porudzbina) {
        pecatRepo.findByPotrosenU_Id(porudzbina.getId()).forEach(Pecat::oslobodi);
    }
}
