package com.drizzlepal.domains.content.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.content.domain.model.enums.ContentAttachmentKindDomainEnum;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ContentAttachmentDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        ContentAttachmentDomainValueObj att = new ContentAttachmentDomainValueObj(
                "att-1", "content-1", "obj/key.jpg", "图片.jpg", "image/jpeg", 1024,
                ContentAttachmentKindDomainEnum.IMAGE, 800, 600, "提取的文字", LocalDateTime.of(2026, 1, 1, 0, 0),
                false, null, null);
        TestIo.input("id", "att-1");
        TestIo.output("kind", att.getKind().name());
        TestIo.output("sizeBytes", att.getSizeBytes());
        assertEquals("att-1", att.getId());
        assertEquals("content-1", att.getContentId());
        assertEquals("obj/key.jpg", att.getObjectKey());
        assertEquals("图片.jpg", att.getFileName());
        assertEquals("image/jpeg", att.getMimeType());
        assertEquals(1024, att.getSizeBytes());
        assertEquals(ContentAttachmentKindDomainEnum.IMAGE, att.getKind());
        assertEquals(800, att.getWidth());
        assertEquals(600, att.getHeight());
        assertEquals("提取的文字", att.getExtractedText());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), att.getCreatedAt());
        assertFalse(att.getArchived());
        assertNull(att.getArchivedAt());
        assertNull(att.getPurgeAt());
    }

    @Test
    void shouldSupportArchivedAndNonImageKind() {
        ContentAttachmentDomainValueObj att = new ContentAttachmentDomainValueObj(
                "att-2", "content-1", "obj/doc.pdf", "文档.pdf", "application/pdf", 2048,
                ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null, LocalDateTime.of(2026, 1, 2, 0, 0),
                true, LocalDateTime.of(2026, 1, 3, 0, 0), LocalDateTime.of(2026, 2, 2, 0, 0));
        TestIo.input("kind", "DOCUMENT");
        TestIo.output("archived", att.getArchived());
        assertNull(att.getWidth());
        assertNull(att.getHeight());
        assertTrue(att.getArchived());
        assertNotNull(att.getArchivedAt());
        assertNotNull(att.getPurgeAt());
    }

}
