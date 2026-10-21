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
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.content.application.authorization.ContentAuthorizationPort;
import com.drizzlepal.domains.content.application.command.CreateContentCommand;
import com.drizzlepal.domains.content.application.command.UpdateContentCommand;
import com.drizzlepal.domains.content.application.query.ContentQuery;
import com.drizzlepal.domains.content.domain.exception.ContentBodyNotAllowedException;
import com.drizzlepal.domains.content.domain.exception.ContentNotPublishedException;
import com.drizzlepal.domains.content.domain.exception.ContentTagNotFoundException;
import com.drizzlepal.domains.content.domain.model.aggregate.Content;
import com.drizzlepal.domains.content.domain.model.enums.ContentAttachmentKind;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatus;
import com.drizzlepal.domains.content.domain.model.enums.ContentType;
import com.drizzlepal.domains.content.domain.model.enums.Visibility;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentAttachment;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentId;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentRevision;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentShare;
import com.drizzlepal.domains.content.domain.model.valueobject.TagCategoryNode;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfo;
import com.drizzlepal.domains.content.domain.port.ContentAuthorPort;
import com.drizzlepal.domains.content.domain.port.ContentIndexEntry;
import com.drizzlepal.domains.content.domain.port.ContentIndexPort;
import com.drizzlepal.domains.content.domain.port.ContentSearchCriteria;
import com.drizzlepal.domains.content.domain.port.ContentSearchHighlight;
import com.drizzlepal.domains.content.domain.port.ContentSearchOutcome;
import com.drizzlepal.domains.content.domain.port.ObjectStoragePort;
import com.drizzlepal.domains.content.domain.port.TagQueryPort;
import com.drizzlepal.domains.content.domain.port.TextExtractionPort;
import com.drizzlepal.domains.content.domain.repository.ContentAttachmentRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRevisionRepository;
import com.drizzlepal.domains.content.domain.repository.ContentShareRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class ContentServiceImplTest {

    private InMemoryContentRepository contentRepository;

    private InMemoryContentRevisionRepository revisionRepository;

    private InMemoryContentAttachmentRepository attachmentRepository;

    private InMemoryContentShareRepository shareRepository;

    private InMemoryContentQuery contentQuery;

    private InMemoryObjectStoragePort objectStoragePort;

    private StubContentIndexPort contentIndexPort;

    private ContentService service;

    @BeforeEach
    void setUp() {
        contentRepository = new InMemoryContentRepository();
        revisionRepository = new InMemoryContentRevisionRepository();
        attachmentRepository = new InMemoryContentAttachmentRepository();
        shareRepository = new InMemoryContentShareRepository();
        contentQuery = new InMemoryContentQuery(contentRepository);
        objectStoragePort = new InMemoryObjectStoragePort();
        contentIndexPort = new StubContentIndexPort();

        Map<String, TagInfo> tagStore = new HashMap<>();
        tagStore.put("tag-1", new TagInfo("tag-1", "工作", List.of("cat-1"), "#ff0000", "工作类标签"));
        tagStore.put("tag-2", new TagInfo("tag-2", "知识", List.of("cat-2"), "#00ff00", "知识类标签"));
        TagQueryPort tagQueryPort = new TagQueryPort() {
            @Override
            public List<TagInfo> findByIds(List<String> ids) {
                return ids.stream().map(tagStore::get).filter(Objects::nonNull).toList();
            }

            @Override
            public List<TagCategoryNode> findTagTree() {
                return List.of(
                        new TagCategoryNode("cat-1", "工作类别", null, 1, null, List.of(), List.of(tagStore.get("tag-1"))));
            }
        };

        service = new ContentServiceImpl(contentRepository, revisionRepository, attachmentRepository, shareRepository,
                contentQuery, tagQueryPort, objectStoragePort, contentIndexPort, mock(TextExtractionPort.class),
                mock(ContentAuthorizationPort.class), mock(ContentAuthorPort.class), mock(DomainLogger.class));
    }

    @Test
    void create_shouldCreateContentAndInitialRevision() {
        var result = service.create(new CreateContentCommand(ContentType.ARTICLE, "内容标题", "摘要", "MARKDOWN", "正文内容",
                Visibility.PUBLIC, null, List.of("tag-1", "tag-2")), "user-1");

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
        TestIo.output("exception", ContentTagNotFoundException.class.getSimpleName());
        assertThrows(ContentTagNotFoundException.class, () -> service.create(new CreateContentCommand(ContentType.NOTE,
                "标题", null, "MARKDOWN", "正文", Visibility.PRIVATE, null, List.of("missing-tag")), "user-1"));
    }

    @Test
    void create_shouldRejectBodyOnMultimedia() {
        TestIo.input("type", "MULTIMEDIA");
        TestIo.output("exception", ContentBodyNotAllowedException.class.getSimpleName());
        assertThrows(ContentBodyNotAllowedException.class,
                () -> service.create(new CreateContentCommand(ContentType.MULTIMEDIA, "图标", "附件容器", "MARKDOWN",
                        "不该有正文", Visibility.PRIVATE, null, List.of()), "user-1"));
    }

    @Test
    void create_shouldRejectBodyFormatOutsideAllowedSet() {
        TestIo.input("bodyFormat", "BBCode");
        TestIo.output("exception", ContentBodyNotAllowedException.class.getSimpleName());
        assertThrows(ContentBodyNotAllowedException.class,
                () -> service.create(new CreateContentCommand(ContentType.NOTE, "标题", "摘要", "BBCode", "正文",
                        Visibility.PRIVATE, null, List.of()), "user-1"));
    }

    @Test
    void create_shouldRejectMissingBodyOnNote() {
        TestIo.input("type", "NOTE");
        TestIo.output("exception", ContentBodyNotAllowedException.class.getSimpleName());
        assertThrows(ContentBodyNotAllowedException.class,
                () -> service.create(new CreateContentCommand(ContentType.NOTE, "标题", "摘要", "MARKDOWN", null,
                        Visibility.PRIVATE, null, List.of()), "user-1"));
    }

    @Test
    void create_multimedia_shouldPersistNullBodyFormat() {
        var result = service.create(new CreateContentCommand(ContentType.MULTIMEDIA, "图标", "附件容器", null, null,
                Visibility.PRIVATE, null, List.of()), "user-1");

        TestIo.input("type", "MULTIMEDIA");
        TestIo.output("bodyFormat", String.valueOf(result.getBodyFormat()));
        assertEquals(null, result.getBodyFormat());
    }

    @Test
    void update_shouldSnapshotAndModifyOwnedContent() {
        Content saved = contentRepository
                .save(content("content-1", "user-1", "旧标题", ContentStatus.DRAFT, Visibility.PRIVATE));
        revisionRepository.append(new ContentRevision("rev-1", saved.getId().getValue(), 1, saved.getTitle(),
                saved.getSummary(), saved.getBody(), "初始创建", "user-1", LocalDateTime.now()));

        var result = service.update(new UpdateContentCommand("content-1", ContentType.DOCUMENT, "新标题", "新摘要",
                "MARKDOWN", "新正文", Visibility.PUBLIC, null, List.of("tag-1"), "更新内容"), "user-1");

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
        contentRepository.save(content("content-1", "user-1", "附件内容", ContentStatus.PUBLISHED, Visibility.PUBLIC));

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
        contentRepository.save(content("content-1", "user-1", "搜索标题", ContentStatus.PUBLISHED, Visibility.PUBLIC));
        contentIndexPort.throwOnSearch = true;

        var result = service.search(1, 20, "搜索", null, null, "user-1");

        TestIo.input("keyword", "搜索");
        TestIo.output("recordCount", result.getRecords().size());
        assertEquals(1, result.getRecords().size());
        assertEquals("搜索标题", result.getRecords().get(0).getTitle());
    }

    @Test
    void search_shouldReturnHighlightFromIndex() {
        contentRepository.save(content("content-1", "user-1", "搜索标题", ContentStatus.PUBLISHED, Visibility.PUBLIC));
        contentIndexPort.searchOutcome = new ContentSearchOutcome(List.of("content-1"), 1,
                Map.of("content-1", new ContentSearchHighlight("<em>搜索</em>标题", null, "正文片段<em>搜索</em>", null)));

        var result = service.search(1, 20, "搜索", null, null, "user-1");

        TestIo.input("keyword", "搜索");
        TestIo.output("highlightTitle", result.getRecords().get(0).getHighlight().getTitle());
        assertEquals(1, result.getRecords().size());
        assertEquals("<em>搜索</em>标题", result.getRecords().get(0).getHighlight().getTitle());
        assertEquals("正文片段<em>搜索</em>", result.getRecords().get(0).getHighlight().getBody());
    }

    @Test
    void createShare_shouldRejectUnpublishedContent() {
        contentRepository.save(content("content-1", "user-1", "未发布", ContentStatus.DRAFT, Visibility.PRIVATE));

        TestIo.input("contentId", "content-1");
        TestIo.output("exception", ContentNotPublishedException.class.getSimpleName());
        assertThrows(ContentNotPublishedException.class, () -> service.createShare("content-1", "user-1"));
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

    private Content content(String id, String ownerId, String title, ContentStatus status, Visibility visibility) {
        return new Content(new ContentId(id), ownerId, ContentType.NOTE, title, "摘要", "MARKDOWN", "正文", status,
                visibility, null, List.of("tag-1"));
    }

    private static class InMemoryContentRepository implements ContentRepository {

        private final Map<String, Content> store = new HashMap<>();

        @Override
        public Content save(Content content) {
            LocalDateTime now = LocalDateTime.now();
            if (content.getCreatedAt() == null) {
                content.setCreatedAt(now);
            }
            content.setUpdatedAt(now);
            store.put(content.getId().getValue(), content);
            return content;
        }

        @Override
        public Optional<Content> findById(ContentId id) {
            return Optional.ofNullable(store.get(id.getValue()));
        }

        @Override
        public void deleteById(ContentId id) {
            store.remove(id.getValue());
        }

        public List<Content> all() {
            return new ArrayList<>(store.values());
        }
    }

    private static class InMemoryContentRevisionRepository implements ContentRevisionRepository {

        private final List<ContentRevision> store = new ArrayList<>();

        @Override
        public int nextRevNo(String contentId) {
            return findByContentId(contentId).stream().map(ContentRevision::getRevNo).max(Integer::compareTo).orElse(0)
                    + 1;
        }

        @Override
        public void append(ContentRevision revision) {
            store.add(revision);
        }

        @Override
        public List<ContentRevision> findByContentId(String contentId) {
            return store.stream().filter(it -> it.getContentId().equals(contentId)).toList();
        }

        @Override
        public ContentRevision findByIdAndRevNo(String contentId, int revNo) {
            return store.stream().filter(it -> it.getContentId().equals(contentId) && it.getRevNo() == revNo)
                    .findFirst().orElse(null);
        }
    }

    private static class InMemoryContentAttachmentRepository implements ContentAttachmentRepository {

        private final Map<String, ContentAttachment> store = new HashMap<>();

        @Override
        public ContentAttachment save(ContentAttachment attachment) {
            store.put(attachment.getId(), attachment);
            return attachment;
        }

        @Override
        public Optional<ContentAttachment> findById(String id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<ContentAttachment> findByContentId(String contentId) {
            return store.values().stream().filter(it -> it.getContentId().equals(contentId)).toList();
        }

        @Override
        public void deleteById(String id) {
            store.remove(id);
        }

        @Override
        public PageResult<ContentAttachment> findPage(int page, int size, String keyword, String kind, Boolean archived,
                List<String> contentIds, String sortBy, boolean asc) {
            List<ContentAttachment> records = store.values().stream()
                    .filter(it -> keyword == null || keyword.isBlank() || it.getFileName().toLowerCase()
                            .contains(keyword.toLowerCase())
                            || (contentIds != null && contentIds.contains(it.getContentId())))
                    .filter(it -> kind == null || it.getKind().name().equals(kind))
                    .filter(it -> archived == null || Boolean.valueOf(archived).equals(Boolean.TRUE.equals(it.getArchived())))
                    .sorted((a, b) -> {
                        if ("sizeBytes".equals(sortBy)) {
                            return asc ? Long.compare(a.getSizeBytes(), b.getSizeBytes())
                                    : Long.compare(b.getSizeBytes(), a.getSizeBytes());
                        }
                        return asc ? a.getCreatedAt().compareTo(b.getCreatedAt())
                                : b.getCreatedAt().compareTo(a.getCreatedAt());
                    })
                    .toList();
            int total = records.size();
            int from = Math.min(Math.max((page - 1) * size, 0), total);
            int to = Math.min(Math.max(from + size, from), total);
            return new PageResult<>(records.subList(from, to), total, page, size);
        }

        @Override
        public void archiveById(String id, LocalDateTime archivedAt, LocalDateTime purgeAt) {
            ContentAttachment origin = store.get(id);
            if (origin == null) {
                return;
            }
            store.put(id, new ContentAttachment(origin.getId(), origin.getContentId(), origin.getObjectKey(),
                    origin.getFileName(), origin.getMimeType(), origin.getSizeBytes(), origin.getKind(),
                    origin.getWidth(), origin.getHeight(), origin.getExtractedText(), origin.getCreatedAt(),
                    Boolean.TRUE, archivedAt, purgeAt));
        }

        @Override
        public void restoreById(String id) {
            ContentAttachment origin = store.get(id);
            if (origin == null) {
                return;
            }
            store.put(id, new ContentAttachment(origin.getId(), origin.getContentId(), origin.getObjectKey(),
                    origin.getFileName(), origin.getMimeType(), origin.getSizeBytes(), origin.getKind(),
                    origin.getWidth(), origin.getHeight(), origin.getExtractedText(), origin.getCreatedAt(),
                    Boolean.FALSE, null, null));
        }

        @Override
        public List<ContentAttachment> findAll() {
            return List.copyOf(store.values());
        }

        @Override
        public List<ContentAttachment> findPurgeDue(LocalDateTime before) {
            return store.values().stream()
                    .filter(it -> Boolean.TRUE.equals(it.getArchived()) && it.getPurgeAt() != null
                            && !it.getPurgeAt().isAfter(before))
                    .toList();
        }

        @Override
        public List<ContentAttachment> findArchived() {
            return store.values().stream()
                    .filter(it -> Boolean.TRUE.equals(it.getArchived()))
                    .toList();
        }
    }

    private static class InMemoryContentShareRepository implements ContentShareRepository {

        private final Map<String, ContentShare> store = new HashMap<>();

        @Override
        public ContentShare save(ContentShare share) {
            store.put(share.getToken(), share);
            return share;
        }

        @Override
        public Optional<ContentShare> findByToken(String token) {
            return Optional.ofNullable(store.get(token));
        }
    }

    private static class InMemoryContentQuery implements ContentQuery {

        private final InMemoryContentRepository contentRepository;

        private InMemoryContentQuery(InMemoryContentRepository contentRepository) {
            this.contentRepository = contentRepository;
        }

        @Override
        public Content findById(ContentId id) {
            return contentRepository.findById(id).orElse(null);
        }

        @Override
        public List<Content> findByIds(List<ContentId> ids) {
            List<String> idValues = ids.stream().map(ContentId::getValue).toList();
            return contentRepository.all().stream().filter(it -> idValues.contains(it.getId().getValue())).toList();
        }

        @Override
        public PageResult<Content> findPage(int page, int size, String keyword, String type, List<String> tagIds,
                String ownerId) {
            List<Content> records = contentRepository.all().stream()
                    .filter(it -> ownerId == null || it.getOwnerId().equals(ownerId))
                    .filter(it -> type == null || it.getType().name().equals(type))
                    .filter(it -> keyword == null || it.getTitle().contains(keyword)
                            || (it.getSummary() != null && it.getSummary().contains(keyword)))
                    .toList();
            return new PageResult<>(records, records.size(), page, size);
        }

        @Override
        public PageResult<Content> findPublicPage(int page, int size, String keyword, String type,
                List<String> tagIds) {
            List<Content> records = contentRepository.all().stream()
                    .filter(it -> it.getStatus() == ContentStatus.PUBLISHED && it.getVisibility() == Visibility.PUBLIC)
                    .filter(it -> type == null || it.getType().name().equals(type))
                    .filter(it -> keyword == null || it.getTitle().contains(keyword)
                            || (it.getSummary() != null && it.getSummary().contains(keyword)))
                    .toList();
            return new PageResult<>(records, records.size(), page, size);
        }

        @Override
        public List<Content> findByTitleLike(String keyword) {
            if (keyword == null || keyword.isBlank()) {
                return List.of();
            }
            return contentRepository.all().stream()
                    .filter(it -> it.getTitle().toLowerCase().contains(keyword.toLowerCase()))
                    .toList();
        }
    }

    private static class InMemoryObjectStoragePort implements ObjectStoragePort {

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
    }

    private static class StubContentIndexPort implements ContentIndexPort {

        private boolean throwOnSearch;

        private ContentSearchOutcome searchOutcome = new ContentSearchOutcome(List.of(), 0);

        @Override
        public void index(ContentIndexEntry entry) {}

        @Override
        public void delete(String contentId) {}

        @Override
        public ContentSearchOutcome search(ContentSearchCriteria criteria) {
            if (throwOnSearch) {
                throw new RuntimeException("search unavailable");
            }
            return searchOutcome;
        }
    }

}
