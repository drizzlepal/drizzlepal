package com.drizzlepal.domains.auth.application.dto;

import java.util.Set;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DataScopeFilterAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        DataScopeFilterAppDto dto = new DataScopeFilterAppDto(true, Set.of("cat-1"), Set.of("tag-1"),
                Set.of("org-1"), Set.of("owner-1"), Set.of("type-1"));
        TestIo.input("selfOnly", "true");
        TestIo.output("selfOnly", dto.isSelfOnly());
        assertTrue(dto.isSelfOnly());
        assertEquals(Set.of("cat-1"), dto.getCategoryBlacklist());
        assertEquals(Set.of("tag-1"), dto.getTagBlacklist());
        assertEquals(Set.of("org-1"), dto.getOrganizationBlacklist());
        assertEquals(Set.of("owner-1"), dto.getOwnerBlacklist());
        assertEquals(Set.of("type-1"), dto.getResourceTypeBlacklist());
    }

    @Test
    void shouldNormalizeNullSetsAndAllowAll() {
        DataScopeFilterAppDto dto = new DataScopeFilterAppDto(true, null, null, null, null, null);
        TestIo.input("selfOnly", "true");
        TestIo.output("selfOnly", dto.isSelfOnly());
        assertTrue(dto.isSelfOnly());
        assertEquals(Set.of(), dto.getCategoryBlacklist());
        assertEquals(Set.of(), dto.getTagBlacklist());
        assertEquals(Set.of(), dto.getOrganizationBlacklist());
        assertEquals(Set.of(), dto.getOwnerBlacklist());
        assertEquals(Set.of(), dto.getResourceTypeBlacklist());
        DataScopeFilterAppDto all = DataScopeFilterAppDto.allowAll();
        assertFalse(all.isSelfOnly());
        assertEquals(Set.of(), all.getCategoryBlacklist());
    }

}
