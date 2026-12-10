package com.glumacplus.food_ordering.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Količina u porudžbini je ceo broj u razumnim granicama. Ranije je bila
 * {@code double} sa samo {@code @Positive}, pa je API primao 0.01 palačinke.
 *
 * <p>{@code @JsonTest} diže Jackson sa podešavanjima iz {@code application.properties},
 * pa test proverava i {@code accept-float-as-int=false}, a ne samo anotacije.</p>
 */
@JsonTest
class KolicinaValidacijaTest {

    @Autowired
    ObjectMapper mapper;

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void razlomakSeOdbijaPriCitanjuUmestoDaSeOdsece() {
        assertThrows(InvalidFormatException.class,
                () -> mapper.readValue("{\"proizvodId\":1,\"kolicina\":0.01}", StavkaPorudzbineDto.class));
        assertThrows(InvalidFormatException.class,
                () -> mapper.readValue("{\"proizvodId\":1,\"kolicina\":2.5}", StavkaPorudzbineDto.class));
    }

    @Test
    void ceoBrojProlazi() throws Exception {
        StavkaPorudzbineDto s = mapper.readValue("{\"proizvodId\":1,\"kolicina\":3}", StavkaPorudzbineDto.class);

        assertEquals(3, s.getKolicina());
        assertTrue(validator.validate(s).isEmpty());
    }

    @Test
    void nulaIPreviseKomadaNeProlaze() {
        StavkaPorudzbineDto s = new StavkaPorudzbineDto();
        s.setProizvodId(1L);

        s.setKolicina(0);
        assertFalse(validator.validate(s).isEmpty());

        s.setKolicina(1_000_000);
        assertFalse(validator.validate(s).isEmpty());

        s.setKolicina(50);
        assertTrue(validator.validate(s).isEmpty());
    }

    @Test
    void dodatakImaSvojeGranice() {
        StavkaDodatakDto d = new StavkaDodatakDto();
        d.setProizvodId(2L);

        assertEquals(1, d.getKolicina(), "podrazumevano jedna porcija");
        d.setKolicina(6);
        assertFalse(validator.validate(d).isEmpty());
        d.setKolicina(5);
        assertTrue(validator.validate(d).isEmpty());
    }
}
