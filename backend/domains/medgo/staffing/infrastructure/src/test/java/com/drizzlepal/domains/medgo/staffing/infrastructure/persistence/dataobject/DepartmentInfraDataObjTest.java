package com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DepartmentInfraDataObjTest {

    @Test
    void shouldSetAndGetAllFields() {
        DepartmentInfraDataObj dataObject = new DepartmentInfraDataObj();
        LocalDateTime now = LocalDateTime.now();
        TestIo.input("id", "dept-1");
        TestIo.input("name", "心内科");
        TestIo.input("alias", "心内");
        TestIo.input("description", "心血管内科");
        TestIo.input("sort", 5);
        dataObject.setId("dept-1");
        dataObject.setName("心内科");
        dataObject.setAlias("心内");
        dataObject.setDescription("心血管内科");
        dataObject.setSort(5);
        dataObject.setDeleted(Boolean.TRUE);
        dataObject.setCreatedAt(now);
        dataObject.setUpdatedAt(now);
        dataObject.setDeletedAt(now);
        dataObject.setCreatedBy("admin");
        dataObject.setUpdatedBy("admin");
        dataObject.setDeletedBy("admin");
        TestIo.output("name", dataObject.getName());
        assertEquals("dept-1", dataObject.getId());
        assertEquals("心内科", dataObject.getName());
        assertEquals("心内", dataObject.getAlias());
        assertEquals("心血管内科", dataObject.getDescription());
        assertEquals(5, dataObject.getSort());
        assertTrue(dataObject.getDeleted());
        assertEquals(now, dataObject.getCreatedAt());
        assertEquals(now, dataObject.getUpdatedAt());
        assertEquals(now, dataObject.getDeletedAt());
        assertEquals("admin", dataObject.getCreatedBy());
        assertEquals("admin", dataObject.getUpdatedBy());
        assertEquals("admin", dataObject.getDeletedBy());
    }

    @Test
    void shouldDefaultToNullAndFalseWhenNotSet() {
        DepartmentInfraDataObj dataObject = new DepartmentInfraDataObj();
        TestIo.input("id", null);
        TestIo.output("id", dataObject.getId());
        assertNull(dataObject.getId());
        assertNull(dataObject.getName());
        assertNull(dataObject.getAlias());
        assertNull(dataObject.getDescription());
        assertNull(dataObject.getDeleted());
        assertNull(dataObject.getCreatedAt());
        assertNull(dataObject.getUpdatedAt());
        assertNull(dataObject.getDeletedAt());
        assertNull(dataObject.getCreatedBy());
        assertNull(dataObject.getUpdatedBy());
        assertNull(dataObject.getDeletedBy());
    }

}
