package com.drizzlepal.domains.auth.domain.model.valueobject;

import java.util.Set;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DataAccessScopeDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldCreateUnrestrictedScopeViaAllFactory() {
        DataAccessScopeDomainValueObj scope = DataAccessScopeDomainValueObj.all();
        TestIo.input("factory", "all()");
        TestIo.output("selfOnly", scope.isSelfOnly());
        assertFalse(scope.isSelfOnly());
        assertEquals(Set.of(), scope.getCategoryWhitelist());
        assertEquals(Set.of(), scope.getCategoryBlacklist());
        assertEquals(Set.of(), scope.getTagWhitelist());
        assertEquals(Set.of(), scope.getTagBlacklist());
        assertEquals(Set.of(), scope.getOrganizationWhitelist());
        assertEquals(Set.of(), scope.getOrganizationBlacklist());
        assertEquals(Set.of(), scope.getOwnerWhitelist());
        assertEquals(Set.of(), scope.getOwnerBlacklist());
        assertEquals(Set.of(), scope.getResourceTypeWhitelist());
        assertEquals(Set.of(), scope.getResourceTypeBlacklist());
    }

    @Test
    void shouldConstructFiveArgsAndDefaultOrganizationSets() {
        DataAccessScopeDomainValueObj scope = new DataAccessScopeDomainValueObj(true, Set.of("cat-1"), Set.of("cat-2"),
                Set.of("tag-1"), Set.of("tag-2"));
        TestIo.input("selfOnly", true);
        TestIo.output("categoryWhitelist", scope.getCategoryWhitelist());
        assertTrue(scope.isSelfOnly());
        assertEquals(Set.of("cat-1"), scope.getCategoryWhitelist());
        assertEquals(Set.of("cat-2"), scope.getCategoryBlacklist());
        assertEquals(Set.of("tag-1"), scope.getTagWhitelist());
        assertEquals(Set.of("tag-2"), scope.getTagBlacklist());
        assertEquals(Set.of(), scope.getOrganizationWhitelist());
        assertEquals(Set.of(), scope.getOrganizationBlacklist());
        assertEquals(Set.of(), scope.getOwnerWhitelist());
        assertEquals(Set.of(), scope.getOwnerBlacklist());
        assertEquals(Set.of(), scope.getResourceTypeWhitelist());
        assertEquals(Set.of(), scope.getResourceTypeBlacklist());
    }

    @Test
    void shouldConstructFullScopeWithAllSets() {
        DataAccessScopeDomainValueObj scope = new DataAccessScopeDomainValueObj(false, Set.of("cw"), Set.of("cb"),
                Set.of("tw"), Set.of("tb"), Set.of("ow"), Set.of("ob"), Set.of("ww"), Set.of("wb"), Set.of("rw"),
                Set.of("rb"));
        TestIo.input("constructor", "full");
        TestIo.output("organizationWhitelist", scope.getOrganizationWhitelist());
        assertEquals(Set.of("ow"), scope.getOrganizationWhitelist());
        assertEquals(Set.of("ob"), scope.getOrganizationBlacklist());
        assertEquals(Set.of("ww"), scope.getOwnerWhitelist());
        assertEquals(Set.of("wb"), scope.getOwnerBlacklist());
        assertEquals(Set.of("rw"), scope.getResourceTypeWhitelist());
        assertEquals(Set.of("rb"), scope.getResourceTypeBlacklist());
        assertFalse(scope.isSelfOnly());
    }

    @Test
    void shouldDefaultNullSetsToEmpty() {
        DataAccessScopeDomainValueObj scope = new DataAccessScopeDomainValueObj(true, null, null, null, null, null,
                null, null, null, null, null);
        TestIo.input("allSets", "null");
        TestIo.output("categoryWhitelist", scope.getCategoryWhitelist());
        assertEquals(Set.of(), scope.getCategoryWhitelist());
        assertEquals(Set.of(), scope.getCategoryBlacklist());
        assertEquals(Set.of(), scope.getTagWhitelist());
        assertEquals(Set.of(), scope.getTagBlacklist());
        assertEquals(Set.of(), scope.getOrganizationWhitelist());
        assertEquals(Set.of(), scope.getOrganizationBlacklist());
        assertEquals(Set.of(), scope.getOwnerWhitelist());
        assertEquals(Set.of(), scope.getOwnerBlacklist());
        assertEquals(Set.of(), scope.getResourceTypeWhitelist());
        assertEquals(Set.of(), scope.getResourceTypeBlacklist());
    }

}
