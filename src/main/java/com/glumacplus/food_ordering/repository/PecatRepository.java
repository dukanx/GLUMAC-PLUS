package com.glumacplus.food_ordering.repository;

import com.glumacplus.food_ordering.dto.PecatiGostaDto;
import com.glumacplus.food_ordering.model.Pecat;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/** Pečati na pečat-karticama gostiju. */
public interface PecatRepository extends JpaRepository<Pecat, Long> {

    /** Koliko slobodnih (nepotrošenih) pečata gost ima. */
    long countByKorisnik_IdAndPotrosenUIsNull(Long korisnikId);

    /** Slobodni pečati gosta, od najstarijeg. */
    List<Pecat> findByKorisnik_IdAndPotrosenUIsNullOrderByIdAsc(Long korisnikId, Limit limit);

    /** Pečati potrošeni na gratis palačinku u zadatoj porudžbini. */
    List<Pecat> findByPotrosenU_Id(Long porudzbinaId);

    /** Slobodni pečati gosta, od najnovijeg; ručna ispravka skida poslednje upisane. */
    List<Pecat> findByKorisnik_IdAndPotrosenUIsNullOrderByIdDesc(Long korisnikId, Limit limit);

    /** Broj slobodnih pečata po gostu; gosti bez ijednog se ne pojavljuju. */
    @Query("""
            select new com.glumacplus.food_ordering.dto.PecatiGostaDto(p.korisnik.id, count(p))
            from Pecat p
            where p.potrosenU is null
            group by p.korisnik.id
            """)
    List<PecatiGostaDto> slobodniPoGostu();

    /** Koliko je pečata upisano u periodu; kraj perioda je isključiv. */
    long countByDatumGreaterThanEqualAndDatumLessThan(LocalDateTime od, LocalDateTime doVremena);

    /** Koje od zadatih porudžbina su donele pečat. */
    @Query("select p.porudzbina.id from Pecat p where p.porudzbina.id in :ids")
    Set<Long> nadjiPorudzbineSaPecatom(@Param("ids") Collection<Long> ids);
}
