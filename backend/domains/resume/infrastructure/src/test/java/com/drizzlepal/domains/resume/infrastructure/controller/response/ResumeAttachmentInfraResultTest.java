package com.drizzlepal.domains.resume.infrastructure.controller.response;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** 简历附件出参单测：覆盖两个构造函数与全部 getter。 */
class ResumeAttachmentInfraResultTest {

    @Test
    void constructor_withCreatedAt_shouldExposeAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 8, 12, 10, 0);

        TestIo.input("id", "attach-1");
        ResumeAttachmentInfraResult result = new ResumeAttachmentInfraResult("attach-1", "resume-1", "简历.pdf",
                "application/pdf", 1024L, "IMAGE", createdAt);
        TestIo.output("id", result.getId());
        TestIo.output("sizeBytes", result.getSizeBytes());

        assertEquals("attach-1", result.getId());
        assertEquals("resume-1", result.getResumeId());
        assertEquals("简历.pdf", result.getFileName());
        assertEquals("application/pdf", result.getMimeType());
        assertEquals(1024L, result.getSizeBytes());
        assertEquals("IMAGE", result.getKind());
        assertEquals(createdAt, result.getCreatedAt());
        assertNull(result.getUrl());
    }

    @Test
    void constructor_withUrl_shouldZeroSizeAndNullCreatedAt() {
        TestIo.input("url", "https://example.com/attach-1");
        ResumeAttachmentInfraResult result = new ResumeAttachmentInfraResult("attach-2", "resume-2", "a.pdf",
                "application/pdf", 0L, "IMAGE", "https://example.com/attach-1");
        TestIo.output("url", result.getUrl());

        assertEquals("attach-2", result.getId());
        assertEquals(0L, result.getSizeBytes());
        assertNull(result.getCreatedAt());
        assertEquals("https://example.com/attach-1", result.getUrl());
    }

}
