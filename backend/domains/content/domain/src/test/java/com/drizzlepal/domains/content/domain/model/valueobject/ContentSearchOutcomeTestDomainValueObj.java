package com.drizzlepal.domains.content.domain.model.valueobject;

import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ContentSearchOutcomeTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructWithEmptyHighlights() {
        ContentSearchOutcomeDomainValueObj outcome = new ContentSearchOutcomeDomainValueObj(
                List.of("content-1", "content-2"), 2L);
        TestIo.input("contentIds", 2);
        TestIo.output("total", outcome.getTotal());
        TestIo.output("highlights", outcome.getHighlights());
        assertEquals(List.of("content-1", "content-2"), outcome.getContentIds());
        assertEquals(2L, outcome.getTotal());
        assertTrue(outcome.getHighlights().isEmpty());
    }

    @Test
    void shouldConstructWithHighlights() {
        ContentSearchHighlightDomainValueObj hl = new ContentSearchHighlightDomainValueObj("标题高亮", null, null, null);
        Map<String, ContentSearchHighlightDomainValueObj> highlights = Map.of("content-1", hl);
        ContentSearchOutcomeDomainValueObj outcome = new ContentSearchOutcomeDomainValueObj(List.of("content-1"),
                1L, highlights);
        TestIo.input("contentIds", 1);
        TestIo.output("total", outcome.getTotal());
        assertEquals(1L, outcome.getTotal());
        assertEquals(hl, outcome.getHighlights().get("content-1"));
    }

}
