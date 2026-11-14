package com.drizzlepal.domains.tag.application.dto;

import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagDataScopeAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldAllowAllWhenNoRestriction() {
        TagDataScopeAppDto scope = TagDataScopeAppDto.all("admin");
        TestIo.input("tagId", "tag-1");
        TestIo.output("allow", scope.allowsTag("tag-1", List.of("cat-1"), "someone"));
        assertTrue(scope.allowsTag("tag-1", List.of("cat-1"), "someone"));
        assertTrue(scope.allowsTag("tag-1", null, "someone"));
        assertTrue(scope.allowsTagCategory("cat-1", "someone"));
        assertEquals("admin", scope.getOperatorId());
        assertFalse(scope.isSelfOnly());
        assertEquals(Set.of(), scope.getCategoryWhitelist());
        assertEquals(Set.of(), scope.getCategoryBlacklist());
        assertEquals(Set.of(), scope.getTagWhitelist());
        assertEquals(Set.of(), scope.getTagBlacklist());
    }

    @Test
    void shouldRejectWhenSelfOnlyAndNotOwner() {
        TagDataScopeAppDto scope = new TagDataScopeAppDto("admin", true, null, null, null, null);
        TestIo.input("createdBy", "other");
        TestIo.output("allow", scope.allowsTag("tag-1", List.of("cat-1"), "other"));
        assertFalse(scope.allowsTag("tag-1", List.of("cat-1"), "other"));
        assertFalse(scope.allowsTagCategory("cat-1", "other"));
        assertTrue(scope.allowsTag("tag-1", List.of("cat-1"), "admin"));
        assertTrue(scope.allowsTagCategory("cat-1", "admin"));
    }

    @Test
    void shouldApplyCategoryBlacklistAndWhitelist() {
        TagDataScopeAppDto black = new TagDataScopeAppDto("admin", false, Set.of(), Set.of("cat-1"), Set.of(),
                Set.of());
        TestIo.input("categoryId", "cat-1");
        TestIo.output("blackListReject", black.allowsTagCategory("cat-1", "admin"));
        assertFalse(black.allowsTagCategory("cat-1", "admin"));
        assertFalse(black.allowsTag("tag-1", List.of("cat-1"), "admin"));
        assertTrue(black.allowsTagCategory("cat-2", "admin"));

        TagDataScopeAppDto white = new TagDataScopeAppDto("admin", false, Set.of("cat-1"), Set.of(), Set.of(),
                Set.of());
        assertTrue(white.allowsTagCategory("cat-1", "admin"));
        assertFalse(white.allowsTagCategory("cat-2", "admin"));
        assertTrue(white.allowsTag("tag-1", List.of("cat-1", "cat-2"), "admin"));
        assertFalse(white.allowsTag("tag-1", List.of("cat-2"), "admin"));
    }

    @Test
    void shouldApplyTagBlacklistAndWhitelist() {
        TagDataScopeAppDto black = new TagDataScopeAppDto("admin", false, Set.of(), Set.of(), Set.of(),
                Set.of("tag-1"));
        TestIo.input("tagId", "tag-1");
        TestIo.output("blackListReject", black.allowsTag("tag-1", List.of("cat-1"), "admin"));
        assertFalse(black.allowsTag("tag-1", List.of("cat-1"), "admin"));
        assertTrue(black.allowsTag("tag-2", List.of("cat-1"), "admin"));

        TagDataScopeAppDto white = new TagDataScopeAppDto("admin", false, Set.of(), Set.of(), Set.of("tag-1"),
                Set.of());
        assertTrue(white.allowsTag("tag-1", List.of("cat-1"), "admin"));
        assertFalse(white.allowsTag("tag-2", List.of("cat-1"), "admin"));
    }

}
