package com.drizzlepal.domains.medgo.registration.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationStatusTestDomainEnum implements DomainEnum {

    @Test
    void shouldHaveFiveStatuses() {
        RegistrationStatusDomainEnum[] values = RegistrationStatusDomainEnum.values();
        TestIo.input("enum", RegistrationStatusDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(5, values.length);
        assertEquals(RegistrationStatusDomainEnum.PENDING, RegistrationStatusDomainEnum.valueOf("PENDING"));
        assertEquals(RegistrationStatusDomainEnum.PAID, RegistrationStatusDomainEnum.valueOf("PAID"));
        assertEquals(RegistrationStatusDomainEnum.CANCELLED, RegistrationStatusDomainEnum.valueOf("CANCELLED"));
        assertEquals(RegistrationStatusDomainEnum.COMPLETED, RegistrationStatusDomainEnum.valueOf("COMPLETED"));
        assertEquals(RegistrationStatusDomainEnum.CLOSED, RegistrationStatusDomainEnum.valueOf("CLOSED"));
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> RegistrationStatusDomainEnum.valueOf("INVALID"));
    }

}
