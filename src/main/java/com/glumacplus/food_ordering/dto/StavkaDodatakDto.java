package com.glumacplus.food_ordering.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Ulazni podatak o jednom dodatku izabranom uz stavku porudžbine.
 */
public class StavkaDodatakDto {

    @NotNull(message = "Dodatak je obavezan")
    private Long proizvodId;

    /** Ceo broj porcija dodatka na jednoj palačinci (npr. dupla nutela = 2). */
    @Min(value = 1, message = "Količina dodatka mora biti bar 1")
    @Max(value = 5, message = "Količina dodatka može biti najviše 5")
    private int kolicina = 1;

    public Long getProizvodId() { return proizvodId; }
    public void setProizvodId(Long proizvodId) { this.proizvodId = proizvodId; }
    public int getKolicina() { return kolicina; }
    public void setKolicina(int kolicina) { this.kolicina = kolicina; }
}
