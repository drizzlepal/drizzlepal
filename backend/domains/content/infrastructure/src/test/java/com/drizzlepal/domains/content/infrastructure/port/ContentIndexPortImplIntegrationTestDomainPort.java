package com.drizzlepal.domains.content.infrastructure.port;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIndexEntryDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchCriteriaDomainValueObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentIndexPortImplIntegrationTestDomainPort {

    @Test
    void shouldIndexSearchAndDeleteDocument() throws Exception {
        String host = requiredEnv("ELASTICSEARCH_HOST");
        int port = Integer.parseInt(requiredEnv("ELASTICSEARCH_PORT"));
        String index = requiredEnv("ELASTICSEARCH_CONTENT_INDEX") + "-it-"
                + UUID.randomUUID().toString().substring(0, 8);
        ContentIndexInfraPort portImpl = new ContentIndexInfraPort(host, port, index);
        ContentIndexEntryDomainValueObj entry = new ContentIndexEntryDomainValueObj("content-es-1", "user-1", "ARTICLE",
                "ES 测试标题", "ES 摘要", "ES 正文", null, "PUBLISHED", "PUBLIC", System.currentTimeMillis());

        portImpl.index(entry);
        waitUntilSearchCount(portImpl, 1);
        var found = portImpl.search(new ContentSearchCriteriaDomainValueObj("测试标题", "user-1", "ARTICLE", 1, 10));
        portImpl.delete("content-es-1");
        waitUntilSearchCount(portImpl, 0);
        var deleted = portImpl.search(new ContentSearchCriteriaDomainValueObj("测试标题", "user-1", "ARTICLE", 1, 10));

        TestIo.input("index", index);
        TestIo.output("foundCount", found.getContentIds().size());
        TestIo.output("highlightTitle", found.getHighlights().get("content-es-1").getTitle());
        TestIo.output("deletedCount", deleted.getContentIds().size());
        assertEquals(1, found.getContentIds().size());
        assertEquals("content-es-1", found.getContentIds().get(0));
        assertEquals("ES <em>测试标题</em>", found.getHighlights().get("content-es-1").getTitle());
        assertEquals(0, deleted.getContentIds().size());
    }

    private void waitUntilSearchCount(ContentIndexInfraPort portImpl, int expected) throws Exception {
        for (int i = 0; i < 20; i++) {
            int actual = portImpl.search(new ContentSearchCriteriaDomainValueObj("测试标题", "user-1", "ARTICLE", 1, 10))
                    .getContentIds().size();
            if (actual == expected) {
                return;
            }
            Thread.sleep(250L);
        }
        int actual = portImpl.search(new ContentSearchCriteriaDomainValueObj("测试标题", "user-1", "ARTICLE", 1, 10))
                .getContentIds().size();
        assertTrue(actual == expected, "expected search count=" + expected + ", actual=" + actual);
    }

    private String requiredEnv(String key) {
        String value = System.getenv(key);
        org.junit.jupiter.api.Assumptions.assumeTrue(value != null && !value.isBlank(), "Missing env: " + key);
        return value;
    }

}
