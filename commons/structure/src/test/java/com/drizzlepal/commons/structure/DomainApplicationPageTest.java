package com.drizzlepal.commons.structure;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DomainApplicationPageTest {

    @Test
    void storesRecordsAndPagingFields() {
        DomainApplicationPage<String> page = new DomainApplicationPage<>(List.of("a", "b"), 2L, 1, 20);
        TestIo.input("records", List.of("a", "b"));
        TestIo.output("total", page.getTotal());
        TestIo.output("page", page.getPage());
        TestIo.output("size", page.getSize());
        assertEquals(2L, page.getTotal());
        assertEquals(1, page.getPage());
        assertEquals(20, page.getSize());
    }

}
