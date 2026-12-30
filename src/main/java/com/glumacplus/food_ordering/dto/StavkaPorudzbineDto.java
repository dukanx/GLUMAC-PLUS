package com.glumacplus.food_ordering.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.ArrayList;
import java.util.List;

public class StavkaPorudzbineDto {

    @NotNull(message = "Proizvod je obavezan")
    private Long proizvodId;

    /**
     * Ceo broj komada. Ranije je bio {@code double} sa samo {@code @Positive},
     * pa je API primao i 0.01 palačinke (za par dinara) i milion komada.
     * Razlomak se odbija već pri čitanju JSON-a (vidi
     * {@code spring.jackson.deserialization.accept-float-as-int}).
     */
    @Min(value = 1, message = "Količina mora biti bar 1")
    @Max(value = 50, message = "Količina može biti najviše 50")
    private int kolicina;

    /** Da li gost ovu palačinku uzima gratis, sa pune pečat-kartice. Tada je količina 1. */
    private boolean gratis;

    /** Opcioni dodaci uz ovu stavku (prazno ako ih nema). */
    @Valid
    private List<StavkaDodatakDto> dodaci = new ArrayList<>();


    public Long getProizvodId() { return proizvodId; }
    public void setProizvodId(Long proizvodId) { this.proizvodId = proizvodId; }
    public int getKolicina() { return kolicina; }
    public void setKolicina(int kolicina) { this.kolicina = kolicina; }
    public boolean isGratis() { return gratis; }
    public void setGratis(boolean gratis) { this.gratis = gratis; }
    public List<StavkaDodatakDto> getDodaci() { return dodaci; }
    public void setDodaci(List<StavkaDodatakDto> dodaci) { this.dodaci = dodaci == null ? new ArrayList<>() : dodaci; }
}
