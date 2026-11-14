package com.drizzlepal.domains.content.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class AuthConstantsDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldExposeAnonymousUserIdConstant() {
        TestIo.input("class", AuthConstantsDomainValueObj.class.getSimpleName());
        TestIo.output("anonymousUserId", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
        assertEquals("anonymous.user", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
    }

}
