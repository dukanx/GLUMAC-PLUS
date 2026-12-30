package com.glumacplus.food_ordering.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ProizvodViewDto {
    private Long id;
    private String naziv;
    private String tip;
    /** Opis sastojaka — {@code null} kod stavki kojima naziv već nabraja sastav. */
    private String opis;
    private BigDecimal cena;
    private String jedinicaMere;
    private double kalorije, proteini, masti, ugljeniHidrati;
    private boolean dostupan = true;
    private String nedostupanRazlog;
    /** Ukus proizvoda (SLATKO/SLANO) — za poklapanje dodataka; {@code null} gde nije primenljiv. */
    private String ukus;
    /** Da li je proizvod palačinka; samo palačinka može da bude gratis na pečat-kartici. */
    private boolean palacinka;
    private List<String> alergeniNazivi = new ArrayList<>();
    /** ID-jevi alergena — admin forma njima označava već izabrane, bez poklapanja po nazivu. */
    private List<Long> alergeniIds = new ArrayList<>();


    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNaziv() { return naziv; }
    public void setNaziv(String naziv) { this.naziv = naziv; }
    public String getTip() { return tip; }
    public void setTip(String tip) { this.tip = tip; }
    public String getOpis() { return opis; }
    public void setOpis(String opis) { this.opis = opis; }
    public BigDecimal getCena() { return cena; }
    public void setCena(BigDecimal cena) { this.cena = cena; }
    public String getJedinicaMere() { return jedinicaMere; }
    public void setJedinicaMere(String jedinicaMere) { this.jedinicaMere = jedinicaMere; }
    public double getKalorije() { return kalorije; }
    public void setKalorije(double kalorije) { this.kalorije = kalorije; }
    public double getProteini() { return proteini; }
    public void setProteini(double proteini) { this.proteini = proteini; }
    public double getMasti() { return masti; }
    public void setMasti(double masti) { this.masti = masti; }
    public double getUgljeniHidrati() { return ugljeniHidrati; }
    public void setUgljeniHidrati(double ugljeniHidrati) { this.ugljeniHidrati = ugljeniHidrati; }
    public boolean isDostupan() { return dostupan; }
    public void setDostupan(boolean dostupan) { this.dostupan = dostupan; }
    public String getNedostupanRazlog() { return nedostupanRazlog; }
    public void setNedostupanRazlog(String nedostupanRazlog) { this.nedostupanRazlog = nedostupanRazlog; }
    public boolean isPalacinka() { return palacinka; }
    public void setPalacinka(boolean palacinka) { this.palacinka = palacinka; }
    public String getUkus() { return ukus; }
    public void setUkus(String ukus) { this.ukus = ukus; }
    public List<Long> getAlergeniIds() { return alergeniIds; }
    public void setAlergeniIds(List<Long> alergeniIds) { this.alergeniIds = alergeniIds; }
    public List<String> getAlergeniNazivi() { return alergeniNazivi; }
    public void setAlergeniNazivi(List<String> alergeniNazivi) { this.alergeniNazivi = alergeniNazivi; }
}
