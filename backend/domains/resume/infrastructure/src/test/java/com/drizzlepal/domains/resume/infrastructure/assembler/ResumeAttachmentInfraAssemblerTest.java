package com.drizzlepal.domains.resume.infrastructure.assembler;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeAttachmentKindDomainEnum;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeAttachmentDomainValueObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeAttachmentInfraDataObj;

/** 简历附件基础设施装配器单测：DO 与领域对象互转。 */
class ResumeAttachmentInfraAssemblerTest {

    @Test
    void toDataObj_shouldMapAllFields() {
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);
        ResumeAttachmentDomainValueObj domain = new ResumeAttachmentDomainValueObj("attach-1", "resume-1", "obj-key",
                "简历.pdf", "application/pdf", 1024L, ResumeAttachmentKindDomainEnum.IMAGE, "pdf-1", now, Boolean.TRUE,
                now, now.plusDays(30));

        TestIo.input("domain", domain);
        ResumeAttachmentInfraAssembler assembler = new ResumeAttachmentInfraAssembler();
        ResumeAttachmentInfraDataObj dataObj = assembler.toDataObj(domain);
        TestIo.output("kind", dataObj.getKind());

        org.junit.jupiter.api.Assertions.assertEquals("attach-1", dataObj.getId());
        org.junit.jupiter.api.Assertions.assertEquals("resume-1", dataObj.getResumeId());
        org.junit.jupiter.api.Assertions.assertEquals("obj-key", dataObj.getObjectKey());
        org.junit.jupiter.api.Assertions.assertEquals("简历.pdf", dataObj.getFileName());
        org.junit.jupiter.api.Assertions.assertEquals("application/pdf", dataObj.getMimeType());
        org.junit.jupiter.api.Assertions.assertEquals(1024L, dataObj.getSizeBytes());
        org.junit.jupiter.api.Assertions.assertEquals("IMAGE", dataObj.getKind());
        org.junit.jupiter.api.Assertions.assertEquals("pdf-1", dataObj.getPdfAttachmentId());
        org.junit.jupiter.api.Assertions.assertEquals(now, dataObj.getCreatedAt());
        org.junit.jupiter.api.Assertions.assertEquals(Boolean.TRUE, dataObj.getArchived());
    }

    @Test
    void toDomain_shouldMapAllFields() {
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);
        ResumeAttachmentInfraDataObj dataObj = new ResumeAttachmentInfraDataObj();
        dataObj.setId("attach-1");
        dataObj.setResumeId("resume-1");
        dataObj.setObjectKey("obj-key");
        dataObj.setFileName("简历.pdf");
        dataObj.setMimeType("application/pdf");
        dataObj.setSizeBytes(1024L);
        dataObj.setKind("IMAGE");
        dataObj.setPdfAttachmentId("pdf-1");
        dataObj.setCreatedAt(now);
        dataObj.setArchived(Boolean.TRUE);
        dataObj.setArchivedAt(now);
        dataObj.setPurgeAt(now.plusDays(30));

        TestIo.input("dataObj", dataObj);
        ResumeAttachmentInfraAssembler assembler = new ResumeAttachmentInfraAssembler();
        ResumeAttachmentDomainValueObj domain = assembler.toDomain(dataObj);
        TestIo.output("kind", domain.getKind().getCode());

        org.junit.jupiter.api.Assertions.assertEquals("attach-1", domain.getId());
        org.junit.jupiter.api.Assertions.assertEquals("resume-1", domain.getResumeId());
        org.junit.jupiter.api.Assertions.assertEquals("obj-key", domain.getObjectKey());
        org.junit.jupiter.api.Assertions.assertEquals("简历.pdf", domain.getFileName());
        org.junit.jupiter.api.Assertions.assertEquals("application/pdf", domain.getMimeType());
        org.junit.jupiter.api.Assertions.assertEquals(1024L, domain.getSizeBytes());
        org.junit.jupiter.api.Assertions.assertEquals(ResumeAttachmentKindDomainEnum.IMAGE, domain.getKind());
        org.junit.jupiter.api.Assertions.assertEquals("pdf-1", domain.getPdfAttachmentId());
        org.junit.jupiter.api.Assertions.assertEquals(now, domain.getCreatedAt());
        org.junit.jupiter.api.Assertions.assertEquals(Boolean.TRUE, domain.getArchived());
    }

}
