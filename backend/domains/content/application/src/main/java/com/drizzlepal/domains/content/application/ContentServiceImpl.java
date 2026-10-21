package com.drizzlepal.domains.content.application;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.drizzlepal.domains.auth.api.AuthConstants;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.content.application.authorization.ContentAuthorizationPort;
import com.drizzlepal.domains.content.application.command.CreateContentCommand;
import com.drizzlepal.domains.content.application.command.UpdateContentCommand;
import com.drizzlepal.domains.content.application.query.ContentQuery;
import com.drizzlepal.domains.content.application.result.AttachmentResult;
import com.drizzlepal.domains.content.application.result.ContentHighlightResult;
import com.drizzlepal.domains.content.application.result.ContentResult;
import com.drizzlepal.domains.content.application.result.RevisionResult;
import com.drizzlepal.domains.content.application.result.ShareResult;
import com.drizzlepal.domains.content.domain.exception.ContentAttachmentNotFoundException;
import com.drizzlepal.domains.content.domain.exception.ContentBodyNotAllowedException;
import com.drizzlepal.domains.content.domain.exception.ContentNotBelongToUserException;
import com.drizzlepal.domains.content.domain.exception.ContentNotFoundException;
import com.drizzlepal.domains.content.domain.exception.ContentNotPublishedException;
import com.drizzlepal.domains.content.domain.exception.ContentRevisionNotFoundException;
import com.drizzlepal.domains.content.domain.exception.ContentShareExpiredException;
import com.drizzlepal.domains.content.domain.exception.ContentShareNotFoundException;
import com.drizzlepal.domains.content.domain.exception.ContentTagNotFoundException;
import com.drizzlepal.domains.content.domain.model.aggregate.Content;
import com.drizzlepal.domains.content.domain.model.enums.ContentAttachmentKind;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatus;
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
import com.drizzlepal.domains.common.application.service.AbstractApplicationService;

public class ContentServiceImpl extends AbstractApplicationService implements ContentService {

    private static final String SHARE_PATH = "/api/public/share/";

    private static final int SHARE_DAYS = 30;

    private final ContentRepository contentRepository;
    private final ContentRevisionRepository revisionRepository;
    private final ContentAttachmentRepository attachmentRepository;
    private final ContentShareRepository shareRepository;
    private final ContentQuery contentQuery;
    private final TagQueryPort tagQueryPort;
    private final ObjectStoragePort objectStoragePort;
    private final ContentIndexPort contentIndexPort;
    private final TextExtractionPort textExtractionPort;
    private final ContentAuthorizationPort authorizationPort;
    private final ContentAuthorPort contentAuthorPort;
    private final DomainLogger domainLogger;

    /**
     * 构造内容应用服务。
     *
     * @param contentRepository
     *        内容仓储
     * @param revisionRepository
     *        版本仓储
     * @param attachmentRepository
     *        附件仓储
     * @param shareRepository
     *        分享仓储
     * @param contentQuery
     *        内容查询
     * @param tagQueryPort
     *        标签查询端口
     * @param objectStoragePort
     *        对象存储端口
     * @param contentIndexPort
     *        内容索引端口
     * @param textExtractionPort
     *        文本提取端口
     * @param authorizationPort
     *        授权端口（匿名公开只读权限判定）
     * @param contentAuthorPort
     *        内容作者展示名端口（公开口径内容标注作者）
     * @param domainLogger
     *        领域日志
     */
    public ContentServiceImpl(ContentRepository contentRepository, ContentRevisionRepository revisionRepository,
            ContentAttachmentRepository attachmentRepository, ContentShareRepository shareRepository,
            ContentQuery contentQuery, TagQueryPort tagQueryPort, ObjectStoragePort objectStoragePort,
            ContentIndexPort contentIndexPort, TextExtractionPort textExtractionPort,
            ContentAuthorizationPort authorizationPort, ContentAuthorPort contentAuthorPort,
            DomainLogger domainLogger) {
        this.contentRepository = contentRepository;
        this.revisionRepository = revisionRepository;
        this.attachmentRepository = attachmentRepository;
        this.shareRepository = shareRepository;
        this.contentQuery = contentQuery;
        this.tagQueryPort = tagQueryPort;
        this.objectStoragePort = objectStoragePort;
        this.contentIndexPort = contentIndexPort;
        this.textExtractionPort = textExtractionPort;
        this.authorizationPort = authorizationPort;
        this.contentAuthorPort = contentAuthorPort;
        this.domainLogger = domainLogger;
    }

    @Override
    public ContentResult create(CreateContentCommand command, String ownerId) {
        validateBodyCapability(command.getType(), command.getBodyFormat(), command.getBody());
        List<TagInfo> tags = resolveRequiredTags(command.getTagIds());
        Content content = new Content(new ContentId(UUID.randomUUID().toString()), ownerId, command.getType(),
                command.getTitle(), command.getSummary(), command.getBodyFormat(), command.getBody(), null,
                command.getVisibility(), command.getCoverObjectKey(), command.getTagIds());
        content = contentRepository.save(content);
        snapshotCurrent(content, "初始创建", ownerId);
        indexContent(content);
        domainLogger.operation("创建内容 contentId={} ownerId={} title={}", content.getId().getValue(),
                content.getOwnerId(), content.getTitle());
        return toResult(content, toTagIndex(tags), List.of());
    }

    @Override
    public ContentResult update(UpdateContentCommand command, String ownerId) {
        validateBodyCapability(command.getType(), command.getBodyFormat(), command.getBody());
        List<TagInfo> tags = resolveRequiredTags(command.getTagIds());
        Content content = requireOwnedContent(command.getId(), ownerId);
        snapshotCurrent(content, command.getChangeNote(), ownerId);
        content.setType(command.getType());
        content.setTitle(command.getTitle());
        content.setSummary(command.getSummary());
        content.setBodyFormat(command.getBodyFormat());
        content.setBody(command.getBody());
        content.setVisibility(command.getVisibility());
        content.setCoverObjectKey(command.getCoverObjectKey());
        content.setTagIds(command.getTagIds());
        content = contentRepository.save(content);
        indexContent(content);
        domainLogger.operation("更新内容 contentId={} ownerId={} title={}", content.getId().getValue(),
                content.getOwnerId(), content.getTitle());
        return toResult(content, toTagIndex(tags), List.of());
    }

    @Override
    public ContentResult findById(String id, String ownerId) {
        if (AuthConstants.ANONYMOUS_USER_ID.equals(ownerId)) {
            ensureAnonymousReadGranted(ownerId);
            return detailWithAuthor(requirePublicContent(id));
        }
        Content content = contentRepository.findById(new ContentId(id)).orElse(null);
        if (content != null && content.getStatus() == ContentStatus.PUBLISHED
                && content.getVisibility() == Visibility.PUBLIC) {
            // 公开内容（PUBLISHED + PUBLIC）对登录用户开放只读，属主之外也可访问
            return detailWithAuthor(content);
        }
        return detailWithAuthor(requireOwnedContent(id, ownerId));
    }

    @Override
    public PageResult<ContentResult> page(int page, int size, String keyword, String type, List<String> tagIds,
            String ownerId) {
        if (AuthConstants.ANONYMOUS_USER_ID.equals(ownerId)) {
            ensureAnonymousReadGranted(ownerId);
            return contentDetailPage(contentQuery.findPublicPage(page, size, keyword, type, tagIds));
        }
        PageResult<Content> result = contentQuery.findPage(page, size, keyword, type, tagIds, ownerId);
        return contentDetailPage(result);
    }

    /**
     * 全站公开内容分页（PUBLISHED + PUBLIC），登录与匿名口径一致，供博客首页信息流使用。
     *
     * @param page
     *        页码
     * @param size
     *        每页大小
     * @param keyword
     *        关键字
     * @param type
     *        内容类型
     * @param tagIds
     *        标签 ID 列表
     * @return 公开内容分页结果（含作者展示名）
     */
    @Override
    public PageResult<ContentResult> publicPage(int page, int size, String keyword, String type, List<String> tagIds) {
        return enrichWithAuthor(contentDetailPage(contentQuery.findPublicPage(page, size, keyword, type, tagIds)));
    }

    /**
     * 全站公开内容检索（与 {@link #publicPage} 同口径），优先全文索引，带标签时回退数据库连表。
     *
     * @param page
     *        页码
     * @param size
     *        每页大小
     * @param keyword
     *        关键字
     * @param type
     *        内容类型
     * @param tagIds
     *        标签 ID 列表
     * @return 公开内容检索结果（含作者展示名）
     */
    @Override
    public PageResult<ContentResult> publicSearch(int page, int size, String keyword, String type,
            List<String> tagIds) {
        if (tagIds != null && !tagIds.isEmpty()) {
            return publicPage(page, size, keyword, type, tagIds);
        }
        try {
            return enrichWithAuthor(searchFromIndex(page, size, keyword, type, null, true));
        } catch (RuntimeException e) {
            domainLogger.warn("公开全文检索失败，降级为公开分页 keyword={} error={}", keyword, e.getMessage());
            return publicPage(page, size, keyword, type, tagIds);
        }
    }

    @Override
    public PageResult<ContentResult> search(int page, int size, String keyword, String type, List<String> tagIds,
            String ownerId) {
        if (AuthConstants.ANONYMOUS_USER_ID.equals(ownerId)) {
            ensureAnonymousReadGranted(ownerId);
            if (tagIds != null && !tagIds.isEmpty()) {
                // 标签过滤依赖 content_tag 关联表，走数据库
                return page(page, size, keyword, type, tagIds, ownerId);
            }
            try {
                return searchFromIndex(page, size, keyword, type, ownerId, true);
            } catch (RuntimeException e) {
                domainLogger.warn("匿名全文检索失败，降级为公开分页 keyword={} error={}", keyword, e.getMessage());
                return page(page, size, keyword, type, tagIds, ownerId);
            }
        }
        if (tagIds != null && !tagIds.isEmpty()) {
            return page(page, size, keyword, type, tagIds, ownerId);
        }
        if (keyword == null || keyword.isBlank()) {
            return page(page, size, null, type, null, ownerId);
        }
        try {
            return searchFromIndex(page, size, keyword, type, ownerId);
        } catch (RuntimeException e) {
            domainLogger.warn("全文检索失败，降级为数据库模糊查询 keyword={} error={}", keyword, e.getMessage());
            return page(page, size, keyword, type, null, ownerId);
        }
    }

    @Override
    public int reindexAll(String operatorId) {
        authorizationPort.ensureResourceGranted(operatorId, ContentAuthorizationPort.RESOURCE_INDEX_REBUILD);
        int page = 1;
        int size = 100;
        int indexed = 0;
        int failed = 0;
        PageResult<Content> batch;
        // 全库逻辑分页（不按属主过滤），把所有内容重建进索引；文档仍带 status/visibility，
        // 检索端按语义过滤（属主检索不加归属过滤条件之外的字段，匿名检索加 PUBLIC 过滤）。
        do {
            batch = contentQuery.findPage(page, size, null, null, null, null);
            for (Content content : batch.getRecords()) {
                try {
                    contentIndexPort.index(toIndexEntry(content));
                    indexed++;
                } catch (RuntimeException e) {
                    failed++;
                    domainLogger.warn("内容索引重建失败 contentId={} error={}", content.getId().getValue(),
                            e.getMessage());
                }
            }
            page++;
        } while (batch.getRecords().size() == size);
        domainLogger.operation("内容索引全量重建 operatorId={} indexed={} failed={}", operatorId, indexed, failed);
        return indexed;
    }

    @Override
    public void delete(String id, String ownerId) {
        Content content = requireOwnedContent(id, ownerId);
        contentRepository.deleteById(content.getId());
        removeIndex(id);
        domainLogger.operation("删除内容 contentId={} ownerId={}", content.getId().getValue(), content.getOwnerId());
    }

    @Override
    public List<AttachmentResult> listAttachments(String contentId, String ownerId) {
        requireOwnedContent(contentId, ownerId);
        return attachmentRepository.findByContentId(contentId).stream().map(this::toAttachmentResult).toList();
    }

    @Override
    public AttachmentResult addAttachment(String contentId, String ownerId, String fileName, String contentType,
            long size, InputStream inputStream) {
        Content content = requireOwnedContent(contentId, ownerId);
        String objectKey = objectKey(contentId, fileName);
        byte[] fileBytes;
        try {
            fileBytes = inputStream.readAllBytes();
        } catch (Exception e) {
            throw new RuntimeException("读取附件内容失败", e);
        }
        objectStoragePort.putObject(objectKey, new java.io.ByteArrayInputStream(fileBytes), size, contentType);
        ContentAttachmentKind kind = resolveKind(contentType);
        String extractedText = null;
        if (kind == ContentAttachmentKind.DOCUMENT) {
            extractedText = textExtractionPort.extractText(new java.io.ByteArrayInputStream(fileBytes), contentType);
        }
        ContentAttachment attachment = new ContentAttachment(UUID.randomUUID().toString(), contentId, objectKey,
                fileName, contentType, size, kind, null, null, extractedText, LocalDateTime.now(), false, null, null);
        attachment = attachmentRepository.save(attachment);
        reindexContent(content);
        domainLogger.operation("上传内容附件 contentId={} attachmentId={} fileName={} size={}", contentId, attachment.getId(),
                fileName, size);
        return toAttachmentResult(attachment);
    }

    @Override
    public String getAttachmentUrl(String contentId, String attachmentId, String ownerId) {
        requireOwnedContent(contentId, ownerId);
        ContentAttachment attachment = requireAttachment(contentId, attachmentId);
        return objectStoragePort.presignedGetUrl(attachment.getObjectKey());
    }

    @Override
    public String getAttachmentViewUrl(String contentId, String attachmentId, String readerId) {
        Content content = contentRepository.findById(new ContentId(contentId))
                .orElseThrow(() -> new ContentNotFoundException(contentId));
        boolean publicReadable = ContentStatus.PUBLISHED.equals(content.getStatus())
                && Visibility.PUBLIC.equals(content.getVisibility());
        if (!publicReadable) {
            // 非公开内容维持属主口径：匿名读者一律按不属于当前用户拒绝
            requireOwnedContent(contentId, readerId);
        }
        ContentAttachment attachment = requireAttachment(contentId, attachmentId);
        return objectStoragePort.presignedGetUrl(attachment.getObjectKey());
    }

    @Override
    public void deleteAttachment(String contentId, String attachmentId, String ownerId) {
        archiveAttachment(contentId, attachmentId, ownerId);
    }

    @Override
    public void archiveAttachment(String contentId, String attachmentId, String ownerId) {
        requireOwnedContent(contentId, ownerId);
        ContentAttachment attachment = requireAttachment(contentId, attachmentId);
        if (Boolean.TRUE.equals(attachment.getArchived())) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        attachmentRepository.archiveById(attachmentId, now, now.plusDays(30));
        domainLogger.operation("归档内容附件 contentId={} attachmentId={} purgeAt={}", contentId, attachmentId,
                now.plusDays(30));
    }

    @Override
    public void restoreAttachment(String contentId, String attachmentId, String ownerId) {
        requireOwnedContent(contentId, ownerId);
        ContentAttachment attachment = requireAttachment(contentId, attachmentId);
        if (!Boolean.TRUE.equals(attachment.getArchived())) {
            return;
        }
        attachmentRepository.restoreById(attachmentId);
        domainLogger.operation("恢复内容附件 contentId={} attachmentId={}", contentId, attachmentId);
    }

    @Override
    public void purgeAttachment(String contentId, String attachmentId, String ownerId) {
        requireOwnedContent(contentId, ownerId);
        ContentAttachment attachment = requireAttachment(contentId, attachmentId);
        try {
            objectStoragePort.deleteObject(attachment.getObjectKey());
        } catch (RuntimeException e) {
            domainLogger.warn("彻底删除对象存储文件失败 objectKey={} error={}", attachment.getObjectKey(), e.getMessage());
        }
        attachmentRepository.deleteById(attachmentId);
        domainLogger.operation("彻底删除内容附件 contentId={} attachmentId={}", contentId, attachmentId);
    }

    @Override
    public PageResult<AttachmentResult> listAttachments(int page, int size, String keyword, String kind,
            Boolean archived, String sortBy, boolean asc, String ownerId) {
        // 管理端口径：列出全部附件（含归档），支持关键字（文件名/内容标题）与类型/归档筛选、排序
        List<String> contentIds = null;
        if (keyword != null && !keyword.isBlank()) {
            // 查出标题命中的内容 ID，与文件名关键字共同作为 OR 筛选条件
            List<Content> titleMatched = contentQuery.findByTitleLike(keyword);
            contentIds = titleMatched.stream().map(Content::getId).map(ContentId::getValue).toList();
        }
        PageResult<ContentAttachment> attachmentPage = attachmentRepository.findPage(page, size, keyword, kind,
                archived, contentIds, sortBy, asc);
        List<ContentAttachment> attachments = attachmentPage.getRecords();
        // 批量查关联内容标题
        List<String> attachmentContentIds = attachments.stream().map(ContentAttachment::getContentId).toList();
        List<Content> contents = contentQuery.findByIds(
                attachmentContentIds.stream().map(ContentId::new).toList());
        Map<String, String> titleMap = contents.stream()
                .collect(Collectors.toMap(c -> c.getId().getValue(), Content::getTitle, (a, b) -> a));
        List<AttachmentResult> results = attachments.stream().map(a -> {
            String contentTitle = titleMap.get(a.getContentId());
            // 对象存储预签名失败不应拖垮附件列表：降级为空链接
            String url;
            try {
                url = objectStoragePort.presignedGetUrl(a.getObjectKey());
            } catch (Exception e) {
                domainLogger.warn("生成对象存储预签名链接失败 attachmentId={} objectKey={} error={}",
                        a.getId(), a.getObjectKey(), e.getMessage());
                url = null;
            }
            return new AttachmentResult(a.getId(), a.getContentId(), a.getFileName(), a.getMimeType(),
                    a.getSizeBytes(), a.getKind().name(), url, a.getArchived(), a.getArchivedAt(),
                    a.getPurgeAt(), a.getCreatedAt(), contentTitle);
        }).toList();
        return new PageResult<>(results, attachmentPage.getTotal(), attachmentPage.getPage(),
                attachmentPage.getSize());
    }

    @Override
    public int purgeArchivedAttachments() {
        LocalDateTime now = LocalDateTime.now();
        List<ContentAttachment> due = attachmentRepository.findPurgeDue(now);
        int count = 0;
        for (ContentAttachment attachment : due) {
            try {
                objectStoragePort.deleteObject(attachment.getObjectKey());
            } catch (RuntimeException e) {
                domainLogger.warn("定时清理对象存储文件失败 objectKey={} error={}", attachment.getObjectKey(), e.getMessage());
                continue;
            }
            attachmentRepository.deleteById(attachment.getId());
            domainLogger.operation("定时清理归档附件 attachmentId={} objectKey={}", attachment.getId(),
                    attachment.getObjectKey());
            count++;
        }
        return count;
    }

    @Override
    public List<RevisionResult> listRevisions(String contentId, String ownerId) {
        requireOwnedContent(contentId, ownerId);
        return revisionRepository.findByContentId(contentId).stream().map(this::toRevisionResult).toList();
    }

    @Override
    public RevisionResult getRevision(String contentId, int revNo, String ownerId) {
        requireOwnedContent(contentId, ownerId);
        return toRevisionResult(requireRevision(contentId, revNo));
    }

    @Override
    public ContentResult revert(String contentId, int revNo, String ownerId) {
        Content content = requireOwnedContent(contentId, ownerId);
        ContentRevision revision = requireRevision(contentId, revNo);
        snapshotCurrent(content, "回滚到版本 " + revNo, ownerId);
        content.setTitle(revision.getTitle());
        content.setSummary(revision.getSummary());
        content.setBody(revision.getBody());
        content = contentRepository.save(content);
        indexContent(content);
        domainLogger.operation("回滚内容 contentId={} revNo={} ownerId={}", contentId, revNo, ownerId);
        return detailResult(content);
    }

    @Override
    public ContentResult publish(String id, String ownerId) {
        return applyTransition(id, ownerId, Content::publish, "发布");
    }

    @Override
    public ContentResult unpublish(String id, String ownerId) {
        return applyTransition(id, ownerId, Content::unpublish, "取消发布");
    }

    @Override
    public ContentResult archive(String id, String ownerId) {
        return applyTransition(id, ownerId, Content::archive, "归档");
    }

    @Override
    public ContentResult unarchive(String id, String ownerId) {
        return applyTransition(id, ownerId, Content::unarchive, "取消归档");
    }

    @Override
    public ShareResult createShare(String contentId, String ownerId) {
        Content content = requireOwnedContent(contentId, ownerId);
        if (content.getStatus() != ContentStatus.PUBLISHED || content.getVisibility() != Visibility.PUBLIC) {
            throw new ContentNotPublishedException(contentId);
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        ContentShare share = shareRepository.save(
                new ContentShare(token, contentId, LocalDateTime.now().plusDays(SHARE_DAYS), LocalDateTime.now()));
        domainLogger.operation("创建内容分享 contentId={} token={} expiresAt={}", contentId, token, share.getExpiresAt());
        return new ShareResult(share.getToken(), share.getContentId(), share.getExpiresAt(), SHARE_PATH + token);
    }

    @Override
    public ContentResult getSharedContent(String token) {
        ContentShare share = shareRepository.findByToken(token)
                .orElseThrow(() -> new ContentShareNotFoundException(token));
        if (share.isExpired()) {
            throw new ContentShareExpiredException(token);
        }
        Content content = contentRepository.findById(new ContentId(share.getContentId()))
                .filter(c -> c.getStatus() == ContentStatus.PUBLISHED)
                .orElseThrow(() -> new ContentShareNotFoundException(token));
        return detailWithAuthor(content);
    }

    @Override
    public List<TagCategoryNode> getTagTree() {
        return tagQueryPort.findTagTree();
    }

    private PageResult<ContentResult> searchFromIndex(int page, int size, String keyword, String type, String ownerId) {
        return searchFromIndex(page, size, keyword, type, ownerId, false);
    }

    private PageResult<ContentResult> searchFromIndex(int page, int size, String keyword, String type, String ownerId,
            boolean publicOnly) {
        ContentSearchOutcome outcome = contentIndexPort
                .search(new ContentSearchCriteria(keyword, ownerId, type, page, size, publicOnly));
        List<ContentId> ids = outcome.getContentIds().stream().map(ContentId::new).toList();
        Map<String, Content> contentMap = contentQuery.findByIds(ids).stream()
                .collect(Collectors.toMap(c -> c.getId().getValue(), Function.identity()));
        List<Content> ordered = outcome.getContentIds().stream().map(contentMap::get).filter(Objects::nonNull).toList();
        Map<String, TagInfo> tagIndex = loadTagIndex(ordered.stream().flatMap(c -> c.getTagIds().stream()).toList());
        List<ContentResult> records = ordered.stream().map(c -> toResult(c, tagIndex, List.of(),
                toHighlightResult(outcome.getHighlights().get(c.getId().getValue())))).toList();
        return new PageResult<>(records, outcome.getTotal(), page, size);
    }

    /**
     * 校验正文与类型能力匹配：不支持正文的类型不得携带正文/格式；支持正文的类型格式必须在允许集内；
     * 正文必填的类型正文不能为空。
     *
     * @param type
     *        内容类型
     * @param bodyFormat
     *        请求的正文格式
     * @param body
     *        请求的正文内容
     */
    private void validateBodyCapability(com.drizzlepal.domains.content.domain.model.enums.ContentType type,
            String bodyFormat, String body) {
        boolean hasBody = body != null && !body.isBlank();
        boolean hasFormat = bodyFormat != null && !bodyFormat.isBlank();
        if (!type.allowsBody()) {
            if (hasBody || hasFormat) {
                throw new ContentBodyNotAllowedException(
                        String.format("%s 类型不支持文本正文，请勿携带 body/bodyFormat", type.name()));
            }
            return;
        }
        if (hasFormat && !type.getAllowedBodyFormats().contains(bodyFormat)) {
            throw new ContentBodyNotAllowedException(String.format(
                    "正文格式 %s 不在 %s 类型允许集 %s 内", bodyFormat, type.name(), type.getAllowedBodyFormats()));
        }
        if (type.requiresBody() && !hasBody) {
            throw new ContentBodyNotAllowedException(String.format("%s 类型正文必填", type.name()));
        }
    }

    private Content requireOwnedContent(String id, String ownerId) {
        Content content = contentRepository.findById(new ContentId(id))
                .orElseThrow(() -> new ContentNotFoundException(id));
        if (!content.getOwnerId().equals(ownerId)) {
            throw new ContentNotBelongToUserException(id);
        }
        return content;
    }

    /**
     * 匿名公开只读统一校验：经 auth 域 RBAC 判定匿名用户是否仍持有公开只读资源权限。
     *
     * @param ownerId
     *        当前 ownerId（匿名用户固定 ID）
     */
    private void ensureAnonymousReadGranted(String ownerId) {
        authorizationPort.ensureResourceGranted(ownerId, ContentAuthorizationPort.RESOURCE_PUBLIC_READ);
    }

    /**
     * 按公开可见语义读取内容（仅 PUBLISHED + PUBLIC，不按归属过滤）。
     *
     * @param id
     *        内容 ID
     * @return 公开可见的内容聚合
     */
    private Content requirePublicContent(String id) {
        return contentRepository.findById(new ContentId(id))
                .filter(c -> c.getStatus() == ContentStatus.PUBLISHED && c.getVisibility() == Visibility.PUBLIC)
                .orElseThrow(() -> new ContentNotFoundException(id));
    }

    /**
     * 把内容分页查询结果映射为详情级结果（统一补标签索引）。
     *
     * @param result
     *        内容聚合分页
     * @return 内容结果分页
     */
    private PageResult<ContentResult> contentDetailPage(PageResult<Content> result) {
        Map<String, TagInfo> tagIndex = loadTagIndex(
                result.getRecords().stream().flatMap(c -> c.getTagIds().stream()).toList());
        List<ContentResult> records = result.getRecords().stream().map(c -> toResult(c, tagIndex, List.of())).toList();
        return new PageResult<>(records, result.getTotal(), result.getPage(), result.getSize());
    }

    /**
     * 为内容结果分页批量补充作者展示名。
     *
     * @param result
     *        内容结果分页
     * @return 携带作者展示名的分页
     */
    private PageResult<ContentResult> enrichWithAuthor(PageResult<ContentResult> result) {
        List<String> ownerIds = result.getRecords().stream().map(ContentResult::getOwnerId).distinct().toList();
        if (ownerIds.isEmpty()) {
            return result;
        }
        Map<String, String> names = contentAuthorPort.displayNames(ownerIds);
        List<ContentResult> records = result.getRecords().stream()
                .map(r -> r.withAuthor(names.get(r.getOwnerId())))
                .toList();
        return new PageResult<>(records, result.getTotal(), result.getPage(), result.getSize());
    }

    /**
     * 取内容详情并携带作者展示名。
     *
     * @param content
     *        内容聚合
     * @return 携带作者展示名的详情
     */
    private ContentResult detailWithAuthor(Content content) {
        // 阅览自增热度：公开内容详情页每次命中均计入热度，供公开列表按热度排序。
        content.incrementHeatScore();
        contentRepository.save(content);
        String authorName = contentAuthorPort.displayNames(List.of(content.getOwnerId())).get(content.getOwnerId());
        return detailResult(content).withAuthor(authorName);
    }

    private ContentResult applyTransition(String id, String ownerId, java.util.function.Consumer<Content> transition,
            String action) {
        Content content = requireOwnedContent(id, ownerId);
        transition.accept(content);
        content = contentRepository.save(content);
        indexContent(content);
        domainLogger.operation("{}内容 contentId={} ownerId={} status={}", action, content.getId().getValue(), ownerId,
                content.getStatus().name());
        return detailResult(content);
    }

    private ContentAttachment requireAttachment(String contentId, String attachmentId) {
        return attachmentRepository.findById(attachmentId).filter(a -> a.getContentId().equals(contentId))
                .orElseThrow(() -> new ContentAttachmentNotFoundException(attachmentId));
    }

    private ContentRevision requireRevision(String contentId, int revNo) {
        ContentRevision revision = revisionRepository.findByIdAndRevNo(contentId, revNo);
        if (revision == null) {
            throw new ContentRevisionNotFoundException(contentId, revNo);
        }
        return revision;
    }

    private List<TagInfo> resolveRequiredTags(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        List<TagInfo> tags = tagQueryPort.findByIds(tagIds);
        java.util.Set<String> found = tags.stream().map(TagInfo::getId).collect(Collectors.toSet());
        tagIds.stream().filter(tagId -> !found.contains(tagId)).findFirst().ifPresent(tagId -> {
            throw new ContentTagNotFoundException(tagId);
        });
        return tags;
    }

    private Map<String, TagInfo> loadTagIndex(List<String> tagIds) {
        if (tagIds.isEmpty()) {
            return Map.of();
        }
        return toTagIndex(tagQueryPort.findByIds(tagIds));
    }

    private Map<String, TagInfo> toTagIndex(List<TagInfo> tags) {
        return tags.stream().collect(Collectors.toMap(TagInfo::getId, Function.identity()));
    }

    private ContentResult detailResult(Content content) {
        List<AttachmentResult> attachments = attachmentRepository.findByContentId(content.getId().getValue()).stream()
                .map(this::toAttachmentResult).toList();
        return toResult(content, loadTagIndex(content.getTagIds()), attachments);
    }

    private ContentResult toResult(Content content, Map<String, TagInfo> tagIndex, List<AttachmentResult> attachments) {
        return toResult(content, tagIndex, attachments, null);
    }

    private ContentResult toResult(Content content, Map<String, TagInfo> tagIndex, List<AttachmentResult> attachments,
            ContentHighlightResult highlight) {
        List<TagInfo> tags = content.getTagIds().stream().map(tagIndex::get).filter(Objects::nonNull).toList();
        return new ContentResult(content.getId().getValue(), content.getOwnerId(), content.getType().name(),
                content.getTitle(), content.getSummary(), content.getBodyFormat(), content.getBody(),
                content.getStatus().name(), content.getVisibility().name(), content.getCoverObjectKey(),
                content.getHeatScore(), tags, attachments, highlight, content.getCreatedBy(),
                content.getUpdatedBy(), content.getCreatedAt(), content.getUpdatedAt());
    }

    private ContentHighlightResult toHighlightResult(ContentSearchHighlight highlight) {
        if (highlight == null) {
            return null;
        }
        return new ContentHighlightResult(highlight.getTitle(), highlight.getSummary(), highlight.getBody(),
                highlight.getAttachmentText());
    }

    private AttachmentResult toAttachmentResult(ContentAttachment attachment) {
        // 对象存储预签名失败不应拖垮内容详情：降级为空链接，前端可据此隐藏下载入口
        String url;
        try {
            url = objectStoragePort.presignedGetUrl(attachment.getObjectKey());
        } catch (Exception e) {
            domainLogger.warn("生成对象存储预签名链接失败 attachmentId={} objectKey={} error={}",
                    attachment.getId(), attachment.getObjectKey(), e.getMessage());
            url = null;
        }
        return new AttachmentResult(attachment.getId(), attachment.getContentId(), attachment.getFileName(),
                attachment.getMimeType(), attachment.getSizeBytes(), attachment.getKind().name(), url,
                attachment.getArchived(), attachment.getArchivedAt(), attachment.getPurgeAt(),
                attachment.getCreatedAt());
    }

    private RevisionResult toRevisionResult(ContentRevision revision) {
        return new RevisionResult(revision.getRevNo(), revision.getTitle(), revision.getSummary(), revision.getBody(),
                revision.getChangeNote(), revision.getUpdatedBy(), revision.getCreatedAt());
    }

    private void snapshotCurrent(Content content, String changeNote, String operatorId) {
        int revNo = revisionRepository.nextRevNo(content.getId().getValue());
        ContentRevision revision = new ContentRevision(UUID.randomUUID().toString(), content.getId().getValue(), revNo,
                content.getTitle(), content.getSummary(), content.getBody(), changeNote, operatorId,
                LocalDateTime.now());
        revisionRepository.append(revision);
    }

    private void indexContent(Content content) {
        try {
            contentIndexPort.index(toIndexEntry(content));
        } catch (RuntimeException e) {
            domainLogger.warn("内容索引失败 contentId={} error={}", content.getId().getValue(), e.getMessage());
        }
    }

    private void reindexContent(Content content) {
        try {
            contentIndexPort.index(toIndexEntry(content));
        } catch (RuntimeException e) {
            domainLogger.warn("内容重新索引失败 contentId={} error={}", content.getId().getValue(), e.getMessage());
        }
    }

    private String aggregateAttachmentText(String contentId) {
        List<ContentAttachment> attachments = attachmentRepository.findByContentId(contentId);
        return attachments.stream().filter(a -> a.getExtractedText() != null && !a.getExtractedText().isBlank())
                .map(ContentAttachment::getExtractedText).collect(java.util.stream.Collectors.joining("\n"));
    }

    private void removeIndex(String contentId) {
        try {
            contentIndexPort.delete(contentId);
        } catch (RuntimeException e) {
            domainLogger.warn("删除内容索引失败 contentId={} error={}", contentId, e.getMessage());
        }
    }

    private ContentIndexEntry toIndexEntry(Content content) {
        long updatedAt = content.getUpdatedAt() == null
                ? System.currentTimeMillis()
                : content.getUpdatedAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        String attachmentText = aggregateAttachmentText(content.getId().getValue());
        return new ContentIndexEntry(content.getId().getValue(), content.getOwnerId(), content.getType().name(),
                content.getTitle(), content.getSummary() == null ? "" : content.getSummary(), content.getBody(),
                attachmentText, content.getStatus().name(), content.getVisibility().name(), updatedAt);
    }

    private String objectKey(String contentId, String fileName) {
        String extension = "";
        int dot = fileName == null ? -1 : fileName.lastIndexOf('.');
        if (dot >= 0 && dot < fileName.length() - 1) {
            extension = fileName.substring(dot);
        }
        return "content/" + contentId + "/" + UUID.randomUUID() + extension;
    }

    private ContentAttachmentKind resolveKind(String contentType) {
        if (contentType == null) {
            return ContentAttachmentKind.OTHER;
        }
        String mime = contentType.toLowerCase();
        if (mime.startsWith("image/")) {
            return ContentAttachmentKind.IMAGE;
        }
        if (mime.startsWith("video/")) {
            return ContentAttachmentKind.VIDEO;
        }
        if (mime.startsWith("audio/")) {
            return ContentAttachmentKind.AUDIO;
        }
        if (mime.contains("pdf") || mime.contains("officedocument") || mime.contains("msword")
                || mime.contains("ms-excel") || mime.contains("ms-powerpoint") || mime.contains("text/plain")
                || mime.contains("text/markdown")) {
            return ContentAttachmentKind.DOCUMENT;
        }
        return ContentAttachmentKind.OTHER;
    }

}
