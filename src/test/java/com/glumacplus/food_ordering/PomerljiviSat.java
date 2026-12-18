package com.glumacplus.food_ordering;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Sat za testove koji stoji dok ga ručno ne pomeriš. Tako test za "posle 15
 * minuta" traje milisekundu, umesto da zaista čeka 15 minuta.
 */
public class PomerljiviSat extends Clock {

    private Instant sada;
    private final ZoneId zona;

    public PomerljiviSat(Instant pocetak) {
        this(pocetak, ZoneId.of("Europe/Belgrade"));
    }

    private PomerljiviSat(Instant pocetak, ZoneId zona) {
        this.sada = pocetak;
        this.zona = zona;
    }

    public void pomeri(Duration koliko) {
        sada = sada.plus(koliko);
    }

    @Override
    public ZoneId getZone() {
        return zona;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return new PomerljiviSat(sada, zone);
    }

    @Override
    public Instant instant() {
        return sada;
    }
}
