package com.drizzlepal.domains.content.domain.model.enums;

import java.util.List;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ContentTypeTestDomainEnum implements DomainEnum {

    @Test
    void shouldHaveFourTypesAndCapabilities() {
        ContentTypeDomainEnum[] values = ContentTypeDomainEnum.values();
        TestIo.input("enum", ContentTypeDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(4, values.length);
        assertEquals(ContentTypeDomainEnum.NOTE, ContentTypeDomainEnum.valueOf("NOTE"));
        assertEquals(ContentTypeDomainEnum.ARTICLE, ContentTypeDomainEnum.valueOf("ARTICLE"));
        assertEquals(ContentTypeDomainEnum.DOCUMENT, ContentTypeDomainEnum.valueOf("DOCUMENT"));
        assertEquals(ContentTypeDomainEnum.MULTIMEDIA, ContentTypeDomainEnum.valueOf("MULTIMEDIA"));
    }

    @Test
    void shouldExposeBodyCapabilityPerType() {
        TestIo.input("type", "NOTE");
        TestIo.output("allowsBody", ContentTypeDomainEnum.NOTE.allowsBody());
        TestIo.output("requiresBody", ContentTypeDomainEnum.NOTE.requiresBody());
        TestIo.output("defaultFormat", ContentTypeDomainEnum.NOTE.getDefaultBodyFormat());
        assertTrue(ContentTypeDomainEnum.NOTE.allowsBody());
        assertTrue(ContentTypeDomainEnum.NOTE.requiresBody());
        assertEquals(List.of("MARKDOWN", "HTML", "PLAIN_TEXT"), ContentTypeDomainEnum.NOTE.getAllowedBodyFormats());
        assertEquals("MARKDOWN", ContentTypeDomainEnum.NOTE.getDefaultBodyFormat());

        TestIo.input("type", "MULTIMEDIA");
        TestIo.output("allowsBody", ContentTypeDomainEnum.MULTIMEDIA.allowsBody());
        TestIo.output("defaultFormat", ContentTypeDomainEnum.MULTIMEDIA.getDefaultBodyFormat());
        assertFalse(ContentTypeDomainEnum.MULTIMEDIA.allowsBody());
        assertFalse(ContentTypeDomainEnum.MULTIMEDIA.requiresBody());
        assertTrue(ContentTypeDomainEnum.MULTIMEDIA.getAllowedBodyFormats().isEmpty());
        assertNull(ContentTypeDomainEnum.MULTIMEDIA.getDefaultBodyFormat());
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> ContentTypeDomainEnum.valueOf("INVALID"));
    }

}
