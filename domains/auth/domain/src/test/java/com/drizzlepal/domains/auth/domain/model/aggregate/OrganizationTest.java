package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationId;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class OrganizationTest {

    @Test
    void shouldConstructAndReturnGetters() {
        OrganizationId id = new OrganizationId("org-1");
        OrganizationId parentId = new OrganizationId("parent-1");
        Organization org = new Organization(id, "OrgName", parentId, 1, OrganizationStatus.ACTIVE, "Description");
        TestIo.input("name", "OrgName");
        TestIo.input("sort", 1);
        TestIo.input("status", OrganizationStatus.ACTIVE);
        TestIo.output("id", org.getId().getValue());
        TestIo.output("name", org.getName());
        TestIo.output("parentId", org.getParentId().getValue());
        TestIo.output("sort", org.getSort());
        TestIo.output("status", org.getStatus());
        TestIo.output("description", org.getDescription());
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
        TestIo.input("name", "OrgName");
        TestIo.input("parentId", (Object) null);
        TestIo.input("description", (Object) null);
        TestIo.output("parentId", org.getParentId());
        TestIo.output("description", org.getDescription());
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
        org.setDescription("NewDesc");
        TestIo.input("newName", "NewName");
        TestIo.input("newSort", 2);
        TestIo.output("id", org.getId().getValue());
        TestIo.output("name", org.getName());
        TestIo.output("parentId", org.getParentId().getValue());
        TestIo.output("sort", org.getSort());
        TestIo.output("status", org.getStatus());
        TestIo.output("description", org.getDescription());
        assertEquals(newId, org.getId());
        assertEquals("NewName", org.getName());
        assertEquals(newParentId, org.getParentId());
        assertEquals(2, org.getSort());
        assertEquals(OrganizationStatus.ACTIVE, org.getStatus());
        assertEquals("NewDesc", org.getDescription());
    }

    @Test
    void shouldTransitionViaStateMachineMethods() {
        Organization org = new Organization(new OrganizationId("org-1"), "Name", null, 1, OrganizationStatus.ACTIVE,
                null);
        TestIo.input("fromStatus", OrganizationStatus.ACTIVE);
        org.deactivate();
        TestIo.output("deactivated", org.getStatus());
        assertEquals(OrganizationStatus.INACTIVE, org.getStatus());
        org.activate();
        TestIo.output("activated", org.getStatus());
        assertEquals(OrganizationStatus.ACTIVE, org.getStatus());
        org.deactivate();
        assertThrows(IllegalStateTransitionException.class, org::deactivate);
        TestIo.output("illegalDeactivateThrown", true);
    }

}
