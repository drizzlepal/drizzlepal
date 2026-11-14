package com.drizzlepal.domains.content.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ContentIndexEntryDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        ContentIndexEntryDomainValueObj entry = new ContentIndexEntryDomainValueObj(
                "content-1", "u1", "NOTE", "标题", "摘要", "正文", "附件文本", "PUBLISHED", "PUBLIC", 1700000000L);
        TestIo.input("contentId", "content-1");
        TestIo.output("title", entry.getTitle());
        TestIo.output("updatedAt", entry.getUpdatedAt());
        assertEquals("content-1", entry.getContentId());
        assertEquals("u1", entry.getOwnerId());
        assertEquals("NOTE", entry.getType());
        assertEquals("标题", entry.getTitle());
        assertEquals("摘要", entry.getSummary());
        assertEquals("正文", entry.getBody());
        assertEquals("附件文本", entry.getAttachmentText());
        assertEquals("PUBLISHED", entry.getStatus());
        assertEquals("PUBLIC", entry.getVisibility());
        assertEquals(1700000000L, entry.getUpdatedAt());
    }

}
