package com.glumacplus.food_ordering.dto;

import java.math.BigDecimal;

/**
 * Kako kartica radi u izabranom periodu, za admin panel.
 *
 * @param prviPut gosti čija je prva preuzeta porudžbina u periodu, a prošlo je
 *        dovoljno dana da se vidi da li su se vratili
 * @param vratiliSe koliko se njih vratilo, drugog dana ili kasnije, u roku od {@code rokDana}
 * @param prerano gosti čija je prva porudžbina u periodu, ali rok još traje
 * @param rokDana rok u kom se gleda povratak
 * @param pecata koliko pečata je upisano u periodu
 * @param gratisPalacinki koliko gratis palačinki je preuzeto u periodu
 * @param poklonjeno vrednost tih palačinki po ceni iz menija
 * @param punihKartica koliko punih kartica trenutno čeka da se iskoristi
 */
public record KarticaPregledDto(
        long prviPut,
        long vratiliSe,
        long prerano,
        int rokDana,
        long pecata,
        long gratisPalacinki,
        BigDecimal poklonjeno,
        long punihKartica
) {
}
