package com.drizzlepal.domains.resume.application.service;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.port.ObjectStoragePortDomainPort;
import com.drizzlepal.domains.resume.application.dto.ResumeAttachmentAppDto;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeAttachmentDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeAttachmentRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.SkillRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** 简历附件上传类型识别单测：覆盖各 MIME 分支与无扩展名文件。 */
class ResumeAppServiceImplAttachmentTest {

    private ResumeAttachmentRepositoryDomainRepository attachmentRepository;

    private ResumeAppService service;

    @BeforeEach
    void setUp() {
        ResumeRepositoryDomainRepository resumeRepository = mock(ResumeRepositoryDomainRepository.class);
        ResumeDomainAggregate resume = new ResumeDomainAggregate(new ResumeIdDomainValueObj("r1"), "user-1", "简历",
                "Java", null, null, null, List.of(), List.of());
        when(resumeRepository.findById(any(ResumeIdDomainValueObj.class))).thenReturn(Optional.of(resume));

        attachmentRepository = mock(ResumeAttachmentRepositoryDomainRepository.class);
        when(attachmentRepository.save(any(ResumeAttachmentDomainValueObj.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service = new ResumeAppServiceImpl(resumeRepository, mock(SkillRepositoryDomainRepository.class),
                mock(ProjectExperienceRepositoryDomainRepository.class),
                mock(ResumeTemplateRepositoryDomainRepository.class), attachmentRepository,
                mock(ObjectStoragePortDomainPort.class), mock(DomainLogger.class));
    }

    private ResumeAttachmentAppDto upload(String fileName, String contentType) {
        return service.uploadAttachment("r1", "user-1", fileName, contentType, 3L,
                new ByteArrayInputStream("abc".getBytes()));
    }

    @Test
    void uploadAttachment_shouldResolveImageAndKeepExtension() {
        ResumeAttachmentAppDto result = upload("avatar.png", "image/png");

        TestIo.input("contentType", "image/png");
        TestIo.output("kind", result.getKind());
        assertEquals("IMAGE", result.getKind());
        assertEquals("avatar.png", result.getFileName());
    }

    @Test
    void uploadAttachment_shouldResolveVideoWithExtensionlessName() {
        ResumeAttachmentAppDto result = upload("clip", "video/mp4");

        TestIo.input("contentType", "video/mp4");
        TestIo.output("kind", result.getKind());
        assertEquals("VIDEO", result.getKind());
        assertEquals("clip", result.getFileName());
    }

    @Test
    void uploadAttachment_shouldResolveAudio() {
        ResumeAttachmentAppDto result = upload("voice.mp3", "audio/mpeg");

        TestIo.input("contentType", "audio/mpeg");
        TestIo.output("kind", result.getKind());
        assertEquals("AUDIO", result.getKind());
    }

    @Test
    void uploadAttachment_shouldResolveOtherWhenContentTypeNull() {
        ResumeAttachmentAppDto result = upload("file", null);

        TestIo.input("contentType", "null");
        TestIo.output("kind", result.getKind());
        assertEquals("OTHER", result.getKind());
    }

    @Test
    void uploadAttachment_shouldResolveOtherForUnknownContentType() {
        ResumeAttachmentAppDto result = upload("notes.txt", "text/plain");

        TestIo.input("contentType", "text/plain");
        TestIo.output("kind", result.getKind());
        assertEquals("OTHER", result.getKind());
    }

}
