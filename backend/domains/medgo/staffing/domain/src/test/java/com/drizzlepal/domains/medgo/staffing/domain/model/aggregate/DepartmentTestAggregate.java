package com.drizzlepal.domains.medgo.staffing.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentIdDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DepartmentTestAggregate implements DomainAggregate {

    @Test
    void shouldConstructAndReturnGetters() {
        DepartmentDomainAggregate dept = new DepartmentDomainAggregate(
                new DepartmentIdDomainValueObj("dept-1"), "心内科", "心内", "心血管内科", 1);
        TestIo.input("id", "dept-1");
        TestIo.output("name", dept.getName());
        assertEquals("dept-1", dept.getId().getValue());
        assertEquals("心内科", dept.getName());
        assertEquals("心内", dept.getAlias());
        assertEquals("心血管内科", dept.getDescription());
        assertEquals(1, dept.getSort());
    }

    @Test
    void shouldRejectBlankName() {
        TestIo.input("name", "   ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new DepartmentDomainAggregate(new DepartmentIdDomainValueObj("dept-1"), "   ", null, null, 1));
    }

    @Test
    void shouldUpdateProfile() {
        DepartmentDomainAggregate dept = new DepartmentDomainAggregate(
                new DepartmentIdDomainValueObj("dept-1"), "心内科", "心内", "心血管内科", 1);
        dept.updateProfile("心内科二", "心二", "新简介", 5);
        TestIo.input("name", "心内科二");
        TestIo.output("sort", dept.getSort());
        assertEquals("心内科二", dept.getName());
        assertEquals("心二", dept.getAlias());
        assertEquals("新简介", dept.getDescription());
        assertEquals(5, dept.getSort());
        assertThrows(IllegalArgumentException.class, () -> dept.updateProfile("   ", null, null, 1));
    }

}
