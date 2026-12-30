package com.glumacplus.food_ordering.repository;

import com.glumacplus.food_ordering.model.Porudzbina;
import com.glumacplus.food_ordering.model.StatusPorudzbine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * {@code JpaSpecificationExecutor} je tu zbog pretrage istorije u admin panelu:
 * filteri su opcioni, a `Specification` gradi upit samo od onih koji su zadati.
 * Ranije napisan {@code @Query} sa uslovima oblika {@code (:param is null or ...)}
 * padao je na Postgresu sa „could not determine data type of parameter" — baza ne
 * može da zaključi tip parametra koji se poredi sa NULL.
 */
@Repository
public interface PorudzbinaRepository extends JpaRepository<Porudzbina, Long>, JpaSpecificationExecutor<Porudzbina> {

    Page<Porudzbina> findByKorisnik_Id(Long korisnikId, Pageable pageable);


    Page<Porudzbina> findByStatus(StatusPorudzbine status, Pageable pageable);


    long countByKorisnik_IdAndStatusIn(Long korisnikId, List<StatusPorudzbine> statusi);

    List<Porudzbina> findByKorisnik_IdAndStatusInOrderByIdAsc(Long korisnikId, List<StatusPorudzbine> statusi);

    /** Porudžbina koju je kupac već napravio zahtevom sa ovim ključem, ako postoji. */
    Optional<Porudzbina> findByKorisnik_IdAndKljucZahteva(Long korisnikId, UUID kljucZahteva);

    /**
     * Prihod i broj porudžbina u periodu, jednim upitom.
     *
     * <p>Sabira se {@code ukupanIznos} — ono što je stvarno naplaćeno, posle
     * gratis palačinke. Razlika prema {@code originalnaCena} vraća se posebno kao
     * ukupno dat popust; gde popusta nije bilo, {@code originalnaCena} je NULL,
     * pa se u tom slučaju uzima sam iznos i razlika ispadne nula.</p>
     *
     * <p>Sabiranje je na bazi, a ne nad učitanim porudžbinama, jer broj
     * porudžbina raste zauvek — dohvatanje svih realizovanih samo da bi se
     * sabrale poskupljuje se svakog dana.</p>
     *
     * @param status status koji se broji (za promet: {@code REALIZOVANA})
     * @param od početak perioda, uključivo
     * @param doVremena kraj perioda, ISKLJUČIVO
     * @return projekcija sa prihodom, brojem i popustom; polja su {@code null} ako u periodu nema porudžbina
     */
    @Query("""
            select sum(p.ukupanIznos) as prihod,
                   count(p) as broj,
                   sum(coalesce(p.originalnaCena, p.ukupanIznos) - p.ukupanIznos) as popust
            from Porudzbina p
            where p.status = :status
              and p.datum >= :od
              and p.datum < :doVremena
            """)
    PrihodProjekcija prihodZaPeriod(@Param("status") StatusPorudzbine status,
                                    @Param("od") LocalDateTime od,
                                    @Param("doVremena") LocalDateTime doVremena);

    /**
     * Broj porudžbina po statusu u periodu — svi statusi odjednom, jednim upitom.
     *
     * @param od početak perioda, uključivo
     * @param doVremena kraj perioda, isključivo
     * @return parovi {@code [status, broj]}; statusi bez ijedne porudžbine se ne pojavljuju
     */
    @Query("""
            select p.status, count(p)
            from Porudzbina p
            where p.datum >= :od
              and p.datum < :doVremena
            group by p.status
            """)
    List<Object[]> brojPoStatusu(@Param("od") LocalDateTime od,
                                 @Param("doVremena") LocalDateTime doVremena);

    /**
     * Prihod po danima, za grafikon.
     *
     * <p>Grupiše se po {@code year/month/day}, a ne po {@code cast(... as date)},
     * da upit ostane čist JPQL — bez oslanjanja na Postgresov {@code date_trunc}.
     * Dani bez ijedne porudžbine se ne vraćaju; popunjava ih servis, inače bi
     * grafikon preskočio prazan dan i slagao o razmaku.</p>
     *
     * @param status status koji se broji
     * @param od početak perioda, uključivo
     * @param doVremena kraj perioda, isključivo
     * @return redovi {@code [godina, mesec, dan, prihod, broj]}, poređani hronološki
     */
    @Query("""
            select year(p.datum), month(p.datum), day(p.datum),
                   sum(p.ukupanIznos), count(p)
            from Porudzbina p
            where p.status = :status
              and p.datum >= :od
              and p.datum < :doVremena
            group by year(p.datum), month(p.datum), day(p.datum)
            order by year(p.datum), month(p.datum), day(p.datum)
            """)
    List<Object[]> prihodPoDanima(@Param("status") StatusPorudzbine status,
                                  @Param("od") LocalDateTime od,
                                  @Param("doVremena") LocalDateTime doVremena);

    /**
     * Sažetak smene za panel zaposlenog: promet, broj porudžbina i prosečno
     * procenjeno vreme pripreme u periodu.
     *
     * <p>Zaseban od {@link #prihodZaPeriod}, jer smeni treba prosek pripreme, a
     * analitici popust. {@code avg} preskače porudžbine bez procene, isto kao
     * ranije filtriranje u Javi.</p>
     *
     * @param status status koji se broji (za smenu: {@code REALIZOVANA})
     * @param od početak perioda, uključivo
     * @param doVremena kraj perioda, ISKLJUČIVO
     * @return projekcija; promet i prosek su {@code null} ako u periodu nema porudžbina
     */
    @Query("""
            select sum(p.ukupanIznos) as promet,
                   count(p) as broj,
                   avg(p.procenjenoVreme) as prosecnaPriprema
            from Porudzbina p
            where p.status = :status
              and p.datum >= :od
              and p.datum < :doVremena
            """)
    SmenaProjekcija sazetakSmene(@Param("status") StatusPorudzbine status,
                                 @Param("od") LocalDateTime od,
                                 @Param("doVremena") LocalDateTime doVremena);

    /**
     * Koliko gostiju ima svoju prvu preuzetu porudžbinu u periodu.
     *
     * @param status status koji se broji (REALIZOVANA)
     * @param od početak perioda, uključivo
     * @param doVremena kraj perioda, ISKLJUČIVO
     * @return broj gostiju
     */
    @Query("""
            select count(p)
            from Porudzbina p
            where p.status = :status
              and p.datum >= :od
              and p.datum < :doVremena
              and not exists (
                  select 1 from Porudzbina ranija
                  where ranija.korisnik = p.korisnik
                    and ranija.status = :status
                    and ranija.id < p.id)
            """)
    long gostijuPrviPut(@Param("status") StatusPorudzbine status,
                        @Param("od") LocalDateTime od,
                        @Param("doVremena") LocalDateTime doVremena);

    /**
     * Koliko se gostiju iz {@link #gostijuPrviPut} vratilo u zadatom roku.
     *
     * <p>Druga porudžbina istog dana se ne broji: to je najčešće piće uz već
     * naručenu palačinku, a ne novi dolazak.</p>
     *
     * @param rokDana koliko dana posle prve porudžbine se gleda
     * @return broj gostiju
     */
    @Query("""
            select count(p)
            from Porudzbina p
            where p.status = :status
              and p.datum >= :od
              and p.datum < :doVremena
              and not exists (
                  select 1 from Porudzbina ranija
                  where ranija.korisnik = p.korisnik
                    and ranija.status = :status
                    and ranija.id < p.id)
              and exists (
                  select 1 from Porudzbina kasnija
                  where kasnija.korisnik = p.korisnik
                    and kasnija.status = :status
                    and cast(kasnija.datum as LocalDate) > cast(p.datum as LocalDate)
                    and kasnija.datum <= p.datum + :rokDana day)
            """)
    long gostijuKojiSuSeVratili(@Param("status") StatusPorudzbine status,
                                @Param("od") LocalDateTime od,
                                @Param("doVremena") LocalDateTime doVremena,
                                @Param("rokDana") int rokDana);

    /**
     * Gratis palačinke u periodu: koliko ih je i koliko vrede po ceni iz menija.
     *
     * @return projekcija; {@code vrednost} je {@code null} ako ih nije bilo
     */
    @Query("""
            select count(s) as broj, sum(s.cena) as vrednost
            from StavkaPorudzbine s
            where s.gratis = true
              and s.porudzbina.status = :status
              and s.porudzbina.datum >= :od
              and s.porudzbina.datum < :doVremena
            """)
    GratisProjekcija gratisZaPeriod(@Param("status") StatusPorudzbine status,
                                    @Param("od") LocalDateTime od,
                                    @Param("doVremena") LocalDateTime doVremena);

    /** Zbir gratis palačinki; imena se poklapaju sa aliasima u upitu. */
    interface GratisProjekcija {
        long getBroj();

        BigDecimal getVrednost();
    }

    /** Jedan red sažetka smene; imena se poklapaju sa aliasima u upitu. */
    interface SmenaProjekcija {
        BigDecimal getPromet();

        long getBroj();

        Double getProsecnaPriprema();
    }

    /** Jedan red sažetka prometa; imena se poklapaju sa aliasima u upitu. */
    interface PrihodProjekcija {
        BigDecimal getPrihod();

        long getBroj();

        BigDecimal getPopust();
    }
}
