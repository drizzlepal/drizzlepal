package com.drizzlepal.domains.resume.domain.model.aggregate;

import java.util.List;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class KnowledgeEntryTestAggregate implements DomainAggregate {

    @Test
    void shouldApplyDefaultBodyFormatWhenBlank() {
        KnowledgeEntryDomainAggregate entry = new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj("kb-1"), "u1", "标题", "摘要", "正文", "   ", List.of("skill-1"));
        TestIo.input("id", "kb-1");
        TestIo.output("bodyFormat", entry.getBodyFormat());
        assertEquals("u1", entry.getOwnerId());
        assertEquals("标题", entry.getTitle());
        assertEquals("摘要", entry.getSummary());
        assertEquals("正文", entry.getBody());
        assertEquals("MARKDOWN", entry.getBodyFormat());
        assertEquals(List.of("skill-1"), entry.getSkillIds());
    }

    @Test
    void shouldRejectNullIdAndBlankOwnerIdAndTitle() {
        TestIo.input("id", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new KnowledgeEntryDomainAggregate(null, "u1", "标题", "摘要", "正文", "MARKDOWN", null));
        assertThrows(IllegalArgumentException.class,
                () -> new KnowledgeEntryDomainAggregate(new KnowledgeEntryIdDomainValueObj("kb-1"), "   ", "标题",
                        "摘要", "正文", "MARKDOWN", null));
        assertThrows(IllegalArgumentException.class,
                () -> new KnowledgeEntryDomainAggregate(new KnowledgeEntryIdDomainValueObj("kb-1"), "u1", "   ", "摘要",
                        "正文", "MARKDOWN", null));
    }

    @Test
    void shouldUpdateInfoAndReplaceSkillIds() {
        KnowledgeEntryDomainAggregate entry = new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj("kb-1"), "u1", "标题", "摘要", "正文", "MARKDOWN", List.of("skill-1"));
        entry.updateInfo("新标题", "新摘要", "新正文", "HTML");
        entry.replaceSkillIds(List.of("skill-2"));
        TestIo.input("title", "新标题");
        TestIo.output("bodyFormat", entry.getBodyFormat());
        TestIo.output("skillIds", entry.getSkillIds());
        assertEquals("新标题", entry.getTitle());
        assertEquals("新摘要", entry.getSummary());
        assertEquals("新正文", entry.getBody());
        assertEquals("HTML", entry.getBodyFormat());
        assertEquals(List.of("skill-2"), entry.getSkillIds());
    }

    @Test
    void shouldNormalizeNullSkillIdsToEmpty() {
        KnowledgeEntryDomainAggregate entry = new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj("kb-1"), "u1", "标题", "摘要", "正文", "MARKDOWN", null);
        TestIo.input("skillIds", null);
        TestIo.output("normalized", entry.getSkillIds());
        assertTrue(entry.getSkillIds().isEmpty());
    }

    @Test
    void shouldCallDirectSettersAndFilterBlankIds() {
        KnowledgeEntryDomainAggregate entry = new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj("kb-1"), "u1", "标题", "摘要", "正文", "MARKDOWN", null);
        entry.setSummary("新摘要");
        entry.setBody("新正文");
        entry.setBodyFormat("   ");
        entry.replaceSkillIds(List.of("s1", "  "));
        TestIo.input("summary", "新摘要");
        TestIo.output("bodyFormat", entry.getBodyFormat());
        TestIo.output("skillIds", entry.getSkillIds());
        assertEquals("新摘要", entry.getSummary());
        assertEquals("新正文", entry.getBody());
        assertEquals("MARKDOWN", entry.getBodyFormat());
        assertEquals(List.of("s1"), entry.getSkillIds());
    }

}
