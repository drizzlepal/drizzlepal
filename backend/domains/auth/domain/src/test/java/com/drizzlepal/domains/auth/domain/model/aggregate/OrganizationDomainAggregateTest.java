package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationIdDomainValueObj;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class OrganizationDomainAggregateTest implements DomainAggregate {

    @Test
    void shouldConstructAndReturnGetters() {
        OrganizationIdDomainValueObj id = new OrganizationIdDomainValueObj("org-1");
        OrganizationIdDomainValueObj parentId = new OrganizationIdDomainValueObj("parent-1");
        OrganizationDomainAggregate org = new OrganizationDomainAggregate(id, "OrgName", parentId, 1,
                OrganizationStatusDomainEnum.ACTIVE, "Description");
        TestIo.input("name", "OrgName");
        TestIo.input("sort", 1);
        TestIo.input("status", OrganizationStatusDomainEnum.ACTIVE);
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
        assertEquals(OrganizationStatusDomainEnum.ACTIVE, org.getStatus());
        assertEquals("Description", org.getDescription());
    }

    @Test
    void shouldAcceptNullParentId() {
        OrganizationDomainAggregate org = new OrganizationDomainAggregate(new OrganizationIdDomainValueObj("org-1"),
                "OrgName", null, 1, OrganizationStatusDomainEnum.ACTIVE, null);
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
        OrganizationDomainAggregate org = new OrganizationDomainAggregate(new OrganizationIdDomainValueObj("org-1"),
                "Name", new OrganizationIdDomainValueObj("parent-1"), 1, OrganizationStatusDomainEnum.ACTIVE, "Desc");
        OrganizationIdDomainValueObj newId = new OrganizationIdDomainValueObj("org-2");
        org.setId(newId);
        org.setName("NewName");
        OrganizationIdDomainValueObj newParentId = new OrganizationIdDomainValueObj("parent-2");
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
        assertEquals(OrganizationStatusDomainEnum.ACTIVE, org.getStatus());
        assertEquals("NewDesc", org.getDescription());
    }

    @Test
    void shouldTransitionViaStateMachineMethods() {
        OrganizationDomainAggregate org = new OrganizationDomainAggregate(new OrganizationIdDomainValueObj("org-1"),
                "Name", null, 1, OrganizationStatusDomainEnum.ACTIVE, null);
        TestIo.input("fromStatus", OrganizationStatusDomainEnum.ACTIVE);
        org.deactivate();
        TestIo.output("deactivated", org.getStatus());
        assertEquals(OrganizationStatusDomainEnum.INACTIVE, org.getStatus());
        org.activate();
        TestIo.output("activated", org.getStatus());
        assertEquals(OrganizationStatusDomainEnum.ACTIVE, org.getStatus());
        org.deactivate();
        assertThrows(IllegalStateTransitionException.class, org::deactivate);
        TestIo.output("illegalDeactivateThrown", true);
    }

}
