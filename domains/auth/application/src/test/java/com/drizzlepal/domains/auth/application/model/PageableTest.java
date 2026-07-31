package com.drizzlepal.domains.auth.application.model;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class PageableTest {

    @Test
    void clampsPageToAtLeastOne() {
        Pageable p = new Pageable(0, 10);
        TestIo.input("page", 0);
        TestIo.input("size", 10);
        TestIo.output("page", p.getPage());
        TestIo.output("size", p.getSize());
        assertEquals(1, p.getPage());
    }

    @Test
    void clampsSizeToAtLeastOne() {
        Pageable p = new Pageable(1, -5);
        TestIo.input("page", 1);
        TestIo.input("size", -5);
        TestIo.output("page", p.getPage());
        TestIo.output("size", p.getSize());
        assertEquals(1, p.getSize());
    }

    @Test
    void clampsBothWhenNegative() {
        Pageable p = new Pageable(-1, 0);
        TestIo.input("page", -1);
        TestIo.input("size", 0);
        TestIo.output("page", p.getPage());
        TestIo.output("size", p.getSize());
        assertEquals(1, p.getPage());
        assertEquals(1, p.getSize());
    }

    @Test
    void preservesValidValues() {
        Pageable p = new Pageable(3, 20);
        TestIo.input("page", 3);
        TestIo.input("size", 20);
        TestIo.output("page", p.getPage());
        TestIo.output("size", p.getSize());
        assertEquals(3, p.getPage());
        assertEquals(20, p.getSize());
    }

    @Test
    void offsetIsZeroBased() {
        TestIo.input("page1Size10", "page=1,size=10");
        TestIo.input("page2Size10", "page=2,size=10");
        TestIo.input("page5Size10", "page=5,size=10");
        TestIo.output("offsetPage1", new Pageable(1, 10).getOffset());
        TestIo.output("offsetPage2", new Pageable(2, 10).getOffset());
        TestIo.output("offsetPage5", new Pageable(5, 10).getOffset());
        assertEquals(0, new Pageable(1, 10).getOffset());
        assertEquals(10, new Pageable(2, 10).getOffset());
        assertEquals(40, new Pageable(5, 10).getOffset());
    }

}
