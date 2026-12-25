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
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.service.DomainService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.content.application.dto.AttachmentAppDto;
import com.drizzlepal.domains.content.application.dto.ContentAppDto;
import com.drizzlepal.domains.content.application.dto.ContentBriefAppDto;
import com.drizzlepal.domains.content.application.dto.ContentHighlightAppDto;
import com.drizzlepal.domains.content.application.dto.CreateContentAppDto;
import com.drizzlepal.domains.content.application.dto.RevisionAppDto;
import com.drizzlepal.domains.content.application.dto.ShareAppDto;
import com.drizzlepal.domains.content.application.dto.UpdateContentAppDto;
import com.drizzlepal.domains.content.application.exception.CurrentUserNotFoundAppException;
import com.drizzlepal.domains.content.application.port.AnonymousReadGuardAppPort;
import com.drizzlepal.domains.content.application.service.ContentAppService;
import com.drizzlepal.domains.content.application.service.ContentAppServiceImpl;
import com.drizzlepal.domains.content.domain.exception.ContentAttachmentNotFoundExceptionDomainException;
import com.drizzlepal.domains.content.domain.model.enums.ContentSortDomainEnum;
import com.drizzlepal.domains.content.domain.exception.ContentBodyNotAllowedExceptionDomainException;
import com.drizzlepal.domains.content.domain.exception.ContentNotBelongToUserExceptionDomainException;
import com.drizzlepal.domains.content.domain.exception.ContentNotFoundExceptionDomainException;
import com.drizzlepal.domains.content.domain.exception.ContentNotPublishedExceptionDomainException;
import com.drizzlepal.domains.content.domain.exception.ContentRevisionNotFoundExceptionDomainException;
import com.drizzlepal.domains.content.domain.exception.ContentShareExpiredExceptionDomainException;
import com.drizzlepal.domains.content.domain.exception.ContentShareNotFoundExceptionDomainException;
import com.drizzlepal.domains.content.domain.exception.ContentTagNotFoundExceptionDomainException;
import com.drizzlepal.domains.content.domain.model.aggregate.ContentDomainAggregate;
import com.drizzlepal.domains.content.domain.model.enums.ContentAttachmentKindDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatusDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;
import com.drizzlepal.domains.content.domain.model.valueobject.AuthConstantsDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentAttachmentDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIdDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIndexEntryDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentRevisionDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchCriteriaDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchHighlightDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentSearchOutcomeDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentShareDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.content.domain.port.ContentAuthorPortDomainPort;
import com.drizzlepal.domains.content.domain.port.ContentIndexPortDomainPort;
import com.drizzlepal.domains.content.domain.port.ContentObjectStoragePortDomainPort;
import com.drizzlepal.domains.content.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.content.domain.port.TextExtractionPortDomainPort;
import com.drizzlepal.domains.content.domain.repository.ContentAttachmentRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRevisionRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentShareRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link ContentAppServiceImpl} 全分支单元测试。
 * <p>
 * 覆盖：CreateContentAppDto/UpdateContentAppDto 校验、publish/unpublish/archive/unarchive 状态迁移、
 * share 过期、匿名/公开只读口径、reindexAll 分页、attachment 归档/恢复/彻底删除、
 * search 索引失败降级等全部分支。
 * </p>
 */
class ContentAppServiceDomainServiceTest implements DomainService {

    private InMemoryContentRepository contentRepository;

    private InMemoryContentRevisionRepository revisionRepository;

    private InMemoryContentAttachmentRepository attachmentRepository;

    private InMemoryContentShareRepository shareRepository;

    private StubTagQueryPort tagQueryPort;

    private StubObjectStoragePort objectStoragePort;

    private StubContentIndexPort contentIndexPort;

    private StubTextExtractionPort textExtractionPort;

    private AnonymousReadGuardAppPort anonymousReadGuardPort;

    private ContentAuthorPortDomainPort contentAuthorPort;

    private DomainLogger domainLogger;

    private ContentAppService service;

    @BeforeEach
    void setUp() {
        contentRepository = new InMemoryContentRepository();
        revisionRepository = new InMemoryContentRevisionRepository();
        attachmentRepository = new InMemoryContentAttachmentRepository();
        shareRepository = new InMemoryContentShareRepository();
        objectStoragePort = new StubObjectStoragePort();
        contentIndexPort = new StubContentIndexPort();
        textExtractionPort = new StubTextExtractionPort();

        Map<String, TagInfoDomainValueObj> tagStore = new HashMap<>();
        tagStore.put("tag-1", new TagInfoDomainValueObj("tag-1", "工作", List.of("cat-1"), "#ff0000", "工作类标签"));
        tagStore.put("tag-2", new TagInfoDomainValueObj("tag-2", "知识", List.of("cat-2"), "#00ff00", "知识类标签"));
        tagQueryPort = new StubTagQueryPort(tagStore);
        anonymousReadGuardPort = mock(AnonymousReadGuardAppPort.class);
        contentAuthorPort = mock(ContentAuthorPortDomainPort.class);
        domainLogger = mock(DomainLogger.class);

        when(contentAuthorPort.displayNames(List.of("user-1"))).thenReturn(Map.of("user-1", "张三"));
        when(contentAuthorPort.displayNames(List.of("user-2"))).thenReturn(Map.of("user-2", "李四"));

        service = new ContentAppServiceImpl(contentRepository, revisionRepository, attachmentRepository,
                shareRepository, tagQueryPort, objectStoragePort, contentIndexPort,
                textExtractionPort, anonymousReadGuardPort, contentAuthorPort, domainLogger);
    }

    // ==================== create ====================

    @Test
    void create_shouldSucceedForNote() {
        TestIo.input("command", "NOTE with body");
        TestIo.output("ownerId", "user-1");

        ContentAppDto result = service.create(new CreateContentAppDto(ContentTypeDomainEnum.NOTE, "标题", "摘要",
                "MARKDOWN", "正文内容", VisibilityDomainEnum.PRIVATE, null, List.of("tag-1", "tag-2")), "user-1");

        assertEquals("标题", result.getTitle());
        assertEquals("user-1", result.getOwnerId());
        assertEquals(2, result.getTags().size());
        assertEquals(1, revisionRepository.findByContentId(result.getId()).size());
    }

    @Test
    void create_shouldSucceedForMultimediaWithoutBody() {
        TestIo.input("type", "MULTIMEDIA");
        TestIo.output("bodyFormat", "null");

        ContentAppDto result = service.create(new CreateContentAppDto(ContentTypeDomainEnum.MULTIMEDIA, "图标", "附件容器",
                null, null, VisibilityDomainEnum.PRIVATE, null, List.of()), "user-1");

        assertNull(result.getBodyFormat());
        assertNull(result.getBody());
    }

    @Test
    void create_shouldRejectMultimediaWithBody() {
        TestIo.input("type", "MULTIMEDIA");
        TestIo.output("exception", ContentBodyNotAllowedExceptionDomainException.class.getSimpleName());

        assertThrows(ContentBodyNotAllowedExceptionDomainException.class,
                () -> service.create(new CreateContentAppDto(ContentTypeDomainEnum.MULTIMEDIA, "图标", "附件容器",
                        "MARKDOWN", "不该有正文", VisibilityDomainEnum.PRIVATE, null, List.of()), "user-1"));
    }

    @Test
    void create_shouldRejectInvalidBodyFormat() {
        TestIo.input("bodyFormat", "BBCode");
        TestIo.output("exception", ContentBodyNotAllowedExceptionDomainException.class.getSimpleName());

        assertThrows(ContentBodyNotAllowedExceptionDomainException.class,
                () -> service.create(new CreateContentAppDto(ContentTypeDomainEnum.NOTE, "标题", "摘要", "BBCode", "正文",
                        VisibilityDomainEnum.PRIVATE, null, List.of()), "user-1"));
    }

    @Test
    void create_shouldRejectMissingBodyForNote() {
        TestIo.input("type", "NOTE");
        TestIo.output("exception", ContentBodyNotAllowedExceptionDomainException.class.getSimpleName());

        assertThrows(ContentBodyNotAllowedExceptionDomainException.class,
                () -> service.create(new CreateContentAppDto(ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", null,
                        VisibilityDomainEnum.PRIVATE, null, List.of()), "user-1"));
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
    void create_shouldSucceedForDocumentWithBody() {
        TestIo.input("type", "DOCUMENT");
        TestIo.output("bodyFormat", "MARKDOWN");

        ContentAppDto result = service.create(new CreateContentAppDto(ContentTypeDomainEnum.DOCUMENT, "文档", "摘要",
                "MARKDOWN", "正文", VisibilityDomainEnum.PRIVATE, null, List.of()), "user-1");

        assertEquals("MARKDOWN", result.getBodyFormat());
        assertEquals("正文", result.getBody());
    }

    // ==================== update ====================

    @Test
    void update_shouldSucceed() {
        ContentDomainAggregate saved = contentRepository.save(
                content("content-1", "user-1", "旧标题", ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE));
        revisionRepository.append(new ContentRevisionDomainValueObj("rev-1", saved.getId().getValue(), 1,
                saved.getTitle(), saved.getSummary(), saved.getBody(), "初始创建", "user-1", LocalDateTime.now()));

        TestIo.input("contentId", "content-1");
        TestIo.output("title", "新标题");

        ContentAppDto result = service.update(new UpdateContentAppDto("content-1", ContentTypeDomainEnum.DOCUMENT,
                "新标题", "新摘要", "MARKDOWN", "新正文", VisibilityDomainEnum.PUBLIC, null, List.of("tag-1"), "更新内容"),
                "user-1");

        assertEquals("新标题", result.getTitle());
        assertEquals("DRAFT", result.getStatus());
        assertEquals(2, revisionRepository.findByContentId("content-1").size());
    }

    @Test
    void update_shouldRejectInvalidBodyFormat() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("bodyFormat", "BBCode");
        TestIo.output("exception", ContentBodyNotAllowedExceptionDomainException.class.getSimpleName());

        assertThrows(ContentBodyNotAllowedExceptionDomainException.class,
                () -> service.update(new UpdateContentAppDto("content-1", ContentTypeDomainEnum.NOTE, "标题", "摘要",
                        "BBCode", "正文", VisibilityDomainEnum.PRIVATE, null, List.of(), "更新"), "user-1"));
    }

    @Test
    void update_shouldRejectMissingBodyForNote() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("body", "null");
        TestIo.output("exception", ContentBodyNotAllowedExceptionDomainException.class.getSimpleName());

        assertThrows(ContentBodyNotAllowedExceptionDomainException.class,
                () -> service.update(new UpdateContentAppDto("content-1", ContentTypeDomainEnum.NOTE, "标题", "摘要",
                        "MARKDOWN", null, VisibilityDomainEnum.PRIVATE, null, List.of(), "更新"), "user-1"));
    }

    @Test
    void update_shouldRejectContentNotFound() {
        TestIo.input("contentId", "non-existent");
        TestIo.output("exception", ContentNotFoundExceptionDomainException.class.getSimpleName());

        assertThrows(ContentNotFoundExceptionDomainException.class,
                () -> service.update(new UpdateContentAppDto("non-existent", ContentTypeDomainEnum.NOTE, "标题", "摘要",
                        "MARKDOWN", "正文", VisibilityDomainEnum.PRIVATE, null, List.of(), "更新"), "user-1"));
    }

    @Test
    void update_shouldRejectNotOwner() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("ownerId", "user-2");
        TestIo.output("exception", ContentNotBelongToUserExceptionDomainException.class.getSimpleName());

        assertThrows(ContentNotBelongToUserExceptionDomainException.class,
                () -> service.update(new UpdateContentAppDto("content-1", ContentTypeDomainEnum.NOTE, "标题", "摘要",
                        "MARKDOWN", "正文", VisibilityDomainEnum.PRIVATE, null, List.of(), "更新"), "user-2"));
    }

    // ==================== findById ====================

    @Test
    void findById_shouldReturnOwnedContent() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("contentId", "content-1");
        TestIo.output("ownerId", "user-1");

        ContentAppDto result = service.findById("content-1", "user-1");

        assertEquals("content-1", result.getId());
        assertEquals("user-1", result.getOwnerId());
    }

    @Test
    void findById_shouldReturnPublicContentForLoggedInUser() {
        contentRepository.save(content("content-1", "user-1", "公开标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("contentId", "content-1");
        TestIo.output("readerId", "user-2");

        ContentAppDto result = service.findById("content-1", "user-2");

        assertEquals("公开标题", result.getTitle());
    }

    @Test
    void findById_shouldRejectNotFound() {
        TestIo.input("contentId", "non-existent");
        TestIo.output("exception", ContentNotFoundExceptionDomainException.class.getSimpleName());

        assertThrows(ContentNotFoundExceptionDomainException.class, () -> service.findById("non-existent", "user-1"));
    }

    @Test
    void findById_shouldRejectNotOwnerForNonPublic() {
        contentRepository.save(content("content-1", "user-1", "私有标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("readerId", "user-2");
        TestIo.output("exception", ContentNotBelongToUserExceptionDomainException.class.getSimpleName());

        assertThrows(ContentNotBelongToUserExceptionDomainException.class, () -> service.findById("content-1", "user-2"));
    }

    @Test
    void findById_anonymous_shouldReturnPublicContent() {
        contentRepository.save(content("content-1", "user-1", "公开标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("ownerId", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
        TestIo.output("title", "公开标题");

        ContentAppDto result = service.findById("content-1", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);

        assertEquals("公开标题", result.getTitle());
    }

    @Test
    void findById_anonymous_shouldRejectNonPublic() {
        contentRepository.save(content("content-1", "user-1", "私有标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("ownerId", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
        TestIo.output("exception", ContentNotFoundExceptionDomainException.class.getSimpleName());

        assertThrows(ContentNotFoundExceptionDomainException.class,
                () -> service.findById("content-1", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID));
    }

    @Test
    void findById_anonymous_shouldRejectWhenAuthorizationDenied() {
        doThrow(new AccessDeniedException("无权限")).when(anonymousReadGuardPort).checkAccess();

        contentRepository.save(content("content-1", "user-1", "公开标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("ownerId", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());

        assertThrows(AccessDeniedException.class,
                () -> service.findById("content-1", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID));
    }

    // ==================== page ====================

    @Test
    void page_shouldReturnOwnedContentPage() {
        ContentDomainAggregate c1 = new ContentDomainAggregate(new ContentIdDomainValueObj("content-1"), "user-1",
                ContentTypeDomainEnum.NOTE, "标题1", "摘要1", "MARKDOWN", "正文1", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE, null, List.of("tag-1"));
        ContentDomainAggregate c2 = new ContentDomainAggregate(new ContentIdDomainValueObj("content-2"), "user-1",
                ContentTypeDomainEnum.NOTE, "标题2", "摘要2", "MARKDOWN", "正文2", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PRIVATE, null, List.of("tag-2"));
        contentRepository.save(c1);
        contentRepository.save(c2);

        TestIo.input("ownerId", "user-1");
        TestIo.output("page", 1);

        PageResult<ContentAppDto> result = service.page(1, 10, null, null, null, "user-1");

        assertEquals(2, result.getRecords().size());
    }

    @Test
    void page_anonymous_shouldReturnPublicPage() {
        contentRepository.save(content("content-1", "user-1", "公开标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("ownerId", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
        TestIo.output("recordCount", 1);

        PageResult<ContentAppDto> result = service.page(1, 10, null, null, null,
                AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);

        assertEquals(1, result.getRecords().size());
    }

    // ==================== publicPage ====================

    @Test
    void publicPage_shouldReturnPublicContent() {
        contentRepository.save(content("content-1", "user-1", "公开标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("page", 1);
        TestIo.output("recordCount", 1);

        PageResult<ContentAppDto> result = service.publicPage(1, 10, null, null, null, null, null);

        assertEquals(1, result.getRecords().size());
    }

    @Test
    void publicPage_shouldResolveFeynmanSortForLoggedInReader() {
        TestIo.input("sort", "feynman");
        TestIo.input("readerId", "user-1");
        TestIo.output("resolvedSort", ContentSortDomainEnum.FEYNMAN.name());

        service.publicPage(1, 10, null, null, null, "feynman", "user-1");

        assertEquals(ContentSortDomainEnum.FEYNMAN, contentRepository.lastPublicSort);
        assertEquals("user-1", contentRepository.lastPublicReaderId);
    }

    @Test
    void publicPage_shouldFallbackWhenSortInvalidOrReaderAnonymous() {
        TestIo.input("sort", "nonsense/anonymous");
        TestIo.output("fallbackSort", ContentSortDomainEnum.HEAT.name());

        service.publicPage(1, 10, null, null, null, "nonsense", "user-1");
        assertEquals(ContentSortDomainEnum.HEAT, contentRepository.lastPublicSort);

        service.publicPage(1, 10, null, null, null, "feynman", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
        assertEquals(ContentSortDomainEnum.FEYNMAN, contentRepository.lastPublicSort);
        assertNull(contentRepository.lastPublicReaderId);
    }

    // ==================== publicSearch ====================

    @Test
    void publicSearch_withTag_shouldFallbackToPublicPage() {
        contentRepository.save(content("content-1", "user-1", "公开标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("tagIds", "[tag-1]");
        TestIo.output("recordCount", 1);

        PageResult<ContentAppDto> result = service.publicSearch(1, 10, null, null, List.of("tag-1"));

        assertEquals(1, result.getRecords().size());
    }

    @Test
    void publicSearch_shouldReturnIndexResults() {
        contentRepository.save(content("content-1", "user-1", "搜索标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        contentIndexPort.searchOutcome = new ContentSearchOutcomeDomainValueObj(List.of("content-1"), 1, Map.of(
                "content-1", new ContentSearchHighlightDomainValueObj("<em>搜索</em>标题", null, "正文片段", null)));

        TestIo.input("keyword", "搜索");
        TestIo.output("highlightTitle", "<em>搜索</em>标题");

        PageResult<ContentAppDto> result = service.publicSearch(1, 10, "搜索", null, null);

        assertEquals(1, result.getRecords().size());
        assertEquals("<em>搜索</em>标题", result.getRecords().get(0).getHighlight().getTitle());
    }

    @Test
    void publicSearch_shouldFallbackOnIndexFailure() {
        contentRepository.save(content("content-1", "user-1", "搜索标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        contentIndexPort.throwOnSearch = true;

        TestIo.input("keyword", "搜索");
        TestIo.output("recordCount", 1);

        PageResult<ContentAppDto> result = service.publicSearch(1, 10, "搜索", null, null);

        assertEquals(1, result.getRecords().size());
        assertEquals("搜索标题", result.getRecords().get(0).getTitle());
    }

    // ==================== search ====================

    @Test
    void search_shouldReturnIndexResults() {
        contentRepository.save(content("content-1", "user-1", "搜索标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        contentIndexPort.searchOutcome = new ContentSearchOutcomeDomainValueObj(List.of("content-1"), 1, Map.of(
                "content-1", new ContentSearchHighlightDomainValueObj("<em>搜索</em>标题", null, "正文片段", null)));

        TestIo.input("keyword", "搜索");
        TestIo.output("ownerId", "user-1");

        PageResult<ContentAppDto> result = service.search(1, 10, "搜索", null, null, "user-1");

        assertEquals(1, result.getRecords().size());
    }

    @Test
    void search_shouldFallbackOnIndexFailure() {
        contentRepository.save(content("content-1", "user-1", "搜索标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        contentIndexPort.throwOnSearch = true;

        TestIo.input("keyword", "搜索");
        TestIo.output("recordCount", 1);

        PageResult<ContentAppDto> result = service.search(1, 10, "搜索", null, null, "user-1");

        assertEquals(1, result.getRecords().size());
        assertEquals("搜索标题", result.getRecords().get(0).getTitle());
    }

    @Test
    void search_anonymous_withTag_shouldFallbackToPage() {
        contentRepository.save(content("content-1", "user-1", "公开标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("ownerId", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
        TestIo.input("tagIds", "[tag-1]");
        TestIo.output("recordCount", 1);

        PageResult<ContentAppDto> result = service.search(1, 10, null, null, List.of("tag-1"),
                AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);

        assertEquals(1, result.getRecords().size());
    }

    @Test
    void search_anonymous_shouldReturnIndexResults() {
        contentRepository.save(content("content-1", "user-1", "搜索标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        contentIndexPort.searchOutcome = new ContentSearchOutcomeDomainValueObj(List.of("content-1"), 1, Map.of(
                "content-1", new ContentSearchHighlightDomainValueObj("<em>搜索</em>标题", null, "正文片段", null)));

        TestIo.input("ownerId", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
        TestIo.input("keyword", "搜索");
        TestIo.output("recordCount", 1);

        PageResult<ContentAppDto> result = service.search(1, 10, "搜索", null, null,
                AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);

        assertEquals(1, result.getRecords().size());
    }

    @Test
    void search_anonymous_shouldFallbackOnIndexFailure() {
        contentRepository.save(content("content-1", "user-1", "搜索标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        contentIndexPort.throwOnSearch = true;

        TestIo.input("ownerId", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
        TestIo.input("keyword", "搜索");
        TestIo.output("recordCount", 1);

        PageResult<ContentAppDto> result = service.search(1, 10, "搜索", null, null,
                AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);

        assertEquals(1, result.getRecords().size());
        assertEquals("搜索标题", result.getRecords().get(0).getTitle());
    }

    @Test
    void search_blankKeyword_shouldReturnPage() {
        contentRepository.save(content("content-1", "user-1", "标题1", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("ownerId", "user-1");
        TestIo.input("keyword", "");
        TestIo.output("recordCount", 1);

        PageResult<ContentAppDto> result = service.search(1, 10, "", null, null, "user-1");

        assertEquals(1, result.getRecords().size());
    }

    // ==================== reindexAll ====================

    @Test
    void reindexAll_shouldRebuildSinglePage() {
        contentRepository.save(content("content-1", "user-1", "标题1", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));
        contentRepository.save(content("content-2", "user-1", "标题2", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("operatorId", "user-1");
        TestIo.output("indexed", 2);

        int indexed = service.reindexAll("user-1");

        assertEquals(2, indexed);
    }

    @Test
    void reindexAll_shouldCountFailures() {
        contentRepository.save(content("content-1", "user-1", "标题1", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));
        contentIndexPort.throwOnIndex = true;

        TestIo.input("operatorId", "user-1");
        TestIo.output("indexed", 0);

        int indexed = service.reindexAll("user-1");

        assertEquals(0, indexed);
    }

    @Test
    void reindexAll_shouldPaginateWhenMoreThanPageSize() {
        // 插入 150 条，每页 100，应分两页（第二页 50 条 < 100，循环退出）
        for (int i = 1; i <= 150; i++) {
            contentRepository.save(content("content-" + i, "user-1", "标题" + i, ContentStatusDomainEnum.DRAFT,
                    VisibilityDomainEnum.PRIVATE));
        }

        TestIo.input("operatorId", "user-1");
        TestIo.output("indexed", 150);

        int indexed = service.reindexAll("user-1");

        assertEquals(150, indexed);
    }

    // ==================== delete ====================

    @Test
    void delete_shouldSucceed() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("contentId", "content-1");
        TestIo.output("ownerId", "user-1");

        assertDoesNotThrow(() -> service.delete("content-1", "user-1"));
        assertEquals(0, contentRepository.all().size());
    }

    @Test
    void delete_shouldRejectNotFound() {
        TestIo.input("contentId", "non-existent");
        TestIo.output("exception", ContentNotFoundExceptionDomainException.class.getSimpleName());

        assertThrows(ContentNotFoundExceptionDomainException.class, () -> service.delete("non-existent", "user-1"));
    }

    @Test
    void delete_shouldRejectNotOwner() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("ownerId", "user-2");
        TestIo.output("exception", ContentNotBelongToUserExceptionDomainException.class.getSimpleName());

        assertThrows(ContentNotBelongToUserExceptionDomainException.class, () -> service.delete("content-1", "user-2"));
    }

    // ==================== listAttachments(contentId, ownerId) ====================

    @Test
    void listAttachments_shouldReturnAttachments() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), false, null, null));

        TestIo.input("contentId", "content-1");
        TestIo.output("count", 1);

        List<AttachmentAppDto> result = service.listAttachments("content-1", "user-1");

        assertEquals(1, result.size());
        assertEquals("demo.pdf", result.get(0).getFileName());
    }

    // ==================== addAttachment ====================

    @Test
    void addAttachment_shouldSucceedForImage() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("contentType", "image/png");
        TestIo.output("kind", ContentAttachmentKindDomainEnum.IMAGE.name());

        AttachmentAppDto result = service.addAttachment("content-1", "user-1", "demo.png", "image/png", 6,
                new ByteArrayInputStream("binary".getBytes()));

        assertEquals(ContentAttachmentKindDomainEnum.IMAGE.name(), result.getKind());
    }

    @Test
    void addAttachment_shouldSucceedForDocumentWithTextExtraction() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("contentType", "application/pdf");
        TestIo.output("kind", ContentAttachmentKindDomainEnum.DOCUMENT.name());

        AttachmentAppDto result = service.addAttachment("content-1", "user-1", "demo.pdf", "application/pdf", 6,
                new ByteArrayInputStream("binary".getBytes()));

        assertEquals(ContentAttachmentKindDomainEnum.DOCUMENT.name(), result.getKind());
    }

    @Test
    void addAttachment_shouldSucceedForOtherKind() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("contentType", "application/octet-stream");
        TestIo.output("kind", ContentAttachmentKindDomainEnum.OTHER.name());

        AttachmentAppDto result = service.addAttachment("content-1", "user-1", "demo.bin", "application/octet-stream", 6,
                new ByteArrayInputStream("binary".getBytes()));

        assertEquals(ContentAttachmentKindDomainEnum.OTHER.name(), result.getKind());
    }

    @Test
    void addAttachment_shouldSucceedForNullContentType() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("contentType", "null");
        TestIo.output("kind", ContentAttachmentKindDomainEnum.OTHER.name());

        AttachmentAppDto result = service.addAttachment("content-1", "user-1", "demo", null, 6,
                new ByteArrayInputStream("binary".getBytes()));

        assertEquals(ContentAttachmentKindDomainEnum.OTHER.name(), result.getKind());
    }

    @Test
    void addAttachment_shouldRejectStreamReadError() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("exception", RuntimeException.class.getSimpleName());

        assertThrows(RuntimeException.class,
                () -> service.addAttachment("content-1", "user-1", "demo.pdf", "application/pdf", 6,
                        new InputStream() {
                            @Override
                            public int read() {
                                throw new RuntimeException("read failed");
                            }
                        }));
    }

    // ==================== getAttachmentUrl ====================

    @Test
    void getAttachmentUrl_shouldSucceed() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), false, null, null));

        TestIo.input("contentId", "content-1");
        TestIo.input("attachmentId", "att-1");
        TestIo.output("url", "/content/content-1/attachments/att-1/raw");

        String url = service.getAttachmentUrl("content-1", "att-1", "user-1");

        assertTrue(url.contains("content/content-1/"));
    }

    @Test
    void getAttachmentUrl_shouldRejectAttachmentNotFound() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("attachmentId", "att-999");
        TestIo.output("exception", ContentAttachmentNotFoundExceptionDomainException.class.getSimpleName());

        assertThrows(ContentAttachmentNotFoundExceptionDomainException.class,
                () -> service.getAttachmentUrl("content-1", "att-999", "user-1"));
    }

    // ==================== getAttachmentViewUrl ====================

    @Test
    void getAttachmentViewUrl_shouldSucceedForPublicContent() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), false, null, null));

        TestIo.input("contentId", "content-1");
        TestIo.input("readerId", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
        TestIo.output("publicReadable", true);

        String url = service.getAttachmentViewUrl("content-1", "att-1", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);

        assertNotNull(url);
    }

    @Test
    void getAttachmentViewUrl_shouldSucceedForOwnerOfNonPublic() {
        contentRepository.save(content("content-1", "user-1", "私有标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), false, null, null));

        TestIo.input("contentId", "content-1");
        TestIo.input("readerId", "user-1");
        TestIo.output("publicReadable", false);

        String url = service.getAttachmentViewUrl("content-1", "att-1", "user-1");

        assertNotNull(url);
    }

    @Test
    void getAttachmentViewUrl_shouldRejectNotOwnerOfNonPublic() {
        contentRepository.save(content("content-1", "user-1", "私有标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), false, null, null));

        TestIo.input("readerId", "user-2");
        TestIo.output("exception", ContentNotBelongToUserExceptionDomainException.class.getSimpleName());

        assertThrows(ContentNotBelongToUserExceptionDomainException.class,
                () -> service.getAttachmentViewUrl("content-1", "att-1", "user-2"));
    }

    @Test
    void getAttachmentViewUrl_shouldRejectContentNotFound() {
        TestIo.input("contentId", "non-existent");
        TestIo.output("exception", ContentNotFoundExceptionDomainException.class.getSimpleName());

        assertThrows(ContentNotFoundExceptionDomainException.class,
                () -> service.getAttachmentViewUrl("non-existent", "att-1", "user-1"));
    }

    // ==================== getAttachmentViewStreamAppDto ====================

    @Test
    void getAttachmentViewStreamAppDto_shouldSucceed() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), false, null, null));

        TestIo.input("contentId", "content-1");
        TestIo.input("readerId", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
        TestIo.output("publicReadable", true);

        service.getAttachmentViewStreamAppDto("content-1", "att-1", AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);

        // 输出已通过 TestIo.input 记录，流式接口不返回可断言的内容，验证不抛异常即可
    }

    // ==================== archiveAttachment ====================

    @Test
    void archiveAttachment_shouldArchive() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), false, null, null));

        TestIo.input("contentId", "content-1");
        TestIo.input("attachmentId", "att-1");
        TestIo.output("archived", true);

        service.archiveAttachment("content-1", "att-1", "user-1");

        assertTrue(Boolean.TRUE.equals(attachmentRepository.findById("att-1").get().getArchived()));
    }

    @Test
    void archiveAttachment_shouldNoopWhenAlreadyArchived() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), true, LocalDateTime.now(), LocalDateTime.now().plusDays(30)));

        TestIo.input("attachmentId", "att-1");
        TestIo.output("alreadyArchived", true);

        service.archiveAttachment("content-1", "att-1", "user-1");

        // 已归档，直接返回，不应抛异常
    }

    // ==================== restoreAttachment ====================

    @Test
    void restoreAttachment_shouldRestore() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), true, LocalDateTime.now(), LocalDateTime.now().plusDays(30)));

        TestIo.input("attachmentId", "att-1");
        TestIo.output("archived", false);

        service.restoreAttachment("content-1", "att-1", "user-1");

        assertTrue(Boolean.FALSE.equals(attachmentRepository.findById("att-1").get().getArchived()));
    }

    @Test
    void restoreAttachment_shouldNoopWhenNotArchived() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), false, null, null));

        TestIo.input("attachmentId", "att-1");
        TestIo.output("alreadyNotArchived", true);

        service.restoreAttachment("content-1", "att-1", "user-1");
    }

    // ==================== purgeAttachment ====================

    @Test
    void purgeAttachment_shouldPurge() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), true, LocalDateTime.now(), LocalDateTime.now().plusDays(30)));

        TestIo.input("attachmentId", "att-1");
        TestIo.output("purged", true);

        service.purgeAttachment("content-1", "att-1", "user-1");

        assertEquals(0, attachmentRepository.findByContentId("content-1").size());
    }

    @Test
    void purgeAttachment_shouldContinueOnDeleteObjectError() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), true, LocalDateTime.now(), LocalDateTime.now().plusDays(30)));
        objectStoragePort.throwOnDelete = true;

        TestIo.input("attachmentId", "att-1");
        TestIo.output("purged", true);

        // 删除对象存储失败不应阻断数据库记录删除
        service.purgeAttachment("content-1", "att-1", "user-1");

        assertEquals(0, attachmentRepository.findByContentId("content-1").size());
    }

    // ==================== listAttachments(page) ====================

    @Test
    void listAttachmentsPage_shouldReturnPageWithKeyword() {
        contentRepository.save(content("content-1", "user-1", "报表标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "report.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), false, null, null));

        TestIo.input("keyword", "报表");
        TestIo.output("page", 1);

        PageResult<AttachmentAppDto> result = service.listAttachments(1, 10, "报表", null, null, null, true, "user-1");

        assertEquals(1, result.getRecords().size());
    }

    @Test
    void listAttachmentsPage_noKeyword_shouldReturnPage() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), false, null, null));

        TestIo.input("keyword", "null");
        TestIo.output("page", 1);

        PageResult<AttachmentAppDto> result = service.listAttachments(1, 10, null, null, null, null, true, "user-1");

        assertEquals(1, result.getRecords().size());
    }

    // ==================== purgeArchivedAttachments ====================

    @Test
    void purgeArchivedAttachments_shouldPurgeDue() {
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), true, LocalDateTime.now(), LocalDateTime.now().minusDays(1)));

        TestIo.input("now", LocalDateTime.now().toString());
        TestIo.output("count", 1);

        int count = service.purgeArchivedAttachments();

        assertEquals(1, count);
    }

    @Test
    void purgeArchivedAttachments_shouldContinueOnDeleteObjectError() {
        attachmentRepository.save(new ContentAttachmentDomainValueObj("att-1", "content-1", "obj-key", "demo.pdf",
                "application/pdf", 6, ContentAttachmentKindDomainEnum.DOCUMENT, null, null, null,
                LocalDateTime.now(), true, LocalDateTime.now(), LocalDateTime.now().minusDays(1)));
        objectStoragePort.throwOnDelete = true;

        TestIo.input("now", LocalDateTime.now().toString());
        TestIo.output("count", 0);

        int count = service.purgeArchivedAttachments();

        // 删除对象存储失败时，continue 跳过数据库记录删除，计数为 0，附件仍保留
        assertEquals(0, count);
        assertEquals(1, attachmentRepository.findAll().size());
    }

    // ==================== listRevisions / getRevision ====================

    @Test
    void listRevisions_shouldReturnRevisions() {
        ContentDomainAggregate saved = contentRepository.save(
                content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE));
        revisionRepository.append(new ContentRevisionDomainValueObj("rev-1", saved.getId().getValue(), 1,
                "标题", "摘要", "正文", "初始创建", "user-1", LocalDateTime.now()));

        TestIo.input("contentId", "content-1");
        TestIo.output("count", 1);

        List<com.drizzlepal.domains.content.application.dto.RevisionAppDto> result =
                service.listRevisions("content-1", "user-1");

        assertEquals(1, result.size());
    }

    @Test
    void getRevision_shouldReturnRevision() {
        ContentDomainAggregate saved = contentRepository.save(
                content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE));
        revisionRepository.append(new ContentRevisionDomainValueObj("rev-1", saved.getId().getValue(), 1,
                "标题", "摘要", "正文", "初始创建", "user-1", LocalDateTime.now()));

        TestIo.input("contentId", "content-1");
        TestIo.input("revNo", 1);
        TestIo.output("revNo", 1);

        com.drizzlepal.domains.content.application.dto.RevisionAppDto result =
                service.getRevision("content-1", 1, "user-1");

        assertEquals(1, result.getRevNo());
    }

    @Test
    void getRevision_shouldRejectNotFound() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("revNo", 999);
        TestIo.output("exception", ContentRevisionNotFoundExceptionDomainException.class.getSimpleName());

        assertThrows(ContentRevisionNotFoundExceptionDomainException.class,
                () -> service.getRevision("content-1", 999, "user-1"));
    }

    // ==================== revert ====================

    @Test
    void revert_shouldSucceed() {
        ContentDomainAggregate saved = contentRepository.save(
                content("content-1", "user-1", "旧标题", ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE));
        revisionRepository.append(new ContentRevisionDomainValueObj("rev-1", saved.getId().getValue(), 1,
                "旧标题", "旧摘要", "旧正文", "初始创建", "user-1", LocalDateTime.now()));

        TestIo.input("contentId", "content-1");
        TestIo.input("revNo", 1);
        TestIo.output("title", "旧标题");

        ContentAppDto result = service.revert("content-1", 1, "user-1");

        assertEquals("旧标题", result.getTitle());
    }

    // ==================== publish / unpublish / archive / unarchive ====================

    @Test
    void publish_shouldSucceedFromDraft() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("action", "publish");
        TestIo.output("status", ContentStatusDomainEnum.PUBLISHED.name());

        ContentAppDto result = service.publish("content-1", "user-1");

        assertEquals(ContentStatusDomainEnum.PUBLISHED.name(), result.getStatus());
    }

    @Test
    void publish_shouldRejectIllegalStateWhenNotDraft() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("action", "publish");
        TestIo.output("exception", "IllegalStateTransitionException");

        assertThrows(com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException.class,
                () -> service.publish("content-1", "user-1"));
    }

    @Test
    void unpublish_shouldSucceedFromPublished() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("action", "unpublish");
        TestIo.output("status", ContentStatusDomainEnum.DRAFT.name());

        ContentAppDto result = service.unpublish("content-1", "user-1");

        assertEquals(ContentStatusDomainEnum.DRAFT.name(), result.getStatus());
    }

    @Test
    void unpublish_shouldRejectIllegalStateWhenNotPublished() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("action", "unpublish");
        TestIo.output("exception", "IllegalStateTransitionException");

        assertThrows(com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException.class,
                () -> service.unpublish("content-1", "user-1"));
    }

    @Test
    void archive_shouldSucceedFromDraft() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("action", "archive");
        TestIo.output("status", ContentStatusDomainEnum.ARCHIVED.name());

        ContentAppDto result = service.archive("content-1", "user-1");

        assertEquals(ContentStatusDomainEnum.ARCHIVED.name(), result.getStatus());
    }

    @Test
    void archive_shouldSucceedFromPublished() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("action", "archive");
        TestIo.output("status", ContentStatusDomainEnum.ARCHIVED.name());

        ContentAppDto result = service.archive("content-1", "user-1");

        assertEquals(ContentStatusDomainEnum.ARCHIVED.name(), result.getStatus());
    }

    @Test
    void archive_shouldRejectIllegalStateWhenArchived() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.ARCHIVED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("action", "archive");
        TestIo.output("exception", "IllegalStateTransitionException");

        assertThrows(com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException.class,
                () -> service.archive("content-1", "user-1"));
    }

    @Test
    void unarchive_shouldSucceedFromArchived() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.ARCHIVED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("action", "unarchive");
        TestIo.output("status", ContentStatusDomainEnum.DRAFT.name());

        ContentAppDto result = service.unarchive("content-1", "user-1");

        assertEquals(ContentStatusDomainEnum.DRAFT.name(), result.getStatus());
    }

    @Test
    void unarchive_shouldRejectIllegalStateWhenNotArchived() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("action", "unarchive");
        TestIo.output("exception", "IllegalStateTransitionException");

        assertThrows(com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException.class,
                () -> service.unarchive("content-1", "user-1"));
    }

    // ==================== createShare / getSharedContent ====================

    @Test
    void createShare_shouldSucceedForPublishedPublicContent() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("contentId", "content-1");
        TestIo.output("status", ContentStatusDomainEnum.PUBLISHED.name());

        ShareAppDto result = service.createShare("content-1", "user-1");

        assertNotNull(result.getToken());
        assertEquals("/api/public/share/" + result.getToken(), result.getShareUrl());
    }

    @Test
    void createShare_shouldRejectNotPublished() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PUBLIC));

        TestIo.input("contentId", "content-1");
        TestIo.output("exception", ContentNotPublishedExceptionDomainException.class.getSimpleName());

        assertThrows(ContentNotPublishedExceptionDomainException.class,
                () -> service.createShare("content-1", "user-1"));
    }

    @Test
    void createShare_shouldRejectNotPublic() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PRIVATE));

        TestIo.input("visibility", "PRIVATE");
        TestIo.output("exception", ContentNotPublishedExceptionDomainException.class.getSimpleName());

        assertThrows(ContentNotPublishedExceptionDomainException.class,
                () -> service.createShare("content-1", "user-1"));
    }

    @Test
    void getSharedContent_shouldSucceed() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        ContentShareDomainValueObj share = new ContentShareDomainValueObj("token-abc", "content-1",
                LocalDateTime.now().plusDays(30), LocalDateTime.now());
        shareRepository.save(share);

        TestIo.input("token", "token-abc");
        TestIo.output("expired", false);

        ContentAppDto result = service.getSharedContent("token-abc");

        assertEquals("标题", result.getTitle());
    }

    @Test
    void getSharedContent_shouldRejectTokenNotFound() {
        TestIo.input("token", "non-existent");
        TestIo.output("exception", ContentShareNotFoundExceptionDomainException.class.getSimpleName());

        assertThrows(ContentShareNotFoundExceptionDomainException.class,
                () -> service.getSharedContent("non-existent"));
    }

    @Test
    void getSharedContent_shouldRejectExpired() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC));
        ContentShareDomainValueObj share = new ContentShareDomainValueObj("token-expired", "content-1",
                LocalDateTime.now().minusDays(1), LocalDateTime.now().minusDays(2));
        shareRepository.save(share);

        TestIo.input("token", "token-expired");
        TestIo.output("expired", true);

        assertThrows(ContentShareExpiredExceptionDomainException.class,
                () -> service.getSharedContent("token-expired"));
    }

    @Test
    void getSharedContent_shouldRejectContentNotPublished() {
        contentRepository.save(content("content-1", "user-1", "标题", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE));
        ContentShareDomainValueObj share = new ContentShareDomainValueObj("token-draft", "content-1",
                LocalDateTime.now().plusDays(30), LocalDateTime.now());
        shareRepository.save(share);

        TestIo.input("token", "token-draft");
        TestIo.output("exception", ContentShareNotFoundExceptionDomainException.class.getSimpleName());

        assertThrows(ContentShareNotFoundExceptionDomainException.class,
                () -> service.getSharedContent("token-draft"));
    }

    // ==================== getTagTree ====================

    @Test
    void getTagTree_shouldReturnTree() {
        TestIo.input("port", "tagQueryPort");
        TestIo.output("rootCount", 1);

        List<TagCategoryNodeDomainValueObj> tree = service.getTagTree();

        assertEquals(1, tree.size());
        assertEquals("cat-1", tree.get(0).getId());
        assertEquals("工作", tree.get(0).getTags().get(0).getName());
    }

    // ==================== DTO coverage ====================

    @Test
    void dto_shouldCoverShareAppDto() {
        TestIo.input("token", "token-123");
        TestIo.output("shareUrl", "/api/public/share/token-123");

        ShareAppDto dto = new ShareAppDto("token-123", "content-1", LocalDateTime.now().plusDays(30),
                "/api/public/share/token-123");
        assertEquals("token-123", dto.getToken());
        assertEquals("content-1", dto.getContentId());
        assertNotNull(dto.getExpiresAt());
        assertEquals("/api/public/share/token-123", dto.getShareUrl());
    }

    @Test
    void dto_shouldCoverAttachmentAppDto() {
        TestIo.input("attachmentId", "att-1");
        TestIo.output("kind", ContentAttachmentKindDomainEnum.DOCUMENT.name());

        LocalDateTime now = LocalDateTime.now();
        AttachmentAppDto dto1 = new AttachmentAppDto("att-1", "content-1", "demo.pdf", "application/pdf", 1024,
                "DOCUMENT", "/content/content-1/attachments/att-1/raw", false, null, null);
        assertEquals("att-1", dto1.getId());
        assertEquals("content-1", dto1.getContentId());
        assertEquals("demo.pdf", dto1.getFileName());
        assertEquals("application/pdf", dto1.getMimeType());
        assertEquals(1024, dto1.getSizeBytes());
        assertEquals("DOCUMENT", dto1.getKind());
        assertNotNull(dto1.getUrl());
        assertEquals(false, dto1.getArchived());
        assertNull(dto1.getArchivedAt());
        assertNull(dto1.getPurgeAt());
        assertNull(dto1.getCreatedAt());
        assertNull(dto1.getContentTitle());

        AttachmentAppDto dto2 = new AttachmentAppDto("att-2", "content-2", "img.png", "image/png", 2048,
                "IMAGE", "/content/content-2/attachments/att-2/raw", true, now, now.plusDays(30), now, "标题");
        assertEquals("att-2", dto2.getId());
        assertEquals("IMAGE", dto2.getKind());
        assertEquals(true, dto2.getArchived());
        assertEquals(now, dto2.getArchivedAt());
        assertEquals(now.plusDays(30), dto2.getPurgeAt());
        assertEquals(now, dto2.getCreatedAt());
        assertEquals("标题", dto2.getContentTitle());

        AttachmentAppDto dto3 = new AttachmentAppDto("att-3", "content-3", "doc.txt", "text/plain", 512,
                "OTHER", "/content/content-3/attachments/att-3/raw", false, null, null, null);
        assertEquals("OTHER", dto3.getKind());
    }

    @Test
    void dto_shouldCoverRevisionAppDto() {
        TestIo.input("revNo", 1);
        TestIo.output("title", "旧标题");

        LocalDateTime now = LocalDateTime.now();
        RevisionAppDto dto = new RevisionAppDto(1, "旧标题", "旧摘要", "旧正文", "初始创建", "user-1", now);
        assertEquals(1, dto.getRevNo());
        assertEquals("旧标题", dto.getTitle());
        assertEquals("旧摘要", dto.getSummary());
        assertEquals("旧正文", dto.getBody());
        assertEquals("初始创建", dto.getChangeNote());
        assertEquals("user-1", dto.getUpdatedBy());
        assertEquals(now, dto.getCreatedAt());
    }

    @Test
    void dto_shouldCoverContentBriefAppDto() {
        TestIo.input("id", "content-1");
        TestIo.output("title", "简述标题");

        ContentBriefAppDto dto = new ContentBriefAppDto("content-1", "简述标题", "NOTE", "DRAFT");
        assertEquals("content-1", dto.getId());
        assertEquals("简述标题", dto.getTitle());
        assertEquals("NOTE", dto.getType());
        assertEquals("DRAFT", dto.getStatus());
    }

    @Test
    void dto_shouldCoverContentHighlightAppDto() {
        TestIo.input("title", "<em>高亮</em>标题");
        TestIo.output("body", "正文<em>高亮</em>");

        ContentHighlightAppDto dto = new ContentHighlightAppDto("<em>高亮</em>标题", "<em>高亮</em>摘要",
                "正文<em>高亮</em>", "附件<em>高亮</em>");
        assertEquals("<em>高亮</em>标题", dto.getTitle());
        assertEquals("<em>高亮</em>摘要", dto.getSummary());
        assertEquals("正文<em>高亮</em>", dto.getBody());
        assertEquals("附件<em>高亮</em>", dto.getAttachmentText());
    }

    @Test
    void dto_shouldCoverCurrentUserNotFoundAppException() {
        TestIo.input("exception", CurrentUserNotFoundAppException.class.getSimpleName());

        CurrentUserNotFoundAppException ex = new CurrentUserNotFoundAppException();
        assertNotNull(ex.getMessage());
        assertTrue(ex.getMessage().contains("当前用户"));
    }

    // ==================== test helpers ====================

    private static ContentDomainAggregate content(String id, String ownerId, String title,
            ContentStatusDomainEnum status, VisibilityDomainEnum visibility) {
        return new ContentDomainAggregate(new ContentIdDomainValueObj(id), ownerId, ContentTypeDomainEnum.NOTE, title,
                "摘要", "MARKDOWN", "正文", status, visibility, null, List.of("tag-1"));
    }

    // ==================== in-memory fakes ====================

    private static class InMemoryContentRepository implements ContentRepositoryDomainRepository {

        /** 最近一次公开分页收到的排序策略（测试断言用）。 */
        private ContentSortDomainEnum lastPublicSort;

        /** 最近一次公开分页收到的登录用户标识（测试断言用）。 */
        private String lastPublicReaderId;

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
            lastPublicSort = sort;
            lastPublicReaderId = readerId;
            List<ContentDomainAggregate> filtered = store.values().stream()
                    .filter(it -> it.getVisibility() == VisibilityDomainEnum.PUBLIC)
                    .filter(it -> it.getStatus() == ContentStatusDomainEnum.PUBLISHED)
                    .filter(it -> keyword == null || it.getTitle().contains(keyword))
                    .filter(it -> type == null || it.getType().name().equals(type))
                    .filter(it -> tagIds == null || tagIds.isEmpty()
                            || it.getTagIds().stream().anyMatch(tagIds::contains)).toList();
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
                            return asc ? Long.compare(a.getSizeBytes(), b.getSizeBytes())
                                    : Long.compare(b.getSizeBytes(), a.getSizeBytes());
                        }
                        return asc ? a.getCreatedAt().compareTo(b.getCreatedAt())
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
            store.put(id, new ContentAttachmentDomainValueObj(origin.getId(), origin.getContentId(),
                    origin.getObjectKey(), origin.getFileName(), origin.getMimeType(), origin.getSizeBytes(),
                    origin.getKind(), origin.getWidth(), origin.getHeight(), origin.getExtractedText(),
                    origin.getCreatedAt(), Boolean.TRUE, archivedAt, purgeAt));
        }

        @Override
        public void restoreById(String id) {
            ContentAttachmentDomainValueObj origin = store.get(id);
            if (origin == null) {
                return;
            }
            store.put(id, new ContentAttachmentDomainValueObj(origin.getId(), origin.getContentId(),
                    origin.getObjectKey(), origin.getFileName(), origin.getMimeType(), origin.getSizeBytes(),
                    origin.getKind(), origin.getWidth(), origin.getHeight(), origin.getExtractedText(),
                    origin.getCreatedAt(), Boolean.FALSE, null, null));
        }

        @Override
        public List<ContentAttachmentDomainValueObj> findAll() {
            return List.copyOf(store.values());
        }

        @Override
        public List<ContentAttachmentDomainValueObj> findPurgeDue(LocalDateTime before) {
            return store.values().stream().filter(it -> Boolean.TRUE.equals(it.getArchived())
                    && it.getPurgeAt() != null && !it.getPurgeAt().isAfter(before)).toList();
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

    // ==================== stub ports ====================

    private static class StubTagQueryPort implements TagQueryPortDomainPort {

        private final Map<String, TagInfoDomainValueObj> tagStore;

        StubTagQueryPort(Map<String, TagInfoDomainValueObj> tagStore) {
            this.tagStore = tagStore;
        }

        @Override
        public List<TagInfoDomainValueObj> findByIds(List<String> ids) {
            return ids.stream().map(tagStore::get).filter(Objects::nonNull).toList();
        }

        @Override
        public List<TagCategoryNodeDomainValueObj> findTagTree() {
            return List.of(new TagCategoryNodeDomainValueObj("cat-1", "工作类别", null, 1, null, List.of(),
                    List.of(tagStore.get("tag-1"))));
        }
    }

    private static class StubObjectStoragePort implements ContentObjectStoragePortDomainPort {

        private boolean throwOnDelete;

        @Override
        public void putObject(String objectKey, InputStream inputStream, long size, String contentType) {
            // 无操作
        }

        @Override
        public void deleteObject(String objectKey) {
            if (throwOnDelete) {
                throw new RuntimeException("delete failed");
            }
        }

        @Override
        public String presignedGetUrl(String objectKey) {
            return "https://storage.local/" + objectKey;
        }

        @Override
        public InputStream getObject(String objectKey) {
            return new ByteArrayInputStream("binary".getBytes());
        }

        @Override
        public String buildAttachmentProxyUrl(String contentId, String attachmentId) {
            return "/content/" + contentId + "/attachments/" + attachmentId + "/raw";
        }
    }

    private static class StubContentIndexPort implements ContentIndexPortDomainPort {

        private boolean throwOnSearch;

        private boolean throwOnIndex;

        private ContentSearchOutcomeDomainValueObj searchOutcome = new ContentSearchOutcomeDomainValueObj(List.of(), 0);

        @Override
        public void index(ContentIndexEntryDomainValueObj entry) {
            if (throwOnIndex) {
                throw new RuntimeException("index unavailable");
            }
        }

        @Override
        public void delete(String contentId) {
            // 无操作
        }

        @Override
        public ContentSearchOutcomeDomainValueObj search(ContentSearchCriteriaDomainValueObj criteria) {
            if (throwOnSearch) {
                throw new RuntimeException("search unavailable");
            }
            return searchOutcome;
        }
    }

    private static class StubTextExtractionPort implements TextExtractionPortDomainPort {

        @Override
        public String extractText(InputStream inputStream, String mimeType) {
            return "提取的文本内容";
        }
    }

}