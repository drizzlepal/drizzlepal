package com.drizzlepal.domains.medgo.registration.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;

/**
 * {@link RegistrationCreateInfraRequest} 轻量测试：全字段 getter/setter（该类被 JaCoCo
 * {@code *InfraRequest} 排除，此处仅补足用户要求的覆盖）。
 */
class RegistrationCreateInfraRequestTest {

    @Test
    void gettersAndSetters_shouldCoverAllFields() {
        RegistrationCreateInfraRequest request = new RegistrationCreateInfraRequest();

        TestIo.input("shiftId", "s1");
        request.setShiftId("s1");
        request.setPatientName("张三");
        request.setPatientPhone("13800000000");
        request.setPatientIdCard("110101199001011234");
        request.setGender(GenderDomainEnum.MALE);
        request.setRemark("备注");

        TestIo.output("request", "shiftId=" + request.getShiftId() + ", patientName="
                + request.getPatientName() + ", patientPhone=" + request.getPatientPhone()
                + ", patientIdCard=" + request.getPatientIdCard() + ", gender=" + request.getGender()
                + ", remark=" + request.getRemark());

        org.junit.jupiter.api.Assertions.assertEquals("s1", request.getShiftId());
        org.junit.jupiter.api.Assertions.assertEquals("张三", request.getPatientName());
        org.junit.jupiter.api.Assertions.assertEquals("13800000000", request.getPatientPhone());
        org.junit.jupiter.api.Assertions.assertEquals("110101199001011234", request.getPatientIdCard());
        org.junit.jupiter.api.Assertions.assertEquals(GenderDomainEnum.MALE, request.getGender());
        org.junit.jupiter.api.Assertions.assertEquals("备注", request.getRemark());
    }
}
