package com.drizzlepal.domains.common.domain.repository;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.Pageable;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PageableTest {

    @Test
    void clampsPageAndSizeToAtLeastOne() {
        Pageable pageable = new Pageable(0, -5);
        TestIo.input("page", 0);
        TestIo.input("size", -5);
        TestIo.output("page", pageable.getPage());
        TestIo.output("size", pageable.getSize());
        assertEquals(1, pageable.getPage());
        assertEquals(1, pageable.getSize());
    }

    @Test
    void calculatesOffsetFromPageAndSize() {
        Pageable pageable = new Pageable(5, 10);
        TestIo.input("page", 5);
        TestIo.input("size", 10);
        TestIo.output("offset", pageable.getOffset());
        assertEquals(40, pageable.getOffset());
    }

}
