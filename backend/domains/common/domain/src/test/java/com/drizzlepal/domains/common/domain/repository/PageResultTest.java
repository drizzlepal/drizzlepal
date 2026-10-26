package com.drizzlepal.domains.common.domain.repository;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PageResultTest {

    @Test
    void storesRecordsAndPagingFields() {
        PageResult<String> page = new PageResult<>(List.of("a", "b"), 2L, 1, 20);
        TestIo.input("records", List.of("a", "b"));
        TestIo.output("total", page.getTotal());
        TestIo.output("page", page.getPage());
        TestIo.output("size", page.getSize());
        assertEquals(2L, page.getTotal());
        assertEquals(1, page.getPage());
        assertEquals(20, page.getSize());
    }

}
