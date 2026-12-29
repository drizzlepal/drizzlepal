package com.drizzlepal.domains.resume.domain.model.enums;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import static org.junit.jupiter.api.Assertions.*;

/** {@link ResumeAttachmentKindDomainEnum} 单元测试。 */
class ResumeAttachmentKindDomainEnumTest implements DomainEnum {

    @Test
    void shouldHaveFiveKindsWithCodeAndDescription() {
        ResumeAttachmentKindDomainEnum[] values = ResumeAttachmentKindDomainEnum.values();
        TestIo.input("enum", ResumeAttachmentKindDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(5, values.length);
        assertEquals("IMAGE", ResumeAttachmentKindDomainEnum.IMAGE.getCode());
        assertEquals("图片", ResumeAttachmentKindDomainEnum.IMAGE.getDescription());
        assertEquals("DOCUMENT", ResumeAttachmentKindDomainEnum.DOCUMENT.getCode());
        assertEquals("文档", ResumeAttachmentKindDomainEnum.DOCUMENT.getDescription());
        assertEquals("VIDEO", ResumeAttachmentKindDomainEnum.VIDEO.getCode());
        assertEquals("视频", ResumeAttachmentKindDomainEnum.VIDEO.getDescription());
        assertEquals("AUDIO", ResumeAttachmentKindDomainEnum.AUDIO.getCode());
        assertEquals("音频", ResumeAttachmentKindDomainEnum.AUDIO.getDescription());
        assertEquals("OTHER", ResumeAttachmentKindDomainEnum.OTHER.getCode());
        assertEquals("其他", ResumeAttachmentKindDomainEnum.OTHER.getDescription());
        TestIo.output("allCodesAndDescriptions", true);
    }

    @Test
    void shouldResolveByValueOfAndRejectInvalid() {
        TestIo.input("value", "VIDEO");
        TestIo.output("resolved", ResumeAttachmentKindDomainEnum.valueOf("VIDEO").getCode());
        assertEquals(ResumeAttachmentKindDomainEnum.VIDEO, ResumeAttachmentKindDomainEnum.valueOf("VIDEO"));
        assertThrows(IllegalArgumentException.class, () -> ResumeAttachmentKindDomainEnum.valueOf("INVALID"));
        TestIo.output("invalidRejected", true);
    }

}
