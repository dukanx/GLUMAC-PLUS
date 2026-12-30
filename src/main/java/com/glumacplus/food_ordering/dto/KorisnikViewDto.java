package com.glumacplus.food_ordering.dto;

import com.glumacplus.food_ordering.model.Uloga;

public class KorisnikViewDto {


    private Long id;
    private String ime;
    private String email;
    private Uloga uloga;
    private boolean blokiran;

    public KorisnikViewDto(Long id, String ime, String email, Uloga uloga) {
        this.id = id;
        this.ime = ime;
        this.email = email;
        this.uloga = uloga;
    }
    public KorisnikViewDto() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getIme() {
        return ime;
    }

    public void setIme(String ime) {
        this.ime = ime;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Uloga getUloga() { return uloga; }
    public void setUloga(Uloga uloga) { this.uloga = uloga; }

    public boolean isBlokiran() {
        return blokiran;
    }

    public void setBlokiran(boolean blokiran) {
        this.blokiran = blokiran;
    }
}
