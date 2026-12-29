package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** 简历附件数据对象单测：覆盖各字段的 getter/setter 与 Boolean 包装字段。 */
class ResumeAttachmentInfraDataObjTest {

    @Test
    void resumeAttachmentInfraDataObj_gettersAndSetters_shouldRoundTrip() {
        ResumeAttachmentInfraDataObj obj = new ResumeAttachmentInfraDataObj();
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);
        obj.setId("attach-1");
        obj.setResumeId("resume-1");
        obj.setObjectKey("obj-key");
        obj.setFileName("简历.pdf");
        obj.setMimeType("application/pdf");
        obj.setSizeBytes(1024L);
        obj.setKind("IMAGE");
        obj.setPdfAttachmentId("pdf-1");
        obj.setArchived(Boolean.TRUE);
        obj.setArchivedAt(now);
        obj.setPurgeAt(now.plusDays(30));

        TestIo.input("id", obj.getId());
        TestIo.input("resumeId", obj.getResumeId());
        TestIo.input("fileName", obj.getFileName());
        TestIo.input("mimeType", obj.getMimeType());
        TestIo.input("sizeBytes", obj.getSizeBytes());
        TestIo.input("kind", obj.getKind());
        TestIo.input("archived", obj.getArchived());

        assertPojo(obj);
    }

    @Test
    void resumeAttachmentInfraDataObj_defaults_shouldBeNullAndZero() {
        ResumeAttachmentInfraDataObj obj = new ResumeAttachmentInfraDataObj();

        TestIo.input("sizeBytes", obj.getSizeBytes());

        assertPojoNull(obj);
    }

    private void assertPojo(ResumeAttachmentInfraDataObj obj) {
        org.junit.jupiter.api.Assertions.assertEquals("attach-1", obj.getId());
        org.junit.jupiter.api.Assertions.assertEquals("resume-1", obj.getResumeId());
        org.junit.jupiter.api.Assertions.assertEquals("obj-key", obj.getObjectKey());
        org.junit.jupiter.api.Assertions.assertEquals("简历.pdf", obj.getFileName());
        org.junit.jupiter.api.Assertions.assertEquals("application/pdf", obj.getMimeType());
        org.junit.jupiter.api.Assertions.assertEquals(1024L, obj.getSizeBytes());
        org.junit.jupiter.api.Assertions.assertEquals("IMAGE", obj.getKind());
        org.junit.jupiter.api.Assertions.assertEquals("pdf-1", obj.getPdfAttachmentId());
        org.junit.jupiter.api.Assertions.assertEquals(Boolean.TRUE, obj.getArchived());
    }

    private void assertPojoNull(ResumeAttachmentInfraDataObj obj) {
        org.junit.jupiter.api.Assertions.assertNull(obj.getId());
        org.junit.jupiter.api.Assertions.assertNull(obj.getResumeId());
        org.junit.jupiter.api.Assertions.assertNull(obj.getObjectKey());
        org.junit.jupiter.api.Assertions.assertNull(obj.getFileName());
        org.junit.jupiter.api.Assertions.assertNull(obj.getMimeType());
        org.junit.jupiter.api.Assertions.assertEquals(0L, obj.getSizeBytes());
        org.junit.jupiter.api.Assertions.assertNull(obj.getKind());
        org.junit.jupiter.api.Assertions.assertNull(obj.getPdfAttachmentId());
        org.junit.jupiter.api.Assertions.assertNull(obj.getArchived());
        org.junit.jupiter.api.Assertions.assertNull(obj.getArchivedAt());
        org.junit.jupiter.api.Assertions.assertNull(obj.getPurgeAt());
    }

}
