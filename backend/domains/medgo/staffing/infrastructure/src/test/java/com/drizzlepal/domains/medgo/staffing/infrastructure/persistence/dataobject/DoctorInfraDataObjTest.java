package com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class DoctorInfraDataObjTest {

    @Test
    void shouldSetAndGetAllFields() {
        DoctorInfraDataObj dataObject = new DoctorInfraDataObj();
        LocalDateTime now = LocalDateTime.now();
        TestIo.input("id", "doctor-1");
        TestIo.input("deptId", "dept-1");
        TestIo.input("name", "张三");
        TestIo.input("title", "CHIEF");
        TestIo.input("skills", "心内科,冠心病");
        TestIo.input("intro", "擅长心内科");
        TestIo.input("avatar", "avatar.jpg");
        TestIo.input("rating", new BigDecimal("4.5"));
        TestIo.input("browseCount", 10);
        TestIo.input("accepting", Boolean.TRUE);
        TestIo.input("studioId", "studio-1");
        dataObject.setId("doctor-1");
        dataObject.setDeptId("dept-1");
        dataObject.setName("张三");
        dataObject.setTitle("CHIEF");
        dataObject.setSkills("心内科,冠心病");
        dataObject.setIntro("擅长心内科");
        dataObject.setAvatar("avatar.jpg");
        dataObject.setRating(new BigDecimal("4.5"));
        dataObject.setBrowseCount(10);
        dataObject.setAccepting(Boolean.TRUE);
        dataObject.setStudioId("studio-1");
        dataObject.setDeleted(Boolean.FALSE);
        dataObject.setCreatedAt(now);
        dataObject.setUpdatedAt(now);
        dataObject.setDeletedAt(null);
        dataObject.setCreatedBy("admin");
        dataObject.setUpdatedBy("admin");
        dataObject.setDeletedBy(null);
        TestIo.output("name", dataObject.getName());
        assertEquals("doctor-1", dataObject.getId());
        assertEquals("dept-1", dataObject.getDeptId());
        assertEquals("张三", dataObject.getName());
        assertEquals("CHIEF", dataObject.getTitle());
        assertEquals("心内科,冠心病", dataObject.getSkills());
        assertEquals("擅长心内科", dataObject.getIntro());
        assertEquals("avatar.jpg", dataObject.getAvatar());
        assertEquals(new BigDecimal("4.5"), dataObject.getRating());
        assertEquals(10, dataObject.getBrowseCount());
        assertTrue(dataObject.getAccepting());
        assertEquals("studio-1", dataObject.getStudioId());
        assertFalse(dataObject.getDeleted());
        assertEquals(now, dataObject.getCreatedAt());
        assertEquals(now, dataObject.getUpdatedAt());
        assertNull(dataObject.getDeletedAt());
        assertEquals("admin", dataObject.getCreatedBy());
        assertEquals("admin", dataObject.getUpdatedBy());
        assertNull(dataObject.getDeletedBy());
    }

}
