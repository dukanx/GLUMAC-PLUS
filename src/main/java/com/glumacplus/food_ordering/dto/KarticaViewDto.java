package com.glumacplus.food_ordering.dto;

/**
 * Stanje pečat-kartice jednog gosta.
 *
 * @param pecata slobodni pečati na kartici koja se trenutno puni (0 do pecataZaGratis - 1)
 * @param pecataZaGratis koliko pečata puni karticu
 * @param gratisPalacinki koliko punih kartica čeka da se iskoristi
 */
public record KarticaViewDto(int pecata, int pecataZaGratis, int gratisPalacinki) {
}
