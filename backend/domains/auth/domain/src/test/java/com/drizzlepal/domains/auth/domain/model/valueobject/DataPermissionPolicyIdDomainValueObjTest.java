package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DataPermissionPolicyIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        DataPermissionPolicyIdDomainValueObj id = new DataPermissionPolicyIdDomainValueObj("policy-1");
        TestIo.input("value", "policy-1");
        TestIo.output("value", id.getValue());
        assertEquals("policy-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new DataPermissionPolicyIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new DataPermissionPolicyIdDomainValueObj("  "));
    }

}
