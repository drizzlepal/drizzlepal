package com.drizzlepal.domains.content.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.elasticsearch.client.RestClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.content.domain.model.valueobject.ContentIndexEntryDomainValueObj;
import com.drizzlepal.domains.content.domain.port.ContentIndexPortDomainPort;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchCriteriaDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchHighlightDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchOutcomeDomainValueObj;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;

/** 内容全文索引端口 Elasticsearch 实现。 */
@Component
public class ContentIndexInfraPort implements ContentIndexPortDomainPort, InfrastructurePort {

    /** Elasticsearch 客户端。 */
    private final ElasticsearchClient elasticsearchClient;

    /** 索引名称。 */
    private final String index;

    /** 构造内容全文索引端口 Elasticsearch 实现。 */
    public ContentIndexInfraPort(@Value("${drizzlepal.content.search.host}") String host,
            @Value("${drizzlepal.content.search.port}") int port,
            @Value("${drizzlepal.content.search.index}") String index) {
        this.index = index;
        this.elasticsearchClient = createClient(host, port);
    }

    @Override
    public void index(ContentIndexEntryDomainValueObj entry) {
        try {
            IndexRequest<ContentIndexEntryDomainValueObj> request = IndexRequest
                    .of(builder -> builder.index(index).id(entry.getContentId()).document(entry));
            elasticsearchClient.index(request);
        } catch (Exception e) {
            throw new RuntimeException("内容索引写入失败 contentId=" + entry.getContentId(), e);
        }
    }

    @Override
    public void delete(String contentId) {
        try {
            elasticsearchClient.delete(builder -> builder.index(index).id(contentId));
        } catch (Exception e) {
            throw new RuntimeException("内容索引删除失败 contentId=" + contentId, e);
        }
    }

    @Override
    public ContentSearchOutcomeDomainValueObj search(ContentSearchCriteriaDomainValueObj criteria) {
        try {
            String keyword = criteria.getKeyword() == null ? "" : criteria.getKeyword();
            SearchResponse<Map> response = elasticsearchClient
                    .search(builder -> builder.index(index).from((criteria.getPage() - 1) * criteria.getSize())
                            .size(criteria.getSize()).query(query -> query.bool(bool -> {
                                bool.must(must -> must.multiMatch(match -> match
                                        .fields("title^3", "summary^2", "body^1", "attachmentText^1").query(keyword)));
                                if (criteria.isPublicOnly()) {
                                    // 匿名公开检索：仅 PUBLISHED + PUBLIC，不做归属过滤
                                    bool.filter(filter -> filter
                                            .term(term -> term.field("visibility.keyword").value("PUBLIC")));
                                } else if (criteria.getOwnerId() != null && !criteria.getOwnerId().isBlank()) {
                                    bool.filter(filter -> filter
                                            .term(term -> term.field("ownerId.keyword").value(criteria.getOwnerId())));
                                }
                                if (criteria.getType() != null && !criteria.getType().isBlank()) {
                                    bool.filter(filter -> filter
                                            .term(term -> term.field("type.keyword").value(criteria.getType())));
                                }
                                bool.filter(
                                        filter -> filter.term(term -> term.field("status.keyword").value("PUBLISHED")));
                                return bool;
                            }))
                            .highlight(highlight -> highlight.preTags("<em>").postTags("</em>")
                                    .fields("title", field -> field.numberOfFragments(0))
                                    .fields("summary", field -> field.numberOfFragments(0))
                                    .fields("body", field -> field.fragmentSize(120).numberOfFragments(1))
                                    .fields("attachmentText", field -> field.fragmentSize(120).numberOfFragments(1))),
                            Map.class);
            List<String> contentIds = response.hits().hits().stream().map(Hit::id).toList();
            Map<String, ContentSearchHighlightDomainValueObj> highlights = response.hits().hits().stream()
                    .filter(hit -> hit.highlight() != null && !hit.highlight().isEmpty())
                    .collect(java.util.stream.Collectors.toMap(Hit::id,
                            hit -> new ContentSearchHighlightDomainValueObj(firstFragment(hit.highlight(), "title"),
                                    firstFragment(hit.highlight(), "summary"), firstFragment(hit.highlight(), "body"),
                                    firstFragment(hit.highlight(), "attachmentText"))));
            long total = response.hits().total() == null ? 0 : response.hits().total().value();
            return new ContentSearchOutcomeDomainValueObj(contentIds, total, highlights);
        } catch (Exception e) {
            throw new RuntimeException("内容全文检索失败 keyword=" + criteria.getKeyword(), e);
        }
    }

    private ElasticsearchClient createClient(String host, int port) {
        RestClient restClient = RestClient.builder(new org.apache.http.HttpHost(host, port, "http")).build();
        ElasticsearchTransport transport = new RestClientTransport(restClient, new JacksonJsonpMapper());
        return new ElasticsearchClient(transport);
    }

    private String firstFragment(Map<String, List<String>> highlight, String field) {
        return highlight.getOrDefault(field, List.of()).stream().filter(Objects::nonNull).findFirst()
                .orElseGet(() -> null);
    }

}
