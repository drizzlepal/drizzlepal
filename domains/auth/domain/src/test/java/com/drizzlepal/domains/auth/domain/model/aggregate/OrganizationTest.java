package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrganizationTest {

    @Test
    void shouldConstructAndReturnGetters() {
        OrganizationId id = new OrganizationId("org-1");
        OrganizationId parentId = new OrganizationId("parent-1");
        Organization org = new Organization(id, "OrgName", parentId, 1, OrganizationStatus.ACTIVE, "Description");
        assertEquals(id, org.getId());
        assertEquals("OrgName", org.getName());
        assertEquals(parentId, org.getParentId());
        assertEquals(1, org.getSort());
        assertEquals(OrganizationStatus.ACTIVE, org.getStatus());
        assertEquals("Description", org.getDescription());
    }

    @Test
    void shouldAcceptNullParentId() {
        Organization org = new Organization(new OrganizationId("org-1"), "OrgName", null, 1, OrganizationStatus.ACTIVE,
                null);
        assertNull(org.getParentId());
        assertNull(org.getDescription());
    }

    @Test
    void shouldUpdateValuesViaSetters() {
        Organization org = new Organization(new OrganizationId("org-1"), "Name", new OrganizationId("parent-1"), 1,
                OrganizationStatus.ACTIVE, "Desc");
        OrganizationId newId = new OrganizationId("org-2");
        org.setId(newId);
        org.setName("NewName");
        OrganizationId newParentId = new OrganizationId("parent-2");
        org.setParentId(newParentId);
        org.setSort(2);
        org.setStatus(OrganizationStatus.INACTIVE);
        org.setDescription("NewDesc");
        assertEquals(newId, org.getId());
        assertEquals("NewName", org.getName());
        assertEquals(newParentId, org.getParentId());
        assertEquals(2, org.getSort());
        assertEquals(OrganizationStatus.INACTIVE, org.getStatus());
        assertEquals("NewDesc", org.getDescription());
    }

}
