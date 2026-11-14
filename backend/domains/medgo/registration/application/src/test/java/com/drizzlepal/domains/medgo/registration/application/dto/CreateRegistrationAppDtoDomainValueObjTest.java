package com.drizzlepal.domains.medgo.registration.application.dto;

import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class CreateRegistrationAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        CreateRegistrationAppDto dto = new CreateRegistrationAppDto(
                "session-1", "shift-1", "张三", "13800000000", "110101199001011234",
                GenderDomainEnum.MALE, "备注");
        TestIo.input("sessionId", "session-1");
        TestIo.output("patientName", dto.getPatientName());
        assertEquals("session-1", dto.getSessionId());
        assertEquals("shift-1", dto.getShiftId());
        assertEquals("张三", dto.getPatientName());
        assertEquals("13800000000", dto.getPatientPhone());
        assertEquals("110101199001011234", dto.getPatientIdCard());
        assertEquals(GenderDomainEnum.MALE, dto.getGender());
        assertEquals("备注", dto.getRemark());
    }

}
