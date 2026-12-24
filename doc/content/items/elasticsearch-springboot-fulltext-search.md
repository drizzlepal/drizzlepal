# Elasticsearch 实战：用 Spring Boot 实现内容全文检索

> 归档自 `drizzlepal-tech-blog` | 标签：Elasticsearch、Spring Boot、全文检索

内容管理、站内搜索这类需求落到工程上就是一件事：MySQL 存事实数据，Elasticsearch 负责搜，Spring Boot 在中间提供接口。本文按「选型 → 连接 → 索引设计 → 文档同步 → 搜索实现 → 分词调优 → 排障」把整条链路走通，代码基于 Spring Boot 3.x 与 Elasticsearch 8.x。

## 一、整体链路与客户端选型

先看全貌：MySQL 是事实来源，ES 是可以随时重建的检索副本，Boot 只做两件事，写入侧把数据送进 ES，读取侧把 DSL 组织成搜索接口。

![全文检索整体链路：MySQL 同步到 ES，Boot 提供搜索接口](assets/esb-01-architecture.drawio.svg)

客户端有三个候选。Spring Boot 3.x 时代的选择很明确：

| 方式 | 定位 | 结论 |
|------|------|------|
| Spring Data Elasticsearch | Repository 抽象，注解定义 mapping | 简单 CRUD 与少量查询用它，代码最少 |
| elasticsearch-java 官方客户端 | 面向 8.x 的新客户端，lambda 构建 DSL | 复杂查询、聚合、高亮用它 |
| RestHighLevelClient | 7.15 起废弃，8.0 移除 | 新项目不再考虑 |

两者不冲突：Boot 3 自动装配的 `ElasticsearchClient` 底层就是官方客户端，`spring-boot-starter-data-elasticsearch` 引入后可以直接注入使用。版本对齐只有一条：客户端大版本跟着服务端走，8.x 服务端配 8.x 客户端。

![三种接入方式对比与并存关系](assets/esb-02-access-paths.drawio.svg)

## 二、依赖与连接配置

一个 starter 就够：

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-elasticsearch</artifactId>
</dependency>
```

连接配置走 Boot 的自动装配：

```yaml
spring:
  elasticsearch:
    uris: https://127.0.0.1:9200
    username: elastic
    password: ${ES_PASSWORD}
    connection-timeout: 5s
    socket-timeout: 30s
```

ES 8.x 默认开启安全，连接要带账号与 HTTPS 证书。本地开发用 `elasticsearch-reset-password` 拿密码，自签证书要么加进信任库，要么测试环境直接关掉 `xpack.security.enabled`。

## 三、索引 mapping 设计

内容检索场景的字段设计，核心是三类分工：`text` 走全文，`keyword` 走过滤聚合，`date` 走排序。`title` 与 `content` 用 IK 分词，写入用 `ik_max_word`、查询用 `ik_smart`（原因见第六节）。

```java
@Document(indexName = "contents")
public class ContentDoc {

    @Id
    private String id;

    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String title;

    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String content;

    @Field(type = FieldType.Keyword)
    private List<String> tags;

    @Field(type = FieldType.Keyword)
    private String status;

    @Field(type = FieldType.Keyword)
    private String author;

    /** ISO-8601 文本，如 2026-12-25T10:00:00Z */
    @Field(type = FieldType.Date)
    private String createdAt;
}
```

线上索引建议用代码显式创建，并关掉动态 mapping，防止脏数据把字段类型带偏：

```java
if (!client.indices().exists(e -> e.index("contents")).value()) {
    client.indices().create(c -> c
            .index("contents")
            .mappings(m -> m
                    .dynamic("false")
                    .properties("title", p -> p.text(t -> t
                            .analyzer("ik_max_word").searchAnalyzer("ik_smart")))
                    .properties("content", p -> p.text(t -> t
                            .analyzer("ik_max_word").searchAnalyzer("ik_smart")))
                    .properties("tags", p -> p.keyword(k -> k))
                    .properties("status", p -> p.keyword(k -> k))
                    .properties("author", p -> p.keyword(k -> k))
                    .properties("createdAt", p -> p.date(d -> d))));
}
```

IK 是插件，先装再建索引，版本必须和 ES 一致：

```bash
./bin/elasticsearch-plugin install \
  https://get.infini.cloud/elasticsearch/analysis-ik/8.14.3
```

![contents 索引的字段类型与分词器设计](assets/esb-03-mapping-fields.drawio.svg)

## 四、文档同步：MySQL 到 ES

同步方案三选一，先把结论放前面：新项目优先 CDC，存量项目用双写加补偿也能跑。

| 方案 | 做法 | 特点 |
|------|------|------|
| 双写 | 业务代码写完 MySQL 后再写 ES | 实现最快，一致性靠补偿兜底 |
| MQ 异步 | 事务提交后发消息，消费者写 ES | 解耦削峰，多一跳链路 |
| CDC | Canal / Flink CDC 订阅 binlog 写 ES | 不侵入业务，可重放，推荐 |

![三种同步方案对比与推荐](assets/esb-04-sync-strategies.drawio.svg)

双写最容易踩的坑是事务：MySQL 还没提交就同步 ES，一旦回滚两边就脏了。正确姿势是事务提交后再投递：

```java
@Transactional
public void create(Content content) {
    contentMapper.insert(content);
    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override
        public void afterCommit() {
            try {
                syncToEs(content);
            } catch (Exception e) {
                // 失败落补偿表，定时任务扫描重投
                syncRetryMapper.insert(SyncRetry.of("contents", content.getId()));
            }
        }
    });
}
```

存量初始化走 bulk 批量，别一条一条 index：

```java
BulkRequest.Builder br = new BulkRequest.Builder();
for (ContentDoc doc : batch) {
    br.operations(op -> op.index(idx -> idx
            .index("contents")
            .id(doc.getId())
            .document(doc)));
}
client.bulk(br.build());
```

无论哪种方案，保住一条底线：MySQL 是准的，ES 随时可以全量重建。这样同步链路出问题只是短暂的数据延迟，不存在不可恢复的损失。

## 五、搜索接口实现

简单查询交给 Repository，注解里写原生 DSL：

```java
public interface ContentRepository extends ElasticsearchRepository<ContentDoc, String> {

    @Query("""
            {
              "bool": {
                "must": [
                  { "multi_match": { "query": "?0", "fields": ["title^3", "content"] } }
                ],
                "filter": [
                  { "term": { "status": "PUBLISHED" } }
                ]
              }
            }
            """)
    Page<ContentDoc> searchPublished(String keyword, Pageable pageable);
}
```

`multi_match` 同时查多个字段，`title^3` 表示标题命中的权重是正文的 3 倍；`status` 这种精确条件放 `filter`，不算分、可缓存。要高亮和聚合时 Repository 力不从心，直接注入 `ElasticsearchClient`：

```java
@Service
public class ContentSearchService {

    private final ElasticsearchClient client;

    public ContentSearchService(ElasticsearchClient client) {
        this.client = client;
    }

    public SearchPage<ContentHit> search(String keyword, int page, int size) throws IOException {
        SearchResponse<ContentDoc> resp = client.search(s -> s
                .index("contents")
                .query(q -> q.bool(b -> b
                        .must(m -> m.multiMatch(mm -> mm
                                .query(keyword)
                                .fields("title^3", "content")))
                        .filter(f -> f.term(t -> t
                                .field("status").value("PUBLISHED")))))
                .highlight(h -> h
                        .fields("title", f -> f.preTags("<em>").postTags("</em>"))
                        .fields("content", f -> f.preTags("<em>").postTags("</em>")
                                .fragmentSize(120).numberOfFragments(2)))
                .from((page - 1) * size)
                .size(size)
                .aggregations("tag_stats", a -> a.terms(t -> t.field("tags").size(20))),
                ContentDoc.class);

        List<ContentHit> hits = new ArrayList<>();
        for (Hit<ContentDoc> hit : resp.hits().hits()) {
            ContentDoc doc = hit.source();
            List<String> titleHl = hit.highlight().get("title");
            List<String> contentHl = hit.highlight().get("content");
            hits.add(new ContentHit(
                    doc.getId(),
                    titleHl == null || titleHl.isEmpty() ? doc.getTitle() : titleHl.get(0),
                    contentHl == null || contentHl.isEmpty()
                            ? summaryOf(doc.getContent()) : contentHl.get(0),
                    doc.getTags()));
        }

        List<TagCount> tags = resp.aggregations().get("tag_stats")
                .sterms().buckets().array().stream()
                .map(b -> new TagCount(b.key().stringValue(), b.docCount()))
                .toList();

        long total = resp.hits().total() == null ? 0 : resp.hits().total().value();
        return new SearchPage(hits, total, page, size, tags);
    }
}
```

一次请求完成四件事：检索与打分、关键词高亮、分页、标签聚合统计。返回 DTO 里用高亮片段替换原文，前端拿到就能直接渲染。

![一次搜索请求的组装流程：分词、bool、高亮、分页、聚合](assets/esb-05-search-request.drawio.svg)

分页注意上一篇文章的结论：`from + size` 只适合浅翻页，超过默认 10000 的深度翻页要换 `search_after` 加 Point in Time，别硬调 `max_result_window`。

## 六、IK 分词组合与调优

`ik_max_word` 切得最细，`ik_smart` 只保留语义最完整的组合。全文检索的标准搭配是写入用 `ik_max_word`、查询用 `ik_smart`：写入端多建词条保证召回，查询端少切词条避免碎片噪声，两边各取所长。

![ik_max_word 与 ik_smart 的分词差异和搭配方式](assets/esb-06-analyzer-combo.drawio.svg)

不确定分词结果时，用 `_analyze` 直接看：

```bash
GET /contents/_analyze
{ "field": "title", "text": "中华人民共和国" }
```

调优三板斧：`boost` 调字段权重（标题命中优先于正文）；`minimum_should_match` 控制最低命中比例，抑制只命中一个碎词的弱相关结果；同义词走 `synonym` filter 挂在查询端分词器上，词库改动不用重建索引。

## 七、集成测试与排障

集成测试用 Testcontainers 起真实 ES，不依赖本地环境：

```java
@Testcontainers
@SpringBootTest
class ContentSearchServiceIntegrationTest {

    @Container
    static ElasticsearchContainer es = new ElasticsearchContainer(
            DockerImageName.parse("docker.elastic.co/elasticsearch/elasticsearch:8.14.3"))
            .withEnv("xpack.security.enabled", "false")
            .withEnv("ES_JAVA_OPTS", "-Xms512m -Xmx512m");

    @DynamicPropertySource
    static void esProps(DynamicPropertyRegistry registry) {
        registry.add("spring.elasticsearch.uris", () -> "http://" + es.getHttpHostAddress());
    }
}
```

测试容器里没有 IK 插件：简单断言用 `standard` 分词器即可；要测 IK 行为就基于官方镜像构建带插件的测试镜像。

![排查「搜不到」的决策顺序](assets/esb-07-troubleshoot.drawio.svg)

**写入了但搜不到。** 场景：单测里写入后立刻查询，返回空。分析：三处嫌疑，refresh 的 1 秒可见性窗口、dynamic 关闭后字段被拒写、写入与查询分词器不一致。解决思路：测试里写入后带 `?refresh=wait_for`；查写入返回确认没被 mapping 拒绝；用 `_analyze` 对比两边分词结果。

**想给已有索引加字段、改分词器，改不动。** 场景：线上索引把 `title` 用了 `standard`，中文搜不准。分析：mapping 的字段类型与分词器一旦确定不能原地修改，已写入的数据也不会按新分词器重切。解决思路：新建正确 mapping 的索引，`_reindex` 迁移数据，别名切换流量，确认无误后删旧索引。

**双写偶尔失败，两边数据对不上。** 场景：ES 写入超时后没重试，搜索结果比列表少。分析：双写没有事务保障，失败分支必须显式处理。解决思路：失败落补偿表由定时任务重投；低峰跑对账任务，按更新时间扫描差异补齐；预算允许直接上 CDC，链路重放就能追平。

**对 tags 排序或聚合报错。** 场景：按标签统计时提示 fielddata 相关错误或结果为空。分析：`tags` 建成了 `text`，分词后聚合的是碎片。解决思路：字段用 `keyword`；已经建错的用 `tags.keyword` 子字段临时救急，根治靠 reindex。

**高亮字段拿不到片段。** 场景：命中结果正常，`highlight()` 里却是 null。分析：高亮要求字段出现在查询条件里，只 filter 不参与命中的字段没有高亮可算。解决思路：确认 `multi_match` 的 fields 覆盖高亮字段；正文太长时调小 `fragment_size`、控制 `number_of_fragments`。

**老项目还在用 RestHighLevelClient。** 场景：升级到 ES 8.x 后编译报错，客户端类没了。分析：它在 7.15 废弃、8.0 移除，8.x 服务端只认新客户端。解决思路：切到 `elasticsearch-java`，查询改写为 lambda 风格的 `client.search(s -> s...)`；Spring Boot 3 下自动装配开箱即用。

## 八、小结

- 选型一句话：Boot 3 加 `spring-boot-starter-data-elasticsearch`，简单查询用 Repository，复杂查询直接注入 `ElasticsearchClient`。
- 索引设计先定分词器再建索引：`title`、`content` 用 `ik_max_word` 写、`ik_smart` 查，过滤聚合字段一律 `keyword`，动态 mapping 关掉。
- 同步方案新项目选 CDC，双写必须做到「事务提交后再投递 + 失败补偿表」。
- 搜索接口四件套一次做完：`multi_match` 打分、`filter` 过滤、highlight 高亮、terms 聚合。
- 排障顺序固定：写入在不在、`_analyze` 分词对不对、mapping 类型准不准、refresh 等没等。
- ES 的定位永远是检索副本，MySQL 事实数据在手，随时可以全量重建。
