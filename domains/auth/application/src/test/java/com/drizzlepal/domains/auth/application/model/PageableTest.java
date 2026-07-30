package com.drizzlepal.domains.auth.application.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PageableTest {

    @Test
    void clampsPageToAtLeastOne() {
        Pageable p = new Pageable(0, 10);
        assertEquals(1, p.getPage());
    }

    @Test
    void clampsSizeToAtLeastOne() {
        Pageable p = new Pageable(1, -5);
        assertEquals(1, p.getSize());
    }

    @Test
    void clampsBothWhenNegative() {
        Pageable p = new Pageable(-1, 0);
        assertEquals(1, p.getPage());
        assertEquals(1, p.getSize());
    }

    @Test
    void preservesValidValues() {
        Pageable p = new Pageable(3, 20);
        assertEquals(3, p.getPage());
        assertEquals(20, p.getSize());
    }

    @Test
    void offsetIsZeroBased() {
        assertEquals(0, new Pageable(1, 10).getOffset());
        assertEquals(10, new Pageable(2, 10).getOffset());
        assertEquals(40, new Pageable(5, 10).getOffset());
    }

}
