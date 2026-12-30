package com.glumacplus.food_ordering.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class NovacTest {

    @Test
    void testZaokruziHalfUp() {
        assertEquals(new BigDecimal("561"), Novac.zaokruzi(new BigDecimal("560.50")));
        assertEquals(new BigDecimal("560"), Novac.zaokruzi(new BigDecimal("560.49")));
        assertEquals(new BigDecimal("590"), Novac.zaokruzi(new BigDecimal("590")));
    }

    @Test
    void testZaokruziNull() {
        assertNull(Novac.zaokruzi(null));
    }

    @Test
    void testSveJeCeoDinar() {
        assertEquals(0, Novac.zaokruzi(new BigDecimal("1586.50")).scale());
    }
}
