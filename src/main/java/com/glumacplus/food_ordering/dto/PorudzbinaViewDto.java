package com.glumacplus.food_ordering.dto;

import com.glumacplus.food_ordering.model.StatusPorudzbine;
import com.glumacplus.food_ordering.model.TipPorudzbine;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PorudzbinaViewDto {

    private LocalDateTime datum;
    private List<StavkaPorudzbineViewDto> stavke=new ArrayList<>();
    private Long porudzbinaId;
    private StatusPorudzbine status;
    private BigDecimal ukupanIznos;
    private BigDecimal originalnaCena;
    private String napomena;
    private TipPorudzbine tipPorudzbine;
    private Integer procenjenoVreme;
    /** Ime kupca — panel zaposlenog prikazuje čija je porudžbina. */
    private String korisnikIme;
    /** Da li je porudžbina donela pečat; popunjava se samo kupcu (istorija i praćenje). */
    private boolean pecat;

    public boolean isPecat() {
        return pecat;
    }

    public void setPecat(boolean pecat) {
        this.pecat = pecat;
    }

    public BigDecimal getUkupanIznos() {
        return ukupanIznos;
    }

    public void setUkupanIznos(BigDecimal ukupanIznos) {
        this.ukupanIznos = ukupanIznos;
    }

    public BigDecimal getOriginalnaCena() {
        return originalnaCena;
    }

    public void setOriginalnaCena(BigDecimal originalnaCena) {
        this.originalnaCena = originalnaCena;
    }

    public LocalDateTime getDatum() {
        return datum;
    }

    public void setDatum(LocalDateTime datum) {
        this.datum = datum;
    }

    public List<StavkaPorudzbineViewDto> getStavke() {
        return stavke;
    }

    public void setStavke(List<StavkaPorudzbineViewDto> stavke) {
        this.stavke = stavke;
    }

    public Long getPorudzbinaId() {
        return porudzbinaId;
    }

    public void setPorudzbinaId(Long porudzbinaId) {
        this.porudzbinaId = porudzbinaId;
    }

    public StatusPorudzbine getStatus() {
        return status;
    }

    public void setStatus(StatusPorudzbine status) {
        this.status = status;
    }

    public String getNapomena() {
        return napomena;
    }

    public void setNapomena(String napomena) {
        this.napomena = napomena;
    }

    public TipPorudzbine getTipPorudzbine() {
        return tipPorudzbine;
    }

    public void setTipPorudzbine(TipPorudzbine tipPorudzbine) {
        this.tipPorudzbine = tipPorudzbine;
    }

    public Integer getProcenjenoVreme() {
        return procenjenoVreme;
    }

    public void setProcenjenoVreme(Integer procenjenoVreme) {
        this.procenjenoVreme = procenjenoVreme;
    }

    public String getKorisnikIme() {
        return korisnikIme;
    }

    public void setKorisnikIme(String korisnikIme) {
        this.korisnikIme = korisnikIme;
    }
}
