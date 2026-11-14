package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ResourceDomainAggregateTest implements DomainAggregate {

    @Test
    void shouldConstructAndReturnGetters() {
        ResourceDomainAggregate resource = new ResourceDomainAggregate(new ResourceIdDomainValueObj("api.users.page"),
                ResourceTypeDomainEnum.API, "用户分页");
        TestIo.input("name", "用户分页");
        TestIo.output("type", resource.getType().name());
        assertEquals("api.users.page", resource.getId().getValue());
        assertEquals(ResourceTypeDomainEnum.API, resource.getType());
        assertEquals("用户分页", resource.getName());
        assertFalse(resource.isBuiltIn());
        assertNull(resource.getTagId());
    }

    @Test
    void shouldThrowWhenNameIsNullOrBlank() {
        TestIo.input("name", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ResourceDomainAggregate(
                new ResourceIdDomainValueObj("r"), ResourceTypeDomainEnum.MENU, null));
        TestIo.input("name", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ResourceDomainAggregate(
                new ResourceIdDomainValueObj("r"), ResourceTypeDomainEnum.MENU, " "));
    }

    @Test
    void shouldRenameResource() {
        ResourceDomainAggregate resource = new ResourceDomainAggregate(new ResourceIdDomainValueObj("r"),
                ResourceTypeDomainEnum.MENU, "旧名");
        resource.rename("新名");
        TestIo.input("newName", "新名");
        TestIo.output("name", resource.getName());
        assertEquals("新名", resource.getName());
    }

    @Test
    void shouldThrowWhenRenameWithBlankName() {
        ResourceDomainAggregate resource = new ResourceDomainAggregate(new ResourceIdDomainValueObj("r"),
                ResourceTypeDomainEnum.MENU, "旧名");
        TestIo.input("newName", " ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> resource.rename(" "));
    }

    @Test
    void shouldBindAndUnbindTag() {
        ResourceDomainAggregate resource = new ResourceDomainAggregate(new ResourceIdDomainValueObj("r"),
                ResourceTypeDomainEnum.MENU, "菜单");
        resource.bindTag("tag-1");
        TestIo.input("tagId", "tag-1");
        TestIo.output("tagId", resource.getTagId());
        assertEquals("tag-1", resource.getTagId());
        resource.bindTag(null);
        TestIo.input("tagId", "null");
        TestIo.output("tagIdAfterUnbind", "null");
        assertNull(resource.getTagId());
    }

    @Test
    void shouldSetBuiltInFlag() {
        ResourceDomainAggregate resource = new ResourceDomainAggregate(new ResourceIdDomainValueObj("r"),
                ResourceTypeDomainEnum.MENU, "菜单");
        resource.setBuiltIn(true);
        TestIo.input("builtIn", true);
        TestIo.output("isBuiltIn", resource.isBuiltIn());
        assertTrue(resource.isBuiltIn());
    }

    @Test
    void shouldPassAssertDeletableForNonBuiltIn() {
        ResourceDomainAggregate resource = new ResourceDomainAggregate(new ResourceIdDomainValueObj("r"),
                ResourceTypeDomainEnum.MENU, "菜单");
        TestIo.input("builtIn", false);
        resource.assertDeletable(false);
        TestIo.output("deletable", true);
        assertTrue(true);
    }

    @Test
    void shouldThrowAssertDeletableForBuiltInWithoutGrant() {
        ResourceDomainAggregate resource = new ResourceDomainAggregate(new ResourceIdDomainValueObj("builtin"),
                ResourceTypeDomainEnum.MENU, "菜单");
        resource.setBuiltIn(true);
        BuiltInEntityProtectedExceptionDomainException ex = assertThrows(
                BuiltInEntityProtectedExceptionDomainException.class, () -> resource.assertDeletable(false));
        TestIo.input("builtIn", true);
        TestIo.input("granted", false);
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("BuiltInEntityProtected", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("资源"));
    }

    @Test
    void shouldPassAssertDeletableForBuiltInWithGrant() {
        ResourceDomainAggregate resource = new ResourceDomainAggregate(new ResourceIdDomainValueObj("builtin"),
                ResourceTypeDomainEnum.MENU, "菜单");
        resource.setBuiltIn(true);
        TestIo.input("granted", true);
        resource.assertDeletable(true);
        TestIo.output("deletable", true);
        assertTrue(true);
    }

}
