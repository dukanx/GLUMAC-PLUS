package com.glumacplus.food_ordering.repository;

import com.glumacplus.food_ordering.model.Korisnik;
import com.glumacplus.food_ordering.model.Uloga;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.NonNull;

import java.util.List;
import java.util.Optional;

public interface KorisnikRepository extends JpaRepository<Korisnik, Long> {

    /**
     * Lista korisnika za admin panel, sa loyalty programom u istom upitu.
     *
     * <p>{@code loyaltyProgram} je {@code @ManyToOne} bez {@code fetch}, dakle
     * EAGER, pa ga Hibernate bez ovoga dohvata zasebnim upitom po <em>različitom</em>
     * programu (mereno: 3 upita umesto 1). Nije N+1 koji raste sa brojem korisnika —
     * program se keširа u persistence contextu — ali su to suvišna mrežna
     * putovanja na svaki poziv, jer svaki HTTP zahtev dobija nov context.</p>
     */
    @Override
    @EntityGraph(attributePaths = "loyaltyProgram")
    @NonNull
    List<Korisnik> findAll();

    /**
     * <p>{@code @EntityGraph} iz istog razloga kao gore, ali ovde je uzrok manje
     * očigledan: {@code findById} ide preko {@code EntityManager.find()}, koji
     * EAGER {@code @ManyToOne} spaja u isti {@code SELECT}. Izvedeni upit kao
     * ovaj to ne radi — vraća korisnika pa tek onda zasebnim upitom njegov
     * loyalty program. Pogađa i prijavu, koja korisnika traži baš po e-mailu.</p>
     */
    @EntityGraph(attributePaths = "loyaltyProgram")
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
