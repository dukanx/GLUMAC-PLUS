package com.glumacplus.food_ordering.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Jedan pečat na pečat-kartici gosta.
 *
 * <p>Pečat je red u bazi, a ne broj na korisniku, da bi se znalo od koje
 * porudžbine je i u kojoj je potrošen. Slobodan je dok je {@code potrosenU}
 * prazan.</p>
 *
 * @author Nikola Dukić
 * @version 1.0
 */
@Entity
@Table(name = "pecat")
public class Pecat {

    /** Jedinstveni identifikator pečata. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Gost kome pečat pripada. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "korisnik_id", nullable = false)
    private Korisnik korisnik;

    /** Porudžbina koja je donela pečat, ili {@code null} ako ga je dodao admin. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "porudzbina_id", unique = true)
    private Porudzbina porudzbina;

    /** Porudžbina u kojoj je potrošen na gratis palačinku, ili {@code null} dok je slobodan. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "potrosen_u_id")
    private Porudzbina potrosenU;

    /** Kad je pečat upisan. */
    @Column(nullable = false)
    private LocalDateTime datum;

    /** Podrazumevani konstruktor, za Hibernate. */
    protected Pecat() {}

    /**
     * Kreira slobodan pečat.
     *
     * @param korisnik gost kome pečat pripada
     * @param porudzbina porudžbina koja ga je donela, ili {@code null} za ručno dodat
     * @param datum trenutak upisa
     */
    public Pecat(Korisnik korisnik, Porudzbina porudzbina, LocalDateTime datum) {
        this.korisnik = korisnik;
        this.porudzbina = porudzbina;
        this.datum = datum;
    }

    /** @return identifikator pečata */
    public Long getId() { return id; }

    /** @return gost kome pečat pripada */
    public Korisnik getKorisnik() { return korisnik; }

    /** @return porudžbina koja je donela pečat, ili {@code null} */
    public Porudzbina getPorudzbina() { return porudzbina; }

    /** @return porudžbina u kojoj je potrošen, ili {@code null} ako je slobodan */
    public Porudzbina getPotrosenU() { return potrosenU; }

    /** @return trenutak upisa */
    public LocalDateTime getDatum() { return datum; }

    /**
     * Troši pečat na gratis palačinku u zadatoj porudžbini.
     *
     * @param porudzbina porudžbina sa gratis palačinkom
     */
    public void potrosi(Porudzbina porudzbina) { this.potrosenU = porudzbina; }

    /** Vraća pečat među slobodne, jer je porudžbina u kojoj je potrošen otkazana. */
    public void oslobodi() { this.potrosenU = null; }
}
