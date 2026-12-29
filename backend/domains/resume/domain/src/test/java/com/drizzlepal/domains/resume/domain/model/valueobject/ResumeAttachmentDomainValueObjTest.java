package com.drizzlepal.domains.resume.domain.model.valueobject;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeAttachmentKindDomainEnum;

import static org.junit.jupiter.api.Assertions.*;

/** {@link ResumeAttachmentDomainValueObj} 单元测试。 */
class ResumeAttachmentDomainValueObjTest {

    @Test
    void shouldConstructAndReturnAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 29, 10, 0);
        ResumeAttachmentDomainValueObj att = new ResumeAttachmentDomainValueObj("att-1", "resume-1",
                "resumes/resume-1/att-1.pdf", "简历.pdf", "application/pdf", 1024L,
                ResumeAttachmentKindDomainEnum.DOCUMENT, null, createdAt, false, null, null);

        TestIo.input("id", "att-1");
        TestIo.output("id", att.getId());
        TestIo.output("resumeId", att.getResumeId());
        TestIo.output("objectKey", att.getObjectKey());
        TestIo.output("fileName", att.getFileName());
        TestIo.output("mimeType", att.getMimeType());
        TestIo.output("sizeBytes", att.getSizeBytes());
        TestIo.output("kind", att.getKind().getCode());
        TestIo.output("pdfAttachmentId", att.getPdfAttachmentId());
        TestIo.output("createdAt", att.getCreatedAt());
        TestIo.output("archived", att.getArchived());
        TestIo.output("archivedAt", att.getArchivedAt());
        TestIo.output("purgeAt", att.getPurgeAt());

        assertEquals("att-1", att.getId());
        assertEquals("resume-1", att.getResumeId());
        assertEquals("resumes/resume-1/att-1.pdf", att.getObjectKey());
        assertEquals("简历.pdf", att.getFileName());
        assertEquals("application/pdf", att.getMimeType());
        assertEquals(1024L, att.getSizeBytes());
        assertEquals(ResumeAttachmentKindDomainEnum.DOCUMENT, att.getKind());
        assertNull(att.getPdfAttachmentId());
        assertEquals(createdAt, att.getCreatedAt());
        assertFalse(att.getArchived());
        assertNull(att.getArchivedAt());
        assertNull(att.getPurgeAt());
    }

    @Test
    void shouldKeepArchivedAndPdfLinkMetadata() {
        LocalDateTime archivedAt = LocalDateTime.of(2026, 12, 29, 9, 0);
        ResumeAttachmentDomainValueObj att = new ResumeAttachmentDomainValueObj("att-2", "resume-1",
                "resumes/resume-1/att-2.docx", "简历.docx", "application/msword", 2048L,
                ResumeAttachmentKindDomainEnum.DOCUMENT, "att-1", archivedAt.minusDays(1), true,
                archivedAt, archivedAt.plusDays(30));

        TestIo.input("id", "att-2");
        TestIo.output("pdfAttachmentId", att.getPdfAttachmentId());
        TestIo.output("archived", att.getArchived());
        TestIo.output("archivedAt", att.getArchivedAt());
        TestIo.output("purgeAt", att.getPurgeAt());

        assertTrue(att.getArchived());
        assertEquals("att-1", att.getPdfAttachmentId());
        assertEquals(archivedAt, att.getArchivedAt());
        assertEquals(archivedAt.plusDays(30), att.getPurgeAt());
    }

}
