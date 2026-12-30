package com.glumacplus.food_ordering.model;

import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

/**
 * Predstavlja korisnika sistema za naručivanje hrane.
 *
 * <p>Korisnik može biti administrator, zaposleni ili obični korisnik koji
 * naručuje hranu. Pečati na kartici gosta su zasebna tabela, vidi
 * {@link Pecat}.</p>
 *
 * @author Nikola Dukić
 * @version 1.0
 */
// @BatchSize: porudžbina drži korisnika LAZY, a panel mapira celu stranu odjednom.
// Bez ovoga bi ime kupca značilo jedan upit po porudžbini (isti N+1 kao kod dodataka).
@Entity
@Table(name = "korisnik")
@BatchSize(size = 100)
public class Korisnik {

    /** Jedinstveni identifikator korisnika. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Ime korisnika. */
    @Column(nullable = false)
    private String ime;

    /** Email korisnika, jedinstven u sistemu (koristi se za prijavu). */
    @Column(nullable = false,unique = true)
    private String email;

    /** Heširana lozinka korisnika. */
    @Column(nullable = false)
    private String lozinka;

    /** Uloga korisnika koja određuje prava pristupa. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Uloga uloga;

    /**
     * Da li je nalog blokiran. Blokiran korisnik ne može ni da se prijavi ni da
     * koristi već izdati token — vidi {@code FoodOrderingUserDetails.isEnabled()}
     * i proveru u {@code JwtAuthenticationFilter}.
     */
    @Column(nullable = false)
    private boolean blokiran = false;

    /**
     * Podrazumevani konstruktor.
     */
    public Korisnik() {}

    /**
     * Kreira korisnika sa zadatim osnovnim podacima.
     *
     * @param ime ime korisnika
     * @param email email korisnika (jedinstven)
     * @param lozinka heširana lozinka korisnika
     * @param uloga uloga korisnika u sistemu
     */
    public Korisnik(String ime, String email, String lozinka, Uloga uloga) {
        this.ime = ime;
        this.email = email;
        this.lozinka = lozinka;
        this.uloga = uloga;
    }

    /**
     * Vraća identifikator korisnika.
     *
     * @return identifikator korisnika
     */
    public Long getId() { return id; }

    /**
     * Postavlja identifikator korisnika.
     *
     * @param id identifikator korisnika
     */
    public void setId(Long id) { this.id = id; }

    /**
     * Vraća ime korisnika.
     *
     * @return ime korisnika
     */
    public String getIme() { return ime; }

    /**
     * Postavlja ime korisnika.
     *
     * @param ime ime korisnika; ne sme biti {@code null} niti prazno
     * @throws IllegalArgumentException ako je ime {@code null} ili prazno
     */
    public void setIme(String ime) {
        if (ime == null || ime.isBlank()) {
            throw new IllegalArgumentException("Ime je obavezno");
        }
        this.ime = ime;
    }

    /**
     * Vraća email korisnika.
     *
     * @return email korisnika
     */
    public String getEmail() { return email; }

    /**
     * Postavlja email korisnika.
     *
     * @param email email korisnika; ne sme biti {@code null} niti prazan
     * @throws IllegalArgumentException ako je email {@code null} ili prazan
     */
    public void setEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email je obavezan");
        }
        this.email = email;
    }

    /**
     * Vraća heširanu lozinku korisnika.
     *
     * @return heširana lozinka korisnika
     */
    public String getLozinka() { return lozinka; }

    /**
     * Postavlja heširanu lozinku korisnika.
     *
     * @param lozinka heširana lozinka korisnika; ne sme biti {@code null} niti prazna
     * @throws IllegalArgumentException ako je lozinka {@code null} ili prazna
     */
    public void setLozinka(String lozinka) {
        if (lozinka == null || lozinka.isBlank()) {
            throw new IllegalArgumentException("Lozinka je obavezna");
        }
        this.lozinka = lozinka;
    }

    /**
     * Vraća ulogu korisnika.
     *
     * @return uloga korisnika
     */
    public Uloga getUloga() { return uloga; }

    /**
     * Postavlja ulogu korisnika.
     *
     * @param uloga uloga korisnika; ne sme biti {@code null}
     * @throws IllegalArgumentException ako je uloga {@code null}
     */
    public void setUloga(Uloga uloga) {
        if (uloga == null) {
            throw new IllegalArgumentException("Uloga je obavezna");
        }
        this.uloga = uloga;
    }

    /**
     * Vraća da li je nalog blokiran.
     *
     * @return {@code true} ako je nalog blokiran
     */
    public boolean isBlokiran() { return blokiran; }

    /**
     * Postavlja da li je nalog blokiran.
     *
     * @param blokiran {@code true} da se nalogu oduzme pristup
     */
    public void setBlokiran(boolean blokiran) { this.blokiran = blokiran; }
}
