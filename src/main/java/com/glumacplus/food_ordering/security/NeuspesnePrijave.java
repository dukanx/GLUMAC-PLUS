package com.glumacplus.food_ordering.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Broji neuspešne prijave po email adresi i privremeno zaključava adresu
 * posle previše promašaja.
 * <p>
 * Zašto i ovo, pored ograničenja po IP adresi u RateLimitFilteru: napadač sa
 * mnogo adresa (botnet) može svaku adresu da koristi po malo i tako zaobiđe
 * ograničenje po IP-u, ali i dalje pogađa lozinku istog naloga. Ovo broji po
 * nalogu, bez obzira odakle pokušaji dolaze.
 * <p>
 * Algoritam je "fiksni prozor": prvi promašaj otvara prozor od
 * {@code prozorMinuta}; ako u tom prozoru bude {@code maksNeuspesnih}
 * promašaja, adresa je zaključana do kraja prozora. Uspešna prijava briše
 * brojač.
 * <p>
 * Broji se i za adrese koje ne postoje u bazi, pa odgovor 429 ne otkriva da
 * li nalog postoji.
 * <p>
 * Cena: neko ko zna tuđ email može namerno da ga zaključa na
 * {@code prozorMinuta}. Zato je prozor kratak.
 *
 * @author Nikola Dukić
 */
@Component
public class NeuspesnePrijave {

    private record Zapis(int broj, long pocetakMs) {
    }

    private final Clock clock;
    private final int maksNeuspesnih;
    private final long prozorMs;
    private final Map<String, Zapis> zapisi = new ConcurrentHashMap<>();

    /**
     * @param clock sat aplikacije
     * @param maksNeuspesnih posle koliko promašaja se adresa zaključava
     * @param prozorMinuta koliko traje prozor (i zaključavanje)
     */
    public NeuspesnePrijave(Clock clock,
                            @Value("${app.rate-limit.prijava.maks-neuspesnih:5}") int maksNeuspesnih,
                            @Value("${app.rate-limit.prijava.prozor-minuta:15}") long prozorMinuta) {
        this.clock = clock;
        this.maksNeuspesnih = maksNeuspesnih;
        this.prozorMs = Duration.ofMinutes(prozorMinuta).toMillis();
    }

    /**
     * @param email adresa iz zahteva za prijavu
     * @return koliko još minuta je adresa zaključana, ili 0 ako nije
     */
    public long minutaDoOtkljucavanja(String email) {
        Zapis zapis = zapisi.get(kljuc(email));
        if (zapis == null || zapis.broj() < maksNeuspesnih) {
            return 0;
        }
        long preostalo = zapis.pocetakMs() + prozorMs - clock.millis();
        if (preostalo <= 0) {
            return 0;
        }
        return (long) Math.ceil(preostalo / 60_000.0);
    }

    /**
     * Beleži promašaj. {@code compute} je atomski, pa dva istovremena
     * promašaja ne mogu da "pojedu" jedan drugi.
     *
     * @param email adresa iz zahteva za prijavu
     */
    public void zabeleziNeuspeh(String email) {
        long sada = clock.millis();
        zapisi.compute(kljuc(email), (k, z) ->
                z == null || sada >= z.pocetakMs() + prozorMs
                        ? new Zapis(1, sada)
                        : new Zapis(z.broj() + 1, z.pocetakMs()));
    }

    /**
     * Posle uspešne prijave brojač kreće od nule.
     *
     * @param email adresa iz zahteva za prijavu
     */
    public void resetuj(String email) {
        zapisi.remove(kljuc(email));
    }

    /** Svakih 10 minuta briše zapise čiji je prozor istekao. */
    @Scheduled(fixedRate = 600_000)
    void ocistiIstekle() {
        long sada = clock.millis();
        zapisi.values().removeIf(z -> sada >= z.pocetakMs() + prozorMs);
    }

    /** "Pera@Gmail.com " i "pera@gmail.com" su ista adresa. */
    private static String kljuc(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
