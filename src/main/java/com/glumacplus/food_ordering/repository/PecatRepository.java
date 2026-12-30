package com.glumacplus.food_ordering.repository;

import com.glumacplus.food_ordering.model.Pecat;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Pečati na pečat-karticama gostiju. */
public interface PecatRepository extends JpaRepository<Pecat, Long> {

    /** Koliko slobodnih (nepotrošenih) pečata gost ima. */
    long countByKorisnik_IdAndPotrosenUIsNull(Long korisnikId);

    /** Slobodni pečati gosta, od najstarijeg. */
    List<Pecat> findByKorisnik_IdAndPotrosenUIsNullOrderByIdAsc(Long korisnikId, Limit limit);

    /** Pečati potrošeni na gratis palačinku u zadatoj porudžbini. */
    List<Pecat> findByPotrosenU_Id(Long porudzbinaId);
}
