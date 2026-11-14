package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.util.LinkedHashSet;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class PermissionDomainAggregateTest implements DomainAggregate {

    @Test
    void shouldConstructAndReturnGetters() {
        PermissionDomainAggregate permission = new PermissionDomainAggregate(
                new PermissionIdDomainValueObj("p-1"), "用户管理", Set.of(new ResourceIdDomainValueObj("r-1")));
        TestIo.input("name", "用户管理");
        TestIo.output("resourceCount", permission.getResourceIds().size());
        assertEquals("p-1", permission.getId().getValue());
        assertEquals("用户管理", permission.getName());
        assertEquals(Set.of(new ResourceIdDomainValueObj("r-1")), permission.getResourceIds());
        assertFalse(permission.isBuiltIn());
    }

    @Test
    void shouldDefaultToEmptyResourceIdsWhenNull() {
        PermissionDomainAggregate permission = new PermissionDomainAggregate(
                new PermissionIdDomainValueObj("p-1"), "空权限", null);
        TestIo.input("resourceIds", "null");
        TestIo.output("resourceCount", permission.getResourceIds().size());
        assertTrue(permission.getResourceIds().isEmpty());
        assertTrue(permission.getResourceIds() instanceof LinkedHashSet);
    }

    @Test
    void shouldThrowWhenNameIsNullOrBlank() {
        TestIo.input("name", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new PermissionDomainAggregate(
                new PermissionIdDomainValueObj("p"), null, null));
        TestIo.input("name", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new PermissionDomainAggregate(
                new PermissionIdDomainValueObj("p"), " ", null));
    }

    @Test
    void shouldRenamePermission() {
        PermissionDomainAggregate permission = new PermissionDomainAggregate(
                new PermissionIdDomainValueObj("p-1"), "旧名", null);
        permission.rename("新名");
        TestIo.input("newName", "新名");
        TestIo.output("name", permission.getName());
        assertEquals("新名", permission.getName());
    }

    @Test
    void shouldThrowWhenRenameWithBlankName() {
        PermissionDomainAggregate permission = new PermissionDomainAggregate(
                new PermissionIdDomainValueObj("p-1"), "旧名", null);
        TestIo.input("newName", "");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> permission.rename(""));
    }

    @Test
    void shouldReplaceResources() {
        PermissionDomainAggregate permission = new PermissionDomainAggregate(
                new PermissionIdDomainValueObj("p-1"), "权限", Set.of(new ResourceIdDomainValueObj("r-1")));
        permission.replaceResources(Set.of(new ResourceIdDomainValueObj("r-2"), new ResourceIdDomainValueObj("r-3")));
        TestIo.input("newResourceIds", 2);
        TestIo.output("resourceCount", permission.getResourceIds().size());
        assertEquals(2, permission.getResourceIds().size());
        permission.replaceResources(null);
        TestIo.input("newResourceIds", "null");
        TestIo.output("resourceCountAfterNull", permission.getResourceIds().size());
        assertTrue(permission.getResourceIds().isEmpty());
    }

    @Test
    void shouldAssertDeletablePerBuiltInAndGrant() {
        PermissionDomainAggregate permission = new PermissionDomainAggregate(
                new PermissionIdDomainValueObj("builtin"), "内置权限", null);
        permission.setBuiltIn(true);
        BuiltInEntityProtectedExceptionDomainException ex = assertThrows(
                BuiltInEntityProtectedExceptionDomainException.class, () -> permission.assertDeletable(false));
        TestIo.input("builtIn", true);
        TestIo.input("granted", false);
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("BuiltInEntityProtected", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("权限"));

        permission.assertDeletable(true);
        TestIo.input("granted", true);
        TestIo.output("deletableWithGrant", true);
        assertTrue(true);

        PermissionDomainAggregate normal = new PermissionDomainAggregate(
                new PermissionIdDomainValueObj("p-2"), "普通权限", null);
        normal.assertDeletable(false);
        TestIo.input("builtIn", false);
        TestIo.output("deletableNonBuiltIn", true);
        assertTrue(true);
    }

}
