package com.drizzlepal.domains.medgo.registration.infrastructure.controller.response;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/**
 * {@link PageInfraResult} 轻量测试（该类被 JaCoCo {@code *InfraResult} 排除，此处仅补足用户
 * 要求的覆盖）。
 */
class PageInfraResultTest {

    @Test
    void getters_shouldCoverAllFields() {
        PageInfraResult<String> result = new PageInfraResult<>(List.of("a", "b"), 2, 1, 10);

        TestIo.input("page", 1);
        TestIo.output("result", "records=" + result.getRecords() + ", total=" + result.getTotal()
                + ", page=" + result.getPage() + ", size=" + result.getSize());

        org.junit.jupiter.api.Assertions.assertEquals(List.of("a", "b"), result.getRecords());
        org.junit.jupiter.api.Assertions.assertEquals(2, result.getTotal());
        org.junit.jupiter.api.Assertions.assertEquals(1, result.getPage());
        org.junit.jupiter.api.Assertions.assertEquals(10, result.getSize());
    }
}
