package com.drizzlepal.domains.auth.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RoleStatusDomainEnumTest implements DomainEnum {

    @Test
    void shouldHaveThreeRoleStatuses() {
        RoleStatusDomainEnum[] values = RoleStatusDomainEnum.values();
        TestIo.input("enum", RoleStatusDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(3, values.length);
        assertEquals(RoleStatusDomainEnum.ACTIVE, RoleStatusDomainEnum.valueOf("ACTIVE"));
        assertEquals(RoleStatusDomainEnum.INACTIVE, RoleStatusDomainEnum.valueOf("INACTIVE"));
        assertEquals(RoleStatusDomainEnum.DELETED, RoleStatusDomainEnum.valueOf("DELETED"));
    }

}
