package com.drizzlepal.domains.content.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ContentSearchHighlightDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        ContentSearchHighlightDomainValueObj hl = new ContentSearchHighlightDomainValueObj("标题高亮", "摘要高亮",
                "正文高亮", "附件高亮");
        TestIo.input("title", "标题高亮");
        TestIo.output("body", hl.getBody());
        assertEquals("标题高亮", hl.getTitle());
        assertEquals("摘要高亮", hl.getSummary());
        assertEquals("正文高亮", hl.getBody());
        assertEquals("附件高亮", hl.getAttachmentText());
    }

    @Test
    void shouldSupportNullFields() {
        ContentSearchHighlightDomainValueObj hl = new ContentSearchHighlightDomainValueObj(null, null, null, null);
        TestIo.input("title", (Object) null);
        TestIo.output("body", hl.getBody());
        assertNull(hl.getTitle());
        assertNull(hl.getSummary());
        assertNull(hl.getBody());
        assertNull(hl.getAttachmentText());
    }

}
