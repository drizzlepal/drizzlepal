package com.drizzlepal.domains.content.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ContentAttachmentKindTestDomainEnum implements DomainEnum {

    @Test
    void shouldHaveFiveKinds() {
        ContentAttachmentKindDomainEnum[] values = ContentAttachmentKindDomainEnum.values();
        TestIo.input("enum", ContentAttachmentKindDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(5, values.length);
        assertEquals(ContentAttachmentKindDomainEnum.IMAGE, ContentAttachmentKindDomainEnum.valueOf("IMAGE"));
        assertEquals(ContentAttachmentKindDomainEnum.VIDEO, ContentAttachmentKindDomainEnum.valueOf("VIDEO"));
        assertEquals(ContentAttachmentKindDomainEnum.AUDIO, ContentAttachmentKindDomainEnum.valueOf("AUDIO"));
        assertEquals(ContentAttachmentKindDomainEnum.DOCUMENT, ContentAttachmentKindDomainEnum.valueOf("DOCUMENT"));
        assertEquals(ContentAttachmentKindDomainEnum.OTHER, ContentAttachmentKindDomainEnum.valueOf("OTHER"));
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> ContentAttachmentKindDomainEnum.valueOf("INVALID"));
    }

}
