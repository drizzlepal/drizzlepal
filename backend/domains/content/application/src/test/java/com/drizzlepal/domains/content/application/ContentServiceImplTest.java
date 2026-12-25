package com.drizzlepal.domains.content.application;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.content.application.dto.CreateContentAppDto;
import com.drizzlepal.domains.content.application.dto.UpdateContentAppDto;
import com.drizzlepal.domains.content.application.port.AnonymousReadGuardAppPort;
import com.drizzlepal.domains.content.application.service.ContentAppService;
import com.drizzlepal.domains.content.application.service.ContentAppServiceImpl;
import com.drizzlepal.domains.content.domain.exception.ContentBodyNotAllowedExceptionDomainException;
import com.drizzlepal.domains.content.domain.exception.ContentNotPublishedExceptionDomainException;
import com.drizzlepal.domains.content.domain.exception.ContentTagNotFoundExceptionDomainException;
import com.drizzlepal.domains.content.domain.model.aggregate.ContentDomainAggregate;
import com.drizzlepal.domains.content.domain.model.enums.ContentAttachmentKindDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentSortDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatusDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentAttachmentDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIdDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentRevisionDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentShareDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.content.domain.port.ContentAuthorPortDomainPort;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIndexEntryDomainValueObj;
import com.drizzlepal.domains.content.domain.port.ContentIndexPortDomainPort;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchCriteriaDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchHighlightDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchOutcomeDomainValueObj;
import com.drizzlepal.domains.content.domain.port.ContentObjectStoragePortDomainPort;
import com.drizzlepal.domains.content.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.content.domain.port.TextExtractionPortDomainPort;
import com.drizzlepal.domains.content.domain.repository.ContentAttachmentRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRevisionRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentShareRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class ContentServiceImplTest {

    private InMemoryContentRepository contentRepository;

    private InMemoryContentRevisionRepository revisionRepository;

    private InMemoryContentAttachmentRepository attachmentRepository;

    private InMemoryContentShareRepository shareRepository;

    private InMemoryObjectStoragePort objectStoragePort;

    private StubContentIndexPort contentIndexPort;

    private ContentAppService service;

    @BeforeEach
    void setUp() {
        contentRepository = new InMemoryContentRepository();
        revisionRepository = new InMemoryContentRevisionRepository();
        attachmentRepository = new InMemoryContentAttachmentRepository();
        shareRepository = new InMemoryContentShareRepository();
        objectStoragePort = new InMemoryObjectStoragePort();
        contentIndexPort = new StubContentIndexPort();

        Map<String, TagInfoDomainValueObj> tagStore = new HashMap<>();
        tagStore.put("tag-1", new TagInfoDomainValueObj("tag-1", "工作", List.of("cat-1"), "#ff0000", "工作类标签"));
        tagStore.put("tag-2", new TagInfoDomainValueObj("tag-2", "知识", List.of("cat-2"), "#00ff00", "知识类标签"));
        TagQueryPortDomainPort tagQueryPort = new TagQueryPortDomainPort() {
            @Override
            public List<TagInfoDomainValueObj> findByIds(List<String> ids) {
                return ids.stream().map(tagStore::get).filter(Objects::nonNull).toList();
            }

            @Override
            public List<TagCategoryNodeDomainValueObj> findTagTree() {
                return List.of(new TagCategoryNodeDomainValueObj("cat-1", "工作类别", null, 1, null, List.of(),
                        List.of(tagStore.get("tag-1"))));
            }
        };

        service = new ContentAppServiceImpl(contentRepository, revisionRepository, attachmentRepository,
                shareRepository, tagQueryPort, objectStoragePort, contentIndexPort,
                mock(TextExtractionPortDomainPort.class), mock(AnonymousReadGuardAppPort.class),
                mock(ContentAuthorPortDomainPort.class), mock(DomainLogger.class));
    }

    @Test
    void create_shouldCreateContentAndInitialRevision() {
        var result = service.create(new CreateContentAppDto(ContentTypeDomainEnum.ARTICLE, "内容标题", "摘要", "MARKDOWN",
                "正文内容", VisibilityDomainEnum.PUBLIC, null, List.of("tag-1", "tag-2")), "user-1");

        TestIo.input("ownerId", "user-1");
        TestIo.output("title", result.getTitle());
        TestIo.output("revisionCount", revisionRepository.findByContentId(result.getId()).size());
        assertEquals("user-1", result.getOwnerId());
        assertEquals("内容标题", result.getTitle());
        assertEquals(2, result.getTags().size());
        assertEquals(1, revisionRepository.findByContentId(result.getId()).size());
    }

    @Test
    void create_shouldRejectMissingTag() {
        TestIo.input("tagId", "missing-tag");
        TestIo.output("exception", ContentTagNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ContentTagNotFoundExceptionDomainException.class,
                () -> service.create(new CreateContentAppDto(ContentTypeDomainEnum.NOTE, "标题", null, "MARKDOWN", "正文",
                        VisibilityDomainEnum.PRIVATE, null, List.of("missing-tag")), "user-1"));
    }

    @Test
    void create_shouldRejectBodyOnMultimedia() {
        TestIo.input("type", "MULTIMEDIA");
        TestIo.output("exception", ContentBodyNotAllowedExceptionDomainException.class.getSimpleName());
        assertThrows(ContentBodyNotAllowedExceptionDomainException.class,
                () -> service.create(new CreateContentAppDto(ContentTypeDomainEnum.MULTIMEDIA, "图标", "附件容器", "MARKDOWN",
                        "不该有正文", VisibilityDomainEnum.PRIVATE, null, List.of()), "user-1"));
    }

    @Test
    void create_shouldRejectBodyFormatOutsideAllowedSet() {
        TestIo.input("bodyFormat", "BBCode");
        TestIo.output("exception", ContentBodyNotAllowedExceptionDomainException.class.getSimpleName());
        assertThrows(ContentBodyNotAllowedExceptionDomainException.class,
                () -> service.create(new CreateContentAppDto(ContentTypeDomainEnum.NOTE, "标题", "摘要", "BBCode", "正文",
                        VisibilityDomainEnum.PRIVATE, null, List.of()), "user-1"));
    }

    @Test
    void create_shouldRejectMissingBodyOnNote() {
        TestIo.input("type", "NOTE");
        TestIo.output("exception", ContentBodyNotAllowedExceptionDomainException.class.getSimpleName());
        assertThrows(ContentBodyNotAllowedExceptionDomainException.class,
                () -> service.create(new CreateContentAppDto(ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", null,
                        VisibilityDomainEnum.PRIVATE, null, List.of()), "user-1"));
    }

    @Test
    void create_multimedia_shouldPersistNullBodyFormat() {
        var result = service.create(new CreateContentAppDto(ContentTypeDomainEnum.MULTIMEDIA, "图标", "附件容器", null, null,
                VisibilityDomainEnum.PRIVATE, null, List.of()), "user-1");

        TestIo.input("type", "MULTIMEDIA");
        TestIo.output("bodyFormat", String.valueOf(result.getBodyFormat()));
        assertEquals(null, result.getBodyFormat());
    }

    @Test
    void update_shouldSnapshotAndModifyOwnedContent() {
        ContentDomainAggregate saved = contentRepository.save(
                content("content-1", "user-1", "旧标题", ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE));
        revisionRepository.append(new ContentRevisionDomainValueObj("rev-1", saved.getId().getValue(), 1,
                saved.getTitle(), saved.getSummary(), saved.getBody(), "初始创建", "user-1", LocalDateTime.now()));

        var result = service.update(new UpdateContentAppDto("content-1", ContentTypeDomainEnum.DOCUMENT, "新标题", "新摘要",
                "MARKDOWN", "新正文", VisibilityDomainEnum.PUBLIC, null, List.of("tag-1"), "更新内容"), "user-1");

        TestIo.input("contentId", "content-1");
        TestIo.output("title", result.getTitle());
        TestIo.output("status", result.getStatus());
        TestIo.output("revisionCount", revisionRepository.findByContentId("content-1").size());
        assertEquals("新标题", result.getTitle());
        assertEquals("DRAFT", result.getStatus());
        assertEquals(2, revisionRepository.findByContentId("content-1").size());
    }

    @Test
    void addAttachment_shouldUploadAndReturnAttachmentResult() {
        contentRepository.save(
                content("content-1", "user-1", "附件内容", ContentStatusDomainEnum.PUBLISHED, VisibilityDomainEnum.PUBLIC));

        var result = service.addAttachment("content-1", "user-1", "demo.pdf", "application/pdf", 6,
                new ByteArrayInputStream("binary".getBytes()));

        TestIo.input("fileName", "demo.pdf");
        TestIo.output("kind", result.getKind());
        TestIo.output("url", result.getUrl());
        assertEquals("DOCUMENT", result.getKind());
        assertTrue(result.getUrl().contains("content/content-1/"));
        assertEquals(1, attachmentRepository.findByContentId("content-1").size());
    }

    @Test
    void search_shouldFallbackToPageWhenIndexFails() {
        contentRepository.save(
                content("content-1", "user-1", "搜索标题", ContentStatusDomainEnum.PUBLISHED, VisibilityDomainEnum.PUBLIC));
        contentIndexPort.throwOnSearch = true;

        var result = service.search(1, 20, "搜索", null, null, "user-1");

        TestIo.input("keyword", "搜索");
        TestIo.output("recordCount", result.getRecords().size());
        assertEquals(1, result.getRecords().size());
        assertEquals("搜索标题", result.getRecords().get(0).getTitle());
    }

    @Test
    void search_shouldReturnHighlightFromIndex() {
        contentRepository.save(
                content("content-1", "user-1", "搜索标题", ContentStatusDomainEnum.PUBLISHED, VisibilityDomainEnum.PUBLIC));
        contentIndexPort.searchOutcome = new ContentSearchOutcomeDomainValueObj(List.of("content-1"), 1, Map.of(
                "content-1", new ContentSearchHighlightDomainValueObj("<em>搜索</em>标题", null, "正文片段<em>搜索</em>", null)));

        var result = service.search(1, 20, "搜索", null, null, "user-1");

        TestIo.input("keyword", "搜索");
        TestIo.output("highlightTitle", result.getRecords().get(0).getHighlight().getTitle());
        assertEquals(1, result.getRecords().size());
        assertEquals("<em>搜索</em>标题", result.getRecords().get(0).getHighlight().getTitle());
        assertEquals("正文片段<em>搜索</em>", result.getRecords().get(0).getHighlight().getBody());
    }

    @Test
    void createShare_shouldRejectUnpublishedContent() {
        contentRepository.save(
                content("content-1", "user-1", "未发布", ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE));

        TestIo.input("contentId", "content-1");
        TestIo.output("exception", ContentNotPublishedExceptionDomainException.class.getSimpleName());
        assertThrows(ContentNotPublishedExceptionDomainException.class,
                () -> service.createShare("content-1", "user-1"));
    }

    @Test
    void getTagTree_shouldReturnTreeWithTags() {
        var tree = service.getTagTree();

        TestIo.input("port", "stub");
        TestIo.output("rootCount", tree.size());
        TestIo.output("tagName", tree.get(0).getTags().get(0).getName());
        assertEquals(1, tree.size());
        assertEquals("cat-1", tree.get(0).getId());
        assertEquals("工作", tree.get(0).getTags().get(0).getName());
    }

    private ContentDomainAggregate content(String id, String ownerId, String title, ContentStatusDomainEnum status,
            VisibilityDomainEnum visibility) {
        return new ContentDomainAggregate(new ContentIdDomainValueObj(id), ownerId, ContentTypeDomainEnum.NOTE, title,
                "摘要", "MARKDOWN", "正文", status, visibility, null, List.of("tag-1"));
    }

    private static class InMemoryContentRepository implements ContentRepositoryDomainRepository {

        private final Map<String, ContentDomainAggregate> store = new HashMap<>();

        @Override
        public ContentDomainAggregate save(ContentDomainAggregate content) {
            LocalDateTime now = LocalDateTime.now();
            if (content.getCreatedAt() == null) {
                content.setCreatedAt(now);
            }
            content.setUpdatedAt(now);
            store.put(content.getId().getValue(), content);
            return content;
        }

        @Override
        public ContentDomainAggregate saveWithCreateDedupe(ContentDomainAggregate content,
                LocalDateTime duplicateSince) {
            if (content.getContentHash() != null) {
                Optional<ContentDomainAggregate> duplicate = store.values().stream()
                        .filter(it -> content.getOwnerId().equals(it.getOwnerId())
                                && content.getContentHash().equals(it.getContentHash())
                                && it.getCreatedAt() != null && !it.getCreatedAt().isBefore(duplicateSince))
                        .findFirst();
                if (duplicate.isPresent()) {
                    return duplicate.get();
                }
            }
            return save(content);
        }

        @Override
        public Optional<ContentDomainAggregate> findById(ContentIdDomainValueObj id) {
            return Optional.ofNullable(store.get(id.getValue()));
        }

        @Override
        public Optional<ContentDomainAggregate> findByOwnerIdAndIdempotencyKey(String ownerId, String idempotencyKey) {
            if (idempotencyKey == null || idempotencyKey.isBlank()) {
                return Optional.empty();
            }
            return store.values().stream()
                    .filter(it -> ownerId.equals(it.getOwnerId()) && idempotencyKey.equals(it.getIdempotencyKey()))
                    .findFirst();
        }

        @Override
        public void deleteById(ContentIdDomainValueObj id) {
            store.remove(id.getValue());
        }

        public List<ContentDomainAggregate> all() {
            return new ArrayList<>(store.values());
        }

        @Override
        public List<ContentDomainAggregate> findByIds(List<ContentIdDomainValueObj> ids) {
            return ids.stream().map(id -> store.get(id.getValue())).filter(Objects::nonNull).toList();
        }

        @Override
        public PageResult<ContentDomainAggregate> findPage(int page, int size, String keyword, String type,
                List<String> tagIds, String ownerId) {
            List<ContentDomainAggregate> filtered = store.values().stream()
                    .filter(it -> keyword == null || it.getTitle().contains(keyword))
                    .filter(it -> type == null || it.getType().name().equals(type))
                    .filter(it -> tagIds == null || tagIds.isEmpty()
                            || it.getTagIds().stream().anyMatch(tagIds::contains))
                    .filter(it -> ownerId == null || it.getOwnerId().equals(ownerId)).toList();
            int from = Math.min((page - 1) * size, filtered.size());
            int to = Math.min(from + size, filtered.size());
            return new PageResult<>(filtered.subList(from, to), filtered.size(), page, size);
        }

        @Override
        public List<ContentDomainAggregate> findByTitleLike(String keyword) {
            return store.values().stream().filter(it -> it.getTitle().contains(keyword)).toList();
        }

        @Override
        public PageResult<ContentDomainAggregate> findPublicPage(int page, int size, String keyword, String type,
                List<String> tagIds, ContentSortDomainEnum sort, String readerId) {
            List<ContentDomainAggregate> filtered = store.values().stream()
                    .filter(it -> it.getVisibility() == VisibilityDomainEnum.PUBLIC)
                    .filter(it -> it.getStatus() == ContentStatusDomainEnum.PUBLISHED)
                    .filter(it -> keyword == null || it.getTitle().contains(keyword))
                    .filter(it -> type == null || it.getType().name().equals(type)).filter(it -> tagIds == null
                            || tagIds.isEmpty() || it.getTagIds().stream().anyMatch(tagIds::contains))
                    .toList();
            int from = Math.min((page - 1) * size, filtered.size());
            int to = Math.min(from + size, filtered.size());
            return new PageResult<>(filtered.subList(from, to), filtered.size(), page, size);
        }

        @Override
        public void increaseHeatScore(ContentIdDomainValueObj id) {
            ContentDomainAggregate content = store.get(id.getValue());
            if (content != null) {
                int heatScore = content.getHeatScore() == null ? 0 : content.getHeatScore();
                content.setHeatScore(heatScore + 1);
            }
        }

        @Override
        public void increaseUserRead(ContentIdDomainValueObj id, String userId) {
            // 登录用户阅览计数由基础设施 UPSERT 落库，内存桩无需实现
        }
    }

    private static class InMemoryContentRevisionRepository implements ContentRevisionRepositoryDomainRepository {

        private final List<ContentRevisionDomainValueObj> store = new ArrayList<>();

        @Override
        public int nextRevNo(String contentId) {
            return findByContentId(contentId).stream().map(ContentRevisionDomainValueObj::getRevNo)
                    .max(Integer::compareTo).orElseGet(() -> 0) + 1;
        }

        @Override
        public void append(ContentRevisionDomainValueObj revision) {
            store.add(revision);
        }

        @Override
        public List<ContentRevisionDomainValueObj> findByContentId(String contentId) {
            return store.stream().filter(it -> it.getContentId().equals(contentId)).toList();
        }

        @Override
        public ContentRevisionDomainValueObj findByIdAndRevNo(String contentId, int revNo) {
            return store.stream().filter(it -> it.getContentId().equals(contentId) && it.getRevNo() == revNo)
                    .findFirst().orElseGet(() -> null);
        }
    }

    private static class InMemoryContentAttachmentRepository implements ContentAttachmentRepositoryDomainRepository {

        private final Map<String, ContentAttachmentDomainValueObj> store = new HashMap<>();

        @Override
        public ContentAttachmentDomainValueObj save(ContentAttachmentDomainValueObj attachment) {
            store.put(attachment.getId(), attachment);
            return attachment;
        }

        @Override
        public Optional<ContentAttachmentDomainValueObj> findById(String id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<ContentAttachmentDomainValueObj> findByContentId(String contentId) {
            return store.values().stream().filter(it -> it.getContentId().equals(contentId)).toList();
        }

        @Override
        public void deleteById(String id) {
            store.remove(id);
        }

        @Override
        public PageResult<ContentAttachmentDomainValueObj> findPage(int page, int size, String keyword, String kind,
                Boolean archived, List<String> contentIds, String sortBy, boolean asc) {
            List<ContentAttachmentDomainValueObj> records = store.values().stream()
                    .filter(it -> keyword == null || keyword.isBlank()
                            || it.getFileName().toLowerCase().contains(keyword.toLowerCase())
                            || (contentIds != null && contentIds.contains(it.getContentId())))
                    .filter(it -> kind == null || it.getKind().name().equals(kind))
                    .filter(it -> archived == null
                            || Boolean.valueOf(archived).equals(Boolean.TRUE.equals(it.getArchived())))
                    .sorted((a, b) -> {
                        if ("sizeBytes".equals(sortBy)) {
                            return asc
                                    ? Long.compare(a.getSizeBytes(), b.getSizeBytes())
                                    : Long.compare(b.getSizeBytes(), a.getSizeBytes());
                        }
                        return asc
                                ? a.getCreatedAt().compareTo(b.getCreatedAt())
                                : b.getCreatedAt().compareTo(a.getCreatedAt());
                    }).toList();
            int total = records.size();
            int from = Math.min(Math.max((page - 1) * size, 0), total);
            int to = Math.min(Math.max(from + size, from), total);
            return new PageResult<>(records.subList(from, to), total, page, size);
        }

        @Override
        public void archiveById(String id, LocalDateTime archivedAt, LocalDateTime purgeAt) {
            ContentAttachmentDomainValueObj origin = store.get(id);
            if (origin == null) {
                return;
            }
            store.put(id,
                    new ContentAttachmentDomainValueObj(origin.getId(), origin.getContentId(), origin.getObjectKey(),
                            origin.getFileName(), origin.getMimeType(), origin.getSizeBytes(), origin.getKind(),
                            origin.getWidth(), origin.getHeight(), origin.getExtractedText(), origin.getCreatedAt(),
                            Boolean.TRUE, archivedAt, purgeAt));
        }

        @Override
        public void restoreById(String id) {
            ContentAttachmentDomainValueObj origin = store.get(id);
            if (origin == null) {
                return;
            }
            store.put(id,
                    new ContentAttachmentDomainValueObj(origin.getId(), origin.getContentId(), origin.getObjectKey(),
                            origin.getFileName(), origin.getMimeType(), origin.getSizeBytes(), origin.getKind(),
                            origin.getWidth(), origin.getHeight(), origin.getExtractedText(), origin.getCreatedAt(),
                            Boolean.FALSE, null, null));
        }

        @Override
        public List<ContentAttachmentDomainValueObj> findAll() {
            return List.copyOf(store.values());
        }

        @Override
        public List<ContentAttachmentDomainValueObj> findPurgeDue(LocalDateTime before) {
            return store.values().stream().filter(it -> Boolean.TRUE.equals(it.getArchived()) && it.getPurgeAt() != null
                    && !it.getPurgeAt().isAfter(before)).toList();
        }

        @Override
        public List<ContentAttachmentDomainValueObj> findArchived() {
            return store.values().stream().filter(it -> Boolean.TRUE.equals(it.getArchived())).toList();
        }
    }

    private static class InMemoryContentShareRepository implements ContentShareRepositoryDomainRepository {

        private final Map<String, ContentShareDomainValueObj> store = new HashMap<>();

        @Override
        public ContentShareDomainValueObj save(ContentShareDomainValueObj share) {
            store.put(share.getToken(), share);
            return share;
        }

        @Override
        public Optional<ContentShareDomainValueObj> findByToken(String token) {
            return Optional.ofNullable(store.get(token));
        }
    }

    private static class InMemoryObjectStoragePort implements ContentObjectStoragePortDomainPort {

        private final Map<String, byte[]> objects = new HashMap<>();

        @Override
        public void putObject(String objectKey, InputStream inputStream, long size, String contentType) {
            try {
                objects.put(objectKey, inputStream.readAllBytes());
            } catch (java.io.IOException e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public void deleteObject(String objectKey) {
            objects.remove(objectKey);
        }

        @Override
        public String presignedGetUrl(String objectKey) {
            return "https://storage.local/" + objectKey;
        }

        @Override
        public InputStream getObject(String objectKey) {
            // TODO Auto-generated method stub
            throw new UnsupportedOperationException("Unimplemented method 'getObject'");
        }

        @Override
        public String buildAttachmentProxyUrl(String contentId, String attachmentId) {
            return "/content/" + contentId + "/attachments/" + attachmentId + "/raw";
        }
    }

    private static class StubContentIndexPort implements ContentIndexPortDomainPort {

        private boolean throwOnSearch;

        private ContentSearchOutcomeDomainValueObj searchOutcome = new ContentSearchOutcomeDomainValueObj(List.of(), 0);

        @Override
        public void index(ContentIndexEntryDomainValueObj entry) {}

        @Override
        public void delete(String contentId) {}

        @Override
        public ContentSearchOutcomeDomainValueObj search(ContentSearchCriteriaDomainValueObj criteria) {
            if (throwOnSearch) {
                throw new RuntimeException("search unavailable");
            }
            return searchOutcome;
        }
    }

}
