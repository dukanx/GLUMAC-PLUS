package com.glumacplus.food_ordering.dto;

/**
 * Koliko slobodnih pečata gost ima, za spisak korisnika u admin panelu.
 *
 * @param korisnikId identifikator gosta
 * @param pecata slobodni pečati, ukupno (i preko jedne pune kartice)
 */
public record PecatiGostaDto(Long korisnikId, long pecata) {
}
