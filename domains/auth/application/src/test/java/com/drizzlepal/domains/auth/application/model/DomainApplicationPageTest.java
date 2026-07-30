package com.drizzlepal.domains.auth.application.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DomainApplicationPageTest {

    @Test
    void constructorAndGetters() {
        List<String> records = Arrays.asList("a", "b", "c");
        DomainApplicationPage<String> page = new DomainApplicationPage<>(records, 10L, 1, 20);
        assertEquals(records, page.getRecords());
        assertEquals(10L, page.getTotal());
        assertEquals(1, page.getPage());
        assertEquals(20, page.getSize());
    }

    @Test
    void allowsNullRecords() {
        DomainApplicationPage<String> page = new DomainApplicationPage<>(null, 0L, 1, 10);
        assertNull(page.getRecords());
    }

    @Test
    void allowsEmptyRecords() {
        DomainApplicationPage<String> page = new DomainApplicationPage<>(Collections.emptyList(), 0L, 1, 10);
        assertTrue(page.getRecords().isEmpty());
    }

}
