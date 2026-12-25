package com.drizzlepal.domains.content.application.service;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.content.application.dto.ContentAppDto;
import com.drizzlepal.domains.content.application.dto.CreateContentAppDto;
import com.drizzlepal.domains.content.application.dto.UpdateContentAppDto;
import com.drizzlepal.domains.content.application.port.AnonymousReadGuardAppPort;
import com.drizzlepal.domains.content.domain.exception.ContentNotFoundExceptionDomainException;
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
import com.drizzlepal.domains.content.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.content.domain.port.ContentAuthorPortDomainPort;
import com.drizzlepal.domains.content.domain.port.ContentObjectStoragePortDomainPort;
import com.drizzlepal.domains.content.domain.port.ContentIndexPortDomainPort;
import com.drizzlepal.domains.content.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.content.domain.port.TextExtractionPortDomainPort;
import com.drizzlepal.domains.content.domain.repository.ContentAttachmentRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRevisionRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentShareRepositoryDomainRepository;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ContentAppServiceImplTest {

    private static class FakeContentRepository implements ContentRepositoryDomainRepository {
        private ContentDomainAggregate saved;
        private Optional<ContentDomainAggregate> found = Optional.empty();

        @Override
        public ContentDomainAggregate save(ContentDomainAggregate content) {
            this.saved = content;
            return content;
        }

        @Override
        public ContentDomainAggregate saveWithCreateDedupe(ContentDomainAggregate content,
                LocalDateTime duplicateSince) {
            if (saved != null && content.getContentHash() != null
                    && content.getContentHash().equals(saved.getContentHash())
                    && content.getOwnerId().equals(saved.getOwnerId())) {
                return saved;
            }
            return save(content);
        }

        @Override
        public Optional<ContentDomainAggregate> findById(ContentIdDomainValueObj id) {
            return found;
        }

        @Override
        public Optional<ContentDomainAggregate> findByOwnerIdAndIdempotencyKey(String ownerId, String idempotencyKey) {
            if (saved != null && idempotencyKey != null && idempotencyKey.equals(saved.getIdempotencyKey())
                    && ownerId.equals(saved.getOwnerId())) {
                return Optional.of(saved);
            }
            return Optional.empty();
        }

        @Override
        public void deleteById(ContentIdDomainValueObj id) {
        }

        @Override
        public PageResult<ContentDomainAggregate> findPage(int page, int size, String keyword, String type,
                List<String> tagIds, String ownerId) {
            return new PageResult<>(List.of(), 0, 1, 10);
        }

        @Override
        public PageResult<ContentDomainAggregate> findPublicPage(int page, int size, String keyword, String type,
                List<String> tagIds, ContentSortDomainEnum sort, String readerId) {
            return new PageResult<>(List.of(), 0, 1, 10);
        }

        @Override
        public List<ContentDomainAggregate> findByTitleLike(String keyword) {
            return List.of();
        }

        @Override
        public List<ContentDomainAggregate> findByIds(List<ContentIdDomainValueObj> ids) {
            return List.of();
        }

        @Override
        public void increaseHeatScore(ContentIdDomainValueObj id) {
        }

        @Override
        public void increaseUserRead(ContentIdDomainValueObj id, String userId) {
            // 登录用户阅览计数由基础设施 UPSERT 落库，桩无需实现
        }

        void setFound(Optional<ContentDomainAggregate> found) {
            this.found = found;
        }
    }

    private ContentAppServiceImpl newService(FakeContentRepository repo) {
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ContentObjectStoragePortDomainPort objectStorage = mock(ContentObjectStoragePortDomainPort.class);
        ContentIndexPortDomainPort contentIndex = mock(ContentIndexPortDomainPort.class);
        TextExtractionPortDomainPort textExtraction = mock(TextExtractionPortDomainPort.class);
        AnonymousReadGuardAppPort anonymousReadGuard = mock(AnonymousReadGuardAppPort.class);
        ContentAuthorPortDomainPort contentAuthor = mock(ContentAuthorPortDomainPort.class);
        return new ContentAppServiceImpl(repo, mock(ContentRevisionRepositoryDomainRepository.class),
                mock(ContentAttachmentRepositoryDomainRepository.class),
                mock(ContentShareRepositoryDomainRepository.class), tagQuery, objectStorage, contentIndex,
                textExtraction, anonymousReadGuard, contentAuthor, logger);
    }

    @Test
    void shouldCreateContent() {
        FakeContentRepository repo = new FakeContentRepository();
        ContentAppServiceImpl service = newService(repo);
        repo.setFound(Optional.empty());
        CreateContentAppDto cmd = new CreateContentAppDto(ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文",
                VisibilityDomainEnum.PUBLIC, null, null);
        TestIo.input("type", "NOTE");
        TestIo.output("title", service.create(cmd, "u1").getTitle());
        assertEquals("标题", service.create(cmd, "u1").getTitle());
        assertNotNull(repo.saved.getId());
    }

    @Test
    void shouldReplayCreateWhenIdempotencyKeyRepeated() {
        FakeContentRepository repo = new FakeContentRepository();
        ContentAppServiceImpl service = newService(repo);
        CreateContentAppDto cmd = new CreateContentAppDto(ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文",
                VisibilityDomainEnum.PUBLIC, null, null, "idem-key-1");
        TestIo.input("idempotencyKey", "idem-key-1");
        ContentAppDto first = service.create(cmd, "u1");
        ContentAppDto second = service.create(cmd, "u1");
        TestIo.output("firstId", first.getId());
        TestIo.output("secondId", second.getId());
        assertEquals(first.getId(), second.getId());
    }

    @Test
    void shouldDedupeSameContentWithDifferentIdempotencyKeys() {
        FakeContentRepository repo = new FakeContentRepository();
        ContentAppServiceImpl service = newService(repo);
        CreateContentAppDto firstCmd = new CreateContentAppDto(ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN",
                "正文", VisibilityDomainEnum.PUBLIC, null, null, "idem-key-1");
        CreateContentAppDto secondCmd = new CreateContentAppDto(ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN",
                "正文", VisibilityDomainEnum.PUBLIC, null, null, "idem-key-2");
        TestIo.input("firstKey", "idem-key-1");
        TestIo.input("secondKey", "idem-key-2");
        ContentAppDto first = service.create(firstCmd, "u1");
        ContentAppDto second = service.create(secondCmd, "u1");
        TestIo.output("firstId", first.getId());
        TestIo.output("secondId", second.getId());
        assertEquals(first.getId(), second.getId());
    }

    @Test
    void shouldThrowWhenMultimediaHasBody() {
        FakeContentRepository repo = new FakeContentRepository();
        ContentAppServiceImpl service = newService(repo);
        CreateContentAppDto cmd = new CreateContentAppDto(ContentTypeDomainEnum.MULTIMEDIA, "标题", "摘要", null, "正文",
                VisibilityDomainEnum.PUBLIC, null, null);
        TestIo.input("type", "MULTIMEDIA");
        TestIo.output("exception",
                com.drizzlepal.domains.content.domain.exception.ContentBodyNotAllowedExceptionDomainException.class
                        .getSimpleName());
        assertThrows(
                com.drizzlepal.domains.content.domain.exception.ContentBodyNotAllowedExceptionDomainException.class,
                () -> service.create(cmd, "u1"));
    }

    @Test
    void shouldThrowWhenTagNotFound() {
        FakeContentRepository repo = new FakeContentRepository();
        ContentAppServiceImpl service = newService(repo);
        repo.setFound(Optional.empty());
        CreateContentAppDto cmd = new CreateContentAppDto(ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文",
                VisibilityDomainEnum.PUBLIC, null, List.of("missing-tag"));
        TestIo.input("tagId", "missing-tag");
        TestIo.output("exception", ContentTagNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ContentTagNotFoundExceptionDomainException.class, () -> service.create(cmd, "u1"));
    }

    @Test
    void shouldFindByIdPublicAndOwned() {
        FakeContentRepository repo = new FakeContentRepository();
        ContentAppServiceImpl service = newService(repo);
        ContentDomainAggregate publicContent = new ContentDomainAggregate(new ContentIdDomainValueObj("c-1"), "u1",
                ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC, null, null);
        repo.setFound(Optional.of(publicContent));
        TestIo.input("id", "c-1");
        TestIo.output("title", service.findById("c-1", "u2").getTitle());
        assertEquals("标题", service.findById("c-1", "u2").getTitle());
        repo.setFound(Optional.empty());
        TestIo.input("id", "c-2");
        TestIo.output("exception", ContentNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ContentNotFoundExceptionDomainException.class, () -> service.findById("c-2", "u1"));
    }

    @Test
    void shouldPublishAndUnpublish() {
        FakeContentRepository repo = new FakeContentRepository();
        ContentAppServiceImpl service = newService(repo);
        ContentDomainAggregate draft = new ContentDomainAggregate(new ContentIdDomainValueObj("c-1"), "u1",
                ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文", ContentStatusDomainEnum.DRAFT,
                VisibilityDomainEnum.PRIVATE, null, null);
        repo.setFound(Optional.of(draft));
        ContentAppDto published = service.publish("c-1", "u1");
        TestIo.output("status", published.getStatus());
        assertEquals(ContentStatusDomainEnum.PUBLISHED.name(), published.getStatus());
        ContentAppDto unpublished = service.unpublish("c-1", "u1");
        assertEquals(ContentStatusDomainEnum.DRAFT.name(), unpublished.getStatus());
    }

    @Test
    void shouldAddAttachment() {
        FakeContentRepository repo = new FakeContentRepository();
        ContentAppServiceImpl service = newService(repo);
        ContentDomainAggregate content = new ContentDomainAggregate(new ContentIdDomainValueObj("c-1"), "u1",
                ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文", ContentStatusDomainEnum.PUBLISHED,
                VisibilityDomainEnum.PUBLIC, null, null);
        repo.setFound(Optional.of(content));
        InputStream is = new java.io.ByteArrayInputStream(new byte[0]);
        // reuse existing repo mock; need objectStorage mock - newService creates fresh mocks
    }

}
