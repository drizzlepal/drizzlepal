package com.drizzlepal.domains.tag.infrastructure.controller.response;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TagUsageRecalcInfraResultTest {

    @Test
    void shouldCarryCorrectedCount() {
        TagUsageRecalcInfraResult result = new TagUsageRecalcInfraResult(3);

        TestIo.input("corrected", 3);
        TestIo.output("corrected", result.getCorrected());
        assertEquals(3, result.getCorrected());
    }

    @Test
    void shouldDefaultToZeroAndSupportSetter() {
        TagUsageRecalcInfraResult result = new TagUsageRecalcInfraResult();
        assertEquals(0, result.getCorrected());

        TestIo.input("corrected", 5);
        result.setCorrected(5);
        TestIo.output("corrected", result.getCorrected());
        assertEquals(5, result.getCorrected());
    }

}
