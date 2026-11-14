package com.drizzlepal.domains.auth.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DataScopeTypeTestDomainEnum implements DomainEnum {

    @Test
    void shouldHaveTwelveScopeTypes() {
        DataScopeTypeDomainEnum[] values = DataScopeTypeDomainEnum.values();
        TestIo.input("enum", DataScopeTypeDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(12, values.length);
    }

    @Test
    void shouldRequireScopeValuesForWhitelistAndBlacklistTypes() {
        TestIo.input("type", "TAG_ID_WHITELIST");
        TestIo.output("requiresScopeValues", DataScopeTypeDomainEnum.TAG_ID_WHITELIST.requiresScopeValues());
        assertTrue(DataScopeTypeDomainEnum.TAG_CATEGORY_ID_WHITELIST.requiresScopeValues());
        assertTrue(DataScopeTypeDomainEnum.TAG_CATEGORY_ID_BLACKLIST.requiresScopeValues());
        assertTrue(DataScopeTypeDomainEnum.TAG_ID_WHITELIST.requiresScopeValues());
        assertTrue(DataScopeTypeDomainEnum.TAG_ID_BLACKLIST.requiresScopeValues());
        assertTrue(DataScopeTypeDomainEnum.ORGANIZATION_ID_WHITELIST.requiresScopeValues());
        assertTrue(DataScopeTypeDomainEnum.ORGANIZATION_ID_BLACKLIST.requiresScopeValues());
        assertTrue(DataScopeTypeDomainEnum.OWNER_ID_WHITELIST.requiresScopeValues());
        assertTrue(DataScopeTypeDomainEnum.OWNER_ID_BLACKLIST.requiresScopeValues());
        assertTrue(DataScopeTypeDomainEnum.RESOURCE_TYPE_WHITELIST.requiresScopeValues());
        assertTrue(DataScopeTypeDomainEnum.RESOURCE_TYPE_BLACKLIST.requiresScopeValues());
    }

    @Test
    void shouldNotRequireScopeValuesForAllAndSelf() {
        TestIo.input("type", "ALL");
        TestIo.output("requiresScopeValuesAll", DataScopeTypeDomainEnum.ALL.requiresScopeValues());
        assertFalse(DataScopeTypeDomainEnum.ALL.requiresScopeValues());
        assertFalse(DataScopeTypeDomainEnum.SELF.requiresScopeValues());
    }

    @Test
    void shouldResolveEachTypeByName() {
        TestIo.input("name", "SELF");
        TestIo.output("valueOfSelf", DataScopeTypeDomainEnum.valueOf("SELF").name());
        assertEquals(DataScopeTypeDomainEnum.SELF, DataScopeTypeDomainEnum.valueOf("SELF"));
        TestIo.input("name", "RESOURCE_TYPE_BLACKLIST");
        TestIo.output("valueOfLast", DataScopeTypeDomainEnum.valueOf("RESOURCE_TYPE_BLACKLIST").name());
        assertEquals(DataScopeTypeDomainEnum.RESOURCE_TYPE_BLACKLIST,
                DataScopeTypeDomainEnum.valueOf("RESOURCE_TYPE_BLACKLIST"));
    }

}
