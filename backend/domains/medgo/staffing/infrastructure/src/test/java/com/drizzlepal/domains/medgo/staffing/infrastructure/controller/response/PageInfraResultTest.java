package com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.DepartmentInfraResult;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PageInfraResultTest {

    @Test
    void shouldConstructAndGet() {
        DepartmentInfraResult r1 = new DepartmentInfraResult("dept-1", "心内科", "心内", "心血管内科", 1);
        DepartmentInfraResult r2 = new DepartmentInfraResult("dept-2", "外科", "外", "外科", 2);
        TestIo.input("records", List.of(r1, r2));
        TestIo.input("total", 2L);
        TestIo.input("page", 1);
        TestIo.input("size", 20);
        PageInfraResult<DepartmentInfraResult> page = new PageInfraResult<>(List.of(r1, r2), 2L, 1, 20);
        TestIo.output("total", page.getTotal());
        assertEquals(2, page.getRecords().size());
        assertEquals(2L, page.getTotal());
        assertEquals(1, page.getPage());
        assertEquals(20, page.getSize());
        assertEquals("dept-1", page.getRecords().get(0).getId());
    }

}
