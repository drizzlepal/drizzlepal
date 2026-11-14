package com.drizzlepal.domains.content.infrastructure.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.junit.jupiter.api.Test;
import org.mockito.invocation.InvocationOnMock;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIndexEntryDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchCriteriaDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchHighlightDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchOutcomeDomainValueObj;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ShardStatistics;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch.core.search.HitsMetadata;
import co.elastic.clients.elasticsearch.core.search.TotalHits;
import co.elastic.clients.elasticsearch.core.search.TotalHitsRelation;
import co.elastic.clients.util.ObjectBuilder;

/**
 * {@link ContentIndexInfraPort} 单元测试：Mockito 替换 ElasticsearchClient，覆盖索引写入/删除/检索与异常包装。
 */
class ContentIndexInfraPortTest {

    private static final String INDEX = "content-index";

    @Test
    void index_shouldDelegateToClient() throws Exception {
        ElasticsearchClient client = mock(ElasticsearchClient.class);
        ContentIndexInfraPort port = newPort(client);

        TestIo.input("contentId", "c-1");
        port.index(entry("c-1"));

        TestIo.output("indexed", true);
        verify(client).index(any(IndexRequest.class));
    }

    @Test
    void index_whenClientThrows_shouldWrapException() throws Exception {
        ElasticsearchClient client = mock(ElasticsearchClient.class);
        when(client.index(any(IndexRequest.class))).thenThrow(new RuntimeException("es down"));
        ContentIndexInfraPort port = newPort(client);

        TestIo.input("contentId", "c-1");
        RuntimeException ex = assertThrows(RuntimeException.class, () -> port.index(entry("c-1")));

        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("内容索引写入失败"));
        assertTrue(ex.getMessage().contains("c-1"));
    }

    @Test
    void delete_shouldDelegateToClient() throws Exception {
        ElasticsearchClient client = mock(ElasticsearchClient.class);
        ContentIndexInfraPort port = newPort(client);

        TestIo.input("contentId", "c-1");
        port.delete("c-1");

        TestIo.output("deleted", true);
        verify(client).delete(any(Function.class));
    }

    @Test
    void delete_whenClientThrows_shouldWrapException() throws Exception {
        ElasticsearchClient client = mock(ElasticsearchClient.class);
        when(client.delete(any(Function.class))).thenThrow(new RuntimeException("es down"));
        ContentIndexInfraPort port = newPort(client);

        TestIo.input("contentId", "c-1");
        RuntimeException ex = assertThrows(RuntimeException.class, () -> port.delete("c-1"));

        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("内容索引删除失败"));
    }

    @Test
    void search_publicOnlyWithType_shouldReturnHitsAndHighlights() throws Exception {
        ElasticsearchClient client = mock(ElasticsearchClient.class);
        Hit<Map> hitWithHighlight = Hit.of(h -> h.index(INDEX).id("c-1")
                .highlight(Map.of("title", Arrays.asList(null, "标题"))));
        Hit<Map> hitWithoutHighlight = Hit.of(h -> h.index(INDEX).id("c-2"));
        Hit<Map> hitWithEmptyHighlight = Hit.of(h -> h.index(INDEX).id("c-3").highlight(Map.of()));
        TotalHits total = TotalHits.of(t -> t.value(5L).relation(TotalHitsRelation.Eq));
        HitsMetadata<Map> hits = HitsMetadata.of(h -> h.total(total)
                .hits(List.of(hitWithHighlight, hitWithoutHighlight, hitWithEmptyHighlight)));
        stubSearch(client, response(hits));
        ContentIndexInfraPort port = newPort(client);

        TestIo.input("keyword", "关键词");
        TestIo.input("publicOnly", true);
        ContentSearchOutcomeDomainValueObj outcome = port
                .search(new ContentSearchCriteriaDomainValueObj("关键词", null, "NOTE", 1, 10, true));

        TestIo.output("contentIds", outcome.getContentIds());
        TestIo.output("total", outcome.getTotal());
        assertEquals(List.of("c-1", "c-2", "c-3"), outcome.getContentIds());
        assertEquals(5L, outcome.getTotal());
        assertEquals(1, outcome.getHighlights().size());
        ContentSearchHighlightDomainValueObj highlight = outcome.getHighlights().get("c-1");
        assertEquals("标题", highlight.getTitle());
    }

    @Test
    void search_ownerFilterWithoutTotal_shouldReturnZeroTotal() throws Exception {
        ElasticsearchClient client = mock(ElasticsearchClient.class);
        Hit<Map> hit = Hit.of(h -> h.index(INDEX).id("c-9"));
        HitsMetadata<Map> hits = HitsMetadata.of(h -> h.hits(List.of(hit)));
        stubSearch(client, response(hits));
        ContentIndexInfraPort port = newPort(client);

        TestIo.input("keyword", "null");
        TestIo.input("ownerId", "user-1");
        ContentSearchOutcomeDomainValueObj outcome = port
                .search(new ContentSearchCriteriaDomainValueObj(null, "user-1", null, 2, 5, false));

        TestIo.output("total", outcome.getTotal());
        TestIo.output("contentIds", outcome.getContentIds());
        assertEquals(0L, outcome.getTotal());
        assertEquals(List.of("c-9"), outcome.getContentIds());
        assertTrue(outcome.getHighlights().isEmpty());
    }

    @Test
    void search_blankOwnerAndType_shouldStillQuery() throws Exception {
        ElasticsearchClient client = mock(ElasticsearchClient.class);
        HitsMetadata<Map> hits = HitsMetadata.of(h -> h.hits(List.of()));
        stubSearch(client, response(hits));
        ContentIndexInfraPort port = newPort(client);

        TestIo.input("ownerId", " ");
        TestIo.input("type", "  ");
        ContentSearchOutcomeDomainValueObj outcome = port
                .search(new ContentSearchCriteriaDomainValueObj("kw", " ", "  ", 1, 10, false));

        TestIo.output("total", outcome.getTotal());
        TestIo.output("contentIds", outcome.getContentIds());
        assertEquals(0L, outcome.getTotal());
        assertTrue(outcome.getContentIds().isEmpty());
    }

    @Test
    void search_whenClientThrows_shouldWrapException() throws Exception {
        ElasticsearchClient client = mock(ElasticsearchClient.class);
        when(client.search(any(Function.class), eq(Map.class))).thenThrow(new RuntimeException("es down"));
        ContentIndexInfraPort port = newPort(client);

        TestIo.input("keyword", "kw");
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> port.search(new ContentSearchCriteriaDomainValueObj("kw", "user-1", null, 1, 10, false)));

        TestIo.output("message", ex.getMessage());
        assertTrue(ex.getMessage().contains("内容全文检索失败"));
    }

    private static void stubSearch(ElasticsearchClient client, SearchResponse<Map> response) throws Exception {
        when(client.search(any(Function.class), eq(Map.class))).thenAnswer(invocation -> {
            executeSearchLambda(invocation);
            return response;
        });
    }

    @SuppressWarnings("unchecked")
    private static void executeSearchLambda(InvocationOnMock invocation) {
        Function<SearchRequest.Builder, ObjectBuilder<SearchRequest>> fn = invocation.getArgument(0);
        fn.apply(new SearchRequest.Builder());
    }

    private static SearchResponse<Map> response(HitsMetadata<Map> hits) {
        ShardStatistics shards = ShardStatistics.of(s -> s.total(1).successful(1).failed(0));
        return SearchResponse.of(r -> r.took(1L).timedOut(false).shards(shards).hits(hits));
    }

    private static ContentIndexEntryDomainValueObj entry(String contentId) {
        return new ContentIndexEntryDomainValueObj(contentId, "user-1", "NOTE", "标题", "摘要", "正文", "附件文本",
                "PUBLISHED", "PUBLIC", 1L);
    }

    private static ContentIndexInfraPort newPort(ElasticsearchClient client) throws Exception {
        ContentIndexInfraPort port = new ContentIndexInfraPort("localhost", 9200, INDEX);
        Field field = ContentIndexInfraPort.class.getDeclaredField("elasticsearchClient");
        field.setAccessible(true);
        field.set(port, client);
        return port;
    }
}
