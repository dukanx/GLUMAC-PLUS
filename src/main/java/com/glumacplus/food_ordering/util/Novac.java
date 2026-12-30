package com.glumacplus.food_ordering.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Jedno mesto za pravila zaokruživanja novca.
 *
 * <p>RSD nema podjedinicu — pola dinara se ne može naplatiti, pa svaki iznos
 * koji ide na račun mora biti ceo broj. Pravilo je identično na frontendu
 * ({@code utils/korpa.ts}), da prikaz u korpi i iznos na računu uvek budu isti.</p>
 *
 * <p><b>Popust se nikad ne računa direktno</b>, nego kao razlika
 * ({@code originalnaCena - ukupanIznos}). Time jednakost
 * {@code originalnaCena = ukupanIznos + popust} važi uvek, jer
 * {@code round(a - b) != a - round(b)}.</p>
 */
public final class Novac {

    private Novac() {}

    /**
     * Zaokružuje iznos na ceo dinar (HALF_UP: 560.50 → 561).
     *
     * @param iznos iznos za zaokruživanje; {@code null} vraća {@code null}
     * @return iznos zaokružen na ceo dinar
     */
    public static BigDecimal zaokruzi(BigDecimal iznos) {
        return iznos == null ? null : iznos.setScale(0, RoundingMode.HALF_UP);
    }
}
