package com.drizzlepal.domains.medgo.registration.infrastructure.controller.response;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/**
 * {@link RegistrationRefundInfraResult} 轻量测试（该类被 JaCoCo {@code *InfraResult} 排除，此处
 * 仅补足用户要求的覆盖）。
 */
class RegistrationRefundInfraResultTest {

    @Test
    void getter_shouldCoverRefunded() {
        RegistrationRefundInfraResult result = new RegistrationRefundInfraResult(7);

        TestIo.input("refunded", 7);
        TestIo.output("refunded", result.getRefunded());

        org.junit.jupiter.api.Assertions.assertEquals(7, result.getRefunded());
    }
}
