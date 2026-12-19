package com.glumacplus.food_ordering.security;

import java.time.Duration;

/**
 * "Kofa sa žetonima" (token bucket), osnovni algoritam za ograničenje broja
 * zahteva.
 * <p>
 * Zamisli kofu u koju staje {@code kapacitet} žetona. Svaki zahtev uzme jedan
 * žeton; ako je kofa prazna, zahtev se odbija. Žetoni se vraćaju ravnomerno:
 * za {@code periodPunjenja} kofa se napuni od nule do vrha.
 * <p>
 * Primer sa kapacitetom 10 i periodom 1 minut: korisnik sme odjednom 10
 * pokušaja, a posle toga jedan na svakih 6 sekundi. Zato je ovaj algoritam
 * blag prema čoveku koji dva puta pogreši lozinku, a strog prema skripti
 * koja šalje stotine zahteva.
 * <p>
 * Vreme se prosleđuje spolja ({@code sadaMs}), umesto da klasa sama zove
 * {@code System.currentTimeMillis()}, da bi testovi mogli da "pomeraju sat".
 * Metode su {@code synchronized} jer istu kofu mogu istovremeno da koriste
 * dva zahteva sa iste adrese.
 * <p>
 * Računa se celim brojevima, ne {@code double}: jedan žeton je
 * {@code periodMs} "jedinica", a svaka milisekunda dodaje {@code kapacitet}
 * jedinica. Sa {@code double} bi 3 / 60000 bilo zaokruženo, pa bi žeton koji
 * treba da stigne tačno posle 20 s ponekad stigao milisekundu kasnije.
 *
 * @author Nikola Dukić
 */
public final class TokenBucket {

    private final int kapacitet;
    /** Koliko jedinica vredi jedan žeton (= dužina perioda u ms). */
    private final long jedinicaPoZetonu;
    private final long maksJedinica;
    private long jedinice;
    private long poslednjaDopunaMs;

    /**
     * Pravi punu kofu.
     *
     * @param kapacitet najviše žetona u kofi (koliko zahteva sme odjednom)
     * @param periodPunjenja za koliko vremena se prazna kofa napuni do vrha
     * @param sadaMs trenutno vreme u milisekundama
     */
    public TokenBucket(int kapacitet, Duration periodPunjenja, long sadaMs) {
        if (kapacitet < 1) {
            throw new IllegalArgumentException("Kapacitet mora biti bar 1.");
        }
        if (periodPunjenja.toMillis() < 1) {
            throw new IllegalArgumentException("Period punjenja mora biti pozitivan.");
        }
        this.kapacitet = kapacitet;
        this.jedinicaPoZetonu = periodPunjenja.toMillis();
        this.maksJedinica = kapacitet * jedinicaPoZetonu;
        this.jedinice = maksJedinica;
        this.poslednjaDopunaMs = sadaMs;
    }

    /**
     * Pokušava da uzme jedan žeton.
     *
     * @param sadaMs trenutno vreme u milisekundama
     * @return {@code true} ako je žeton uzet (zahtev sme da prođe)
     */
    public synchronized boolean pokusajUzmi(long sadaMs) {
        dopuni(sadaMs);
        if (jedinice >= jedinicaPoZetonu) {
            jedinice -= jedinicaPoZetonu;
            return true;
        }
        return false;
    }

    /**
     * Koliko treba čekati da se pojavi sledeći žeton. Koristi se za
     * {@code Retry-After} zaglavlje, da klijent zna kada sme ponovo.
     *
     * @param sadaMs trenutno vreme u milisekundama
     * @return broj milisekundi, ili 0 ako žeton već postoji
     */
    public synchronized long milisekundiDoSledecegZetona(long sadaMs) {
        dopuni(sadaMs);
        long fali = jedinicaPoZetonu - jedinice;
        if (fali <= 0) {
            return 0;
        }
        // Deljenje sa zaokruživanjem naviše, celim brojevima.
        return (fali + kapacitet - 1) / kapacitet;
    }

    /**
     * Puna kofa se ponaša isto kao nova, pa takvu kofu smemo da obrišemo iz
     * memorije i da je napravimo ponovo kad zatreba.
     *
     * @param sadaMs trenutno vreme u milisekundama
     * @return {@code true} ako je kofa puna
     */
    public synchronized boolean jePuna(long sadaMs) {
        dopuni(sadaMs);
        return jedinice >= maksJedinica;
    }

    /**
     * Ne treba nam tajmer koji svake sekunde dodaje žetone: kad god neko pita,
     * izračunamo koliko je vremena prošlo od poslednje dopune i dodamo toliko
     * jedinica odjednom, ali nikad preko kapaciteta.
     */
    private void dopuni(long sadaMs) {
        long proteklo = sadaMs - poslednjaDopunaMs;
        if (proteklo <= 0) {
            return;
        }
        // Posle celog perioda kofa je sigurno puna; ovako izbegavamo i
        // prekoračenje long-a kad prođe jako mnogo vremena.
        if (proteklo >= jedinicaPoZetonu) {
            jedinice = maksJedinica;
        } else {
            jedinice = Math.min(maksJedinica, jedinice + proteklo * kapacitet);
        }
        poslednjaDopunaMs = sadaMs;
    }
}
