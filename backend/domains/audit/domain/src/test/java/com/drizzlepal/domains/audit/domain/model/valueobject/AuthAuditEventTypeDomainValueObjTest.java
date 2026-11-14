package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class AuthAuditEventTypeDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldExposeAllEventTypeConstants() {
        TestIo.input("class", AuthAuditEventTypeDomainValueObj.class.getSimpleName());
        TestIo.output("logoutAll", AuthAuditEventTypeDomainValueObj.LOGOUT_ALL);
        TestIo.output("refreshReject", AuthAuditEventTypeDomainValueObj.REFRESH_REJECT);
        TestIo.output("permissionGranted", AuthAuditEventTypeDomainValueObj.PERMISSION_GRANTED);
        TestIo.output("resourceAccessGranted", AuthAuditEventTypeDomainValueObj.RESOURCE_ACCESS_GRANTED);
        TestIo.output("dataScopeResolved", AuthAuditEventTypeDomainValueObj.DATA_SCOPE_RESOLVED);
        TestIo.output("userScopeChecked", AuthAuditEventTypeDomainValueObj.USER_SCOPE_CHECKED);
        assertEquals("LOGOUT_ALL", AuthAuditEventTypeDomainValueObj.LOGOUT_ALL);
        assertEquals("REFRESH_REJECT", AuthAuditEventTypeDomainValueObj.REFRESH_REJECT);
        assertEquals("PERMISSION_GRANTED", AuthAuditEventTypeDomainValueObj.PERMISSION_GRANTED);
        assertEquals("RESOURCE_ACCESS_GRANTED", AuthAuditEventTypeDomainValueObj.RESOURCE_ACCESS_GRANTED);
        assertEquals("DATA_SCOPE_RESOLVED", AuthAuditEventTypeDomainValueObj.DATA_SCOPE_RESOLVED);
        assertEquals("USER_SCOPE_CHECKED", AuthAuditEventTypeDomainValueObj.USER_SCOPE_CHECKED);
    }

}
