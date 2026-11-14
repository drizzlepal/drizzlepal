package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.enums.RoleStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RoleDomainAggregateTest implements DomainAggregate {

    private RoleDomainAggregate newRole(RoleStatusDomainEnum status) {
        return new RoleDomainAggregate(new RoleIdDomainValueObj("role-1"), "管理员", status,
                Set.of(new PermissionIdDomainValueObj("p-1")));
    }

    @Test
    void shouldConstructAndReturnGetters() {
        RoleDomainAggregate role = newRole(RoleStatusDomainEnum.ACTIVE);
        TestIo.input("name", "管理员");
        TestIo.output("status", role.getStatus().name());
        assertEquals("role-1", role.getId().getValue());
        assertEquals("管理员", role.getName());
        assertEquals(RoleStatusDomainEnum.ACTIVE, role.getStatus());
        assertEquals(Set.of(new PermissionIdDomainValueObj("p-1")), role.getPermissionIds());
        assertFalse(role.isBuiltIn());
    }

    @Test
    void shouldActivateFromInactive() {
        RoleDomainAggregate role = newRole(RoleStatusDomainEnum.INACTIVE);
        role.activate();
        TestIo.input("from", "INACTIVE");
        TestIo.output("status", role.getStatus().name());
        assertEquals(RoleStatusDomainEnum.ACTIVE, role.getStatus());
    }

    @Test
    void shouldThrowWhenActivateNonInactiveRole() {
        RoleDomainAggregate role = newRole(RoleStatusDomainEnum.ACTIVE);
        IllegalStateTransitionException ex = assertThrows(IllegalStateTransitionException.class, role::activate);
        TestIo.input("from", "ACTIVE");
        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("启用"));
    }

    @Test
    void shouldDeactivateFromActive() {
        RoleDomainAggregate role = newRole(RoleStatusDomainEnum.ACTIVE);
        role.deactivate();
        TestIo.input("from", "ACTIVE");
        TestIo.output("status", role.getStatus().name());
        assertEquals(RoleStatusDomainEnum.INACTIVE, role.getStatus());
    }

    @Test
    void shouldThrowWhenDeactivateNonActiveRole() {
        RoleDomainAggregate role = newRole(RoleStatusDomainEnum.INACTIVE);
        IllegalStateTransitionException ex = assertThrows(IllegalStateTransitionException.class, role::deactivate);
        TestIo.input("from", "INACTIVE");
        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("停用"));
    }

    @Test
    void shouldSetBuiltInFlag() {
        RoleDomainAggregate role = newRole(RoleStatusDomainEnum.ACTIVE);
        role.setBuiltIn(true);
        TestIo.input("builtIn", true);
        TestIo.output("isBuiltIn", role.isBuiltIn());
        assertTrue(role.isBuiltIn());
    }

}
