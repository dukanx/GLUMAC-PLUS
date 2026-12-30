package com.glumacplus.food_ordering.repository;

import com.glumacplus.food_ordering.model.Korisnik;
import com.glumacplus.food_ordering.model.Uloga;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface KorisnikRepository extends JpaRepository<Korisnik, Long> {

    Optional<Korisnik> findByEmail(String email);

    boolean existsByEmail(String email);

    /**
     * Da li postoji bar jedan korisnik sa datom ulogom. Koristi ga
     * {@code AdminBootstrap} da napravi prvog admina samo ako nijedan ne postoji.
     *
     * @param uloga uloga koja se traži
     * @return {@code true} ako takav korisnik postoji
     */
    boolean existsByUloga(Uloga uloga);

    /**
     * Zaključava red korisnika do kraja transakcije ({@code SELECT ... FOR UPDATE}).
     *
     * <p>Služi da se istovremeni zahtevi <em>istog</em> kupca poređaju jedan iza
     * drugog: drugi na ovoj liniji čeka dok prvi ne završi transakciju. Zahtevi
     * različitih kupaca se ne čekaju. Mora da se pozove unutar transakcije.</p>
     *
     * @param id identifikator korisnika
     * @return zaključani korisnik
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select k from Korisnik k where k.id = :id")
    Optional<Korisnik> zakljucaj(@Param("id") Long id);
}
