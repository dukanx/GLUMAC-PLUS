package com.glumacplus.food_ordering.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Ručna ispravka pečata iz admin panela.
 *
 * <p>Šalje se <em>promena</em>, a ne novo stanje: dva istovremena dodavanja se
 * tako sabiraju, umesto da drugo tiho pregazi prvo.</p>
 *
 * @param promena koliko pečata se dodaje, ili oduzima ako je negativno
 */
public record PecatiIspravkaDto(
        @NotNull(message = "Promena pečata je obavezna")
        @Min(value = -20, message = "Odjednom može da se oduzme najviše 20 pečata")
        @Max(value = 20, message = "Odjednom može da se doda najviše 20 pečata")
        Integer promena
) {
}
