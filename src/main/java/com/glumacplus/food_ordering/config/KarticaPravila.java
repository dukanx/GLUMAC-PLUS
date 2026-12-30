package com.glumacplus.food_ordering.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Pravila pečat-kartice, iz {@code app.kartica.*} u {@code application.properties}.
 *
 * <p>Stoje na jednom mestu da se promena (npr. viša granica kad poskupi meni)
 * uradi u podešavanjima, bez traženja brojeva po kodu. Frontend ih dobija preko
 * {@code GET /api/kartica/pravila}, pa ni tamo nisu prepisani.</p>
 *
 * @param pecataZaGratis koliko pečata donosi jednu gratis palačinku
 * @param minimalanIznos najmanji plaćen iznos porudžbine koji donosi pečat, u dinarima
 * @param najvisaCena najviša cena palačinke koja može da bude gratis, u dinarima
 */
@ConfigurationProperties("app.kartica")
public record KarticaPravila(
        @DefaultValue("5") int pecataZaGratis,
        @DefaultValue("400") int minimalanIznos,
        @DefaultValue("700") int najvisaCena
) {
    public KarticaPravila {
        if (pecataZaGratis < 1 || minimalanIznos < 0 || najvisaCena < 0) {
            throw new IllegalArgumentException("Pravila pečat-kartice (app.kartica.*) nisu ispravna.");
        }
    }
}
