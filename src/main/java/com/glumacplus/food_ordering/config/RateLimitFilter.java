package com.glumacplus.food_ordering.config;

import com.glumacplus.food_ordering.security.TokenBucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ograničava koliko puta jedna IP adresa sme da pozove prijavu i registraciju.
 * <p>
 * Svaka kombinacija (putanja, IP adresa) dobija svoju {@link TokenBucket}
 * kofu. Kad se kofa isprazni, odgovor je 429 Too Many Requests sa zaglavljem
 * {@code Retry-After}, i zahtev uopšte ne stiže do kontrolera, pa se ne troši
 * ni BCrypt ni baza.
 * <p>
 * Ovo štiti od jedne mašine koja pogađa lozinke ili pravi hiljade naloga.
 * Ne štiti jedan nalog od napadača sa mnogo adresa; za to služi
 * {@link com.glumacplus.food_ordering.security.NeuspesnePrijave}.
 * <p>
 * Redosled: filter je običan {@code @Component}, pa ga Spring Boot registruje
 * kao servlet filter posle Spring Security lanca. To je ovde dobro, jer je
 * CORS filter iz lanca već dodao zaglavlja, pa frontend može da pročita
 * poruku iz odgovora 429.
 * <p>
 * Brojači su u memoriji jedne instance. Ako backend jednog dana radi u više
 * kopija, svaka ima svoje brojače i tada brojači treba da pređu u Redis.
 *
 * @author Nikola Dukić
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    /** Javne POST putanje koje bez ograničenja mogu da se zloupotrebe. */
    private static final Set<String> OGRANICENE_PUTANJE = Set.of(
            "/api/auth/login",
            "/api/korisnici"
    );

    private final Clock clock;
    private final int kapacitet;
    private final Duration periodPunjenja;
    private final String ipZaglavlje;
    private final Map<String, TokenBucket> kofe = new ConcurrentHashMap<>();

    /**
     * @param clock sat aplikacije (u testovima ga zamenjujemo satom koji pomeramo)
     * @param kapacitet koliko pokušaja sme odjednom sa jedne adrese
     * @param periodSekundi za koliko sekundi se prazna kofa napuni do vrha
     * @param ipZaglavlje zaglavlje u koje proxy upisuje pravu adresu klijenta;
     *                    prazno znači da se koristi adresa same TCP veze
     */
    public RateLimitFilter(Clock clock,
                           @Value("${app.rate-limit.kapacitet:10}") int kapacitet,
                           @Value("${app.rate-limit.period-sekundi:60}") long periodSekundi,
                           @Value("${app.rate-limit.ip-zaglavlje:}") String ipZaglavlje) {
        this.clock = clock;
        this.kapacitet = kapacitet;
        this.periodPunjenja = Duration.ofSeconds(periodSekundi);
        this.ipZaglavlje = ipZaglavlje == null ? "" : ipZaglavlje.trim();
    }

    /** Filter radi samo za POST na ograničene putanje; sve ostalo prolazi netaknuto. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !("POST".equals(request.getMethod())
                && OGRANICENE_PUTANJE.contains(request.getRequestURI()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long sada = clock.millis();
        String kljuc = request.getRequestURI() + "|" + ipAdresa(request);
        TokenBucket kofa = kofe.computeIfAbsent(kljuc,
                k -> new TokenBucket(kapacitet, periodPunjenja, sada));

        if (kofa.pokusajUzmi(sada)) {
            filterChain.doFilter(request, response);
            return;
        }

        long sekundi = Math.max(1, (long) Math.ceil(kofa.milisekundiDoSledecegZetona(sada) / 1000.0));
        response.setStatus(429);
        response.setHeader("Retry-After", String.valueOf(sekundi));
        response.setContentType("application/json;charset=UTF-8");
        // Isti JSON oblik ({status, message}) kao ostale greške, da ga frontend čita isto.
        response.getWriter().write("{\"status\":429,\"message\":\"Previše pokušaja. Pokušaj ponovo za "
                + sekundi + " s.\"}");
    }

    /**
     * Iza proxyja (Railway, Vercel, nginx) adresa TCP veze je adresa proxyja,
     * pa bi svi korisnici delili jednu kofu. Zato proxy upisuje pravu adresu u
     * zaglavlje, a mi čitamo to zaglavlje. Bitno: ovo važi samo ako proxy to
     * zaglavlje uvek sam postavlja. Ako aplikacija može da se pozove direktno,
     * napadač bi mogao da upiše bilo koju adresu i tako zaobiđe ograničenje.
     */
    String ipAdresa(HttpServletRequest request) {
        if (!ipZaglavlje.isEmpty()) {
            String vrednost = request.getHeader(ipZaglavlje);
            if (vrednost != null && !vrednost.isBlank()) {
                // X-Forwarded-For može biti lista "klijent, proxy1, proxy2"; prvi je klijent.
                return vrednost.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }

    /**
     * Svakih 10 minuta briše pune kofe, da mapa ne raste unedogled. Puna kofa
     * je ista kao nova, pa brisanje ništa ne menja za korisnika.
     */
    @Scheduled(fixedRate = 600_000)
    void ocistiPuneKofe() {
        long sada = clock.millis();
        kofe.entrySet().removeIf(e -> e.getValue().jePuna(sada));
    }

    /** Za testove. */
    int brojKofa() {
        return kofe.size();
    }
}
