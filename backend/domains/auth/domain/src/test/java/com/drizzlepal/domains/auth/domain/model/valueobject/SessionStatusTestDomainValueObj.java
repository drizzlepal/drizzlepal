package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SessionStatusTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldHaveThreeStatuses() {
        SessionStatusDomainValueObj[] values = SessionStatusDomainValueObj.values();
        TestIo.input("enum", SessionStatusDomainValueObj.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(3, values.length);
    }

    @Test
    void shouldResolveEachStatusByName() {
        TestIo.input("name", "ACTIVE");
        TestIo.output("valueOfActive", SessionStatusDomainValueObj.valueOf("ACTIVE").name());
        assertEquals(SessionStatusDomainValueObj.ACTIVE, SessionStatusDomainValueObj.valueOf("ACTIVE"));
        TestIo.input("name", "REVOKED");
        TestIo.output("valueOfRevoked", SessionStatusDomainValueObj.valueOf("REVOKED").name());
        assertEquals(SessionStatusDomainValueObj.REVOKED, SessionStatusDomainValueObj.valueOf("REVOKED"));
        TestIo.input("name", "EXPIRED");
        TestIo.output("valueOfExpired", SessionStatusDomainValueObj.valueOf("EXPIRED").name());
        assertEquals(SessionStatusDomainValueObj.EXPIRED, SessionStatusDomainValueObj.valueOf("EXPIRED"));
    }

}
