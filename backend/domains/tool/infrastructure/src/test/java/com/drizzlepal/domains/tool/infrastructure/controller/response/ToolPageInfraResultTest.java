package com.drizzlepal.domains.tool.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** ToolPageInfraResult 构造与 getter/setter 测试。 */
class ToolPageInfraResultTest {

    @Test
    void allArgs_and_setters() {
        List<ToolInfraResult> records = List.of(new ToolInfraResult("t1", "code", "name", "desc", "cat", "icon",
                true, 1, false, List.of()));
        long total = 10L;
        int page = 2;
        int size = 20;

        TestIo.input("total", total);
        ToolPageInfraResult res = new ToolPageInfraResult(records, total, page, size);
        TestIo.output("recordsSize", res.getRecords().size());
        TestIo.output("total", res.getTotal());
        TestIo.output("page", res.getPage());
        TestIo.output("size", res.getSize());

        Assertions.assertEquals(records, res.getRecords());
        Assertions.assertEquals(total, res.getTotal());
        Assertions.assertEquals(page, res.getPage());
        Assertions.assertEquals(size, res.getSize());

        TestIo.input("newTotal", 100L);
        res.setTotal(100L);
        TestIo.output("total", res.getTotal());
        Assertions.assertEquals(100L, res.getTotal());

        TestIo.input("newPage", 3);
        res.setPage(3);
        TestIo.output("page", res.getPage());
        Assertions.assertEquals(3, res.getPage());

        TestIo.input("newSize", 50);
        res.setSize(50);
        TestIo.output("size", res.getSize());
        Assertions.assertEquals(50, res.getSize());
    }

    @Test
    void defaultConstructor() {
        TestIo.input("call", "defaultConstructor");
        ToolPageInfraResult res = new ToolPageInfraResult();
        TestIo.output("recordsNull", res.getRecords() == null);
        TestIo.output("total", res.getTotal());
        TestIo.output("page", res.getPage());
        TestIo.output("size", res.getSize());
        Assertions.assertNull(res.getRecords());
        Assertions.assertEquals(0L, res.getTotal());
        Assertions.assertEquals(0, res.getPage());
        Assertions.assertEquals(0, res.getSize());
    }
}
