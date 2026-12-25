package com.drizzlepal.domains.content.application.service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.content.application.dto.AttachmentAppDto;
import com.drizzlepal.domains.content.application.dto.AttachmentViewStreamAppDto;
import com.drizzlepal.domains.content.application.dto.ContentHighlightAppDto;
import com.drizzlepal.domains.content.application.dto.ContentAppDto;
import com.drizzlepal.domains.content.application.dto.CreateContentAppDto;
import com.drizzlepal.domains.content.application.dto.RevisionAppDto;
import com.drizzlepal.domains.content.application.dto.ShareAppDto;
import com.drizzlepal.domains.content.domain.model.enums.ContentSortDomainEnum;
import com.drizzlepal.domains.content.application.dto.UpdateContentAppDto;
import com.drizzlepal.domains.content.application.port.AnonymousReadGuardAppPort;
import com.drizzlepal.domains.content.domain.exception.ContentAttachmentNotFoundExceptionDomainException;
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
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;
import com.drizzlepal.domains.content.domain.model.valueobject.AuthConstantsDomainValueObj;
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

public class ContentAppServiceImpl implements ContentAppService {

    /** 公开分享链接路径前缀。 */
    private static final String SHARE_PATH = "/api/public/share/";

    /** 公开分享默认有效天数。 */
    private static final int SHARE_DAYS = 30;

    /** 创建内容短窗口去重时长（秒）：不同客户端使用不同幂等键提交相同内容时也复用已创建记录。 */
    private static final long CREATE_DEDUPE_WINDOW_SECONDS = 30L;

    /** 内容仓储。 */
    private final ContentRepositoryDomainRepository contentRepository;
    /** 内容修订仓储。 */
    private final ContentRevisionRepositoryDomainRepository revisionRepository;
    /** 内容附件仓储。 */
    private final ContentAttachmentRepositoryDomainRepository attachmentRepository;
    /** 内容分享仓储。 */
    private final ContentShareRepositoryDomainRepository shareRepository;
    /** 标签查询端口。 */
    private final TagQueryPortDomainPort tagQueryPort;
    /** 对象存储端口。 */
    private final ContentObjectStoragePortDomainPort objectStoragePort;
    /** 内容索引端口。 */
    private final ContentIndexPortDomainPort contentIndexPort;
    /** 文本提取端口。 */
    private final TextExtractionPortDomainPort textExtractionPort;
    /** 匿名公开只读守卫端口。 */
    private final AnonymousReadGuardAppPort anonymousReadGuardPort;
    /** 内容作者端口。 */
    private final ContentAuthorPortDomainPort contentAuthorPort;
    /** 领域日志器。 */
    private final DomainLogger domainLogger;

    /**
     * 构造内容应用服务。
     *
     * @param contentRepository    内容仓储
     * @param revisionRepository   内容修订仓储
     * @param attachmentRepository 内容附件仓储
     * @param shareRepository      内容分享仓储
     * @param tagQueryPort         标签查询端口
     * @param objectStoragePort    对象存储端口
     * @param contentIndexPort     内容索引端口
     * @param textExtractionPort   文本提取端口
     * @param anonymousReadGuardPort 匿名公开只读守卫端口
     * @param contentAuthorPort    内容作者端口
     * @param domainLogger         领域日志端口
     */
    public ContentAppServiceImpl(ContentRepositoryDomainRepository contentRepository,
            ContentRevisionRepositoryDomainRepository revisionRepository,
            ContentAttachmentRepositoryDomainRepository attachmentRepository,
            ContentShareRepositoryDomainRepository shareRepository, TagQueryPortDomainPort tagQueryPort,
            ContentObjectStoragePortDomainPort objectStoragePort, ContentIndexPortDomainPort contentIndexPort,
            TextExtractionPortDomainPort textExtractionPort, AnonymousReadGuardAppPort anonymousReadGuardPort,
            ContentAuthorPortDomainPort contentAuthorPort, DomainLogger domainLogger) {
        this.contentRepository = contentRepository;
        this.revisionRepository = revisionRepository;
        this.attachmentRepository = attachmentRepository;
        this.shareRepository = shareRepository;
        this.tagQueryPort = tagQueryPort;
        this.objectStoragePort = objectStoragePort;
        this.contentIndexPort = contentIndexPort;
        this.textExtractionPort = textExtractionPort;
        this.anonymousReadGuardPort = anonymousReadGuardPort;
        this.contentAuthorPort = contentAuthorPort;
        this.domainLogger = domainLogger;
    }

    @Override
    public ContentAppDto create(CreateContentAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        String idempotencyKey = normalizeIdempotencyKey(command.getIdempotencyKey());
        if (idempotencyKey != null) {
            Optional<ContentDomainAggregate> existed = contentRepository
                    .findByOwnerIdAndIdempotencyKey(ownerId, idempotencyKey);
            if (existed.isPresent()) {
                return replayCreate(existed.get(), start);
            }
        }
        validateBodyCapability(command.getType(), command.getBodyFormat(), command.getBody());
        List<TagInfoDomainValueObj> tags = resolveRequiredTags(command.getTagIds());
        ContentDomainAggregate content = new ContentDomainAggregate(
                new ContentIdDomainValueObj(UUID.randomUUID().toString()), ownerId, command.getType(),
                command.getTitle(), command.getSummary(), command.getBodyFormat(), command.getBody(), null,
                command.getVisibility(), command.getCoverObjectKey(), command.getTagIds());
        content.setIdempotencyKey(idempotencyKey);
        content.setContentHash(computeContentHash(content));
        try {
            ContentDomainAggregate persisted = contentRepository.saveWithCreateDedupe(content,
                    LocalDateTime.now().minusSeconds(CREATE_DEDUPE_WINDOW_SECONDS));
            if (!persisted.getId().getValue().equals(content.getId().getValue())) {
                return replayCreate(persisted, start);
            }
            content = persisted;
        } catch (RuntimeException e) {
            if (idempotencyKey != null) {
                Optional<ContentDomainAggregate> existed = contentRepository
                        .findByOwnerIdAndIdempotencyKey(ownerId, idempotencyKey);
                if (existed.isPresent()) {
                    return replayCreate(existed.get(), start);
                }
            }
            throw e;
        }
        snapshotCurrent(content, "初始创建", ownerId);
        indexContent(content);
        domainLogger.trace(start, "创建内容", Map.of("contentId", content.getId().getValue(), "ownerId",
                content.getOwnerId(), "title", content.getTitle()));
        return toResult(content, toTagIndex(tags), List.of());
    }

    @Override
    public ContentAppDto update(UpdateContentAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        validateBodyCapability(command.getType(), command.getBodyFormat(), command.getBody());
        List<TagInfoDomainValueObj> tags = resolveRequiredTags(command.getTagIds());
        ContentDomainAggregate content = requireOwnedContent(command.getId(), ownerId);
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
        domainLogger.trace(start, "更新内容", Map.of("contentId", content.getId().getValue(), "ownerId",
                content.getOwnerId(), "title", content.getTitle()));
        return toResult(content, toTagIndex(tags), List.of());
    }

    @Override
    public ContentAppDto findById(String id, String ownerId) {
        if (AuthConstantsDomainValueObj.ANONYMOUS_USER_ID.equals(ownerId)) {
            ensureAnonymousReadGranted();
            return detailWithAuthor(requirePublicContent(id));
        }
        ContentDomainAggregate content = contentRepository.findById(new ContentIdDomainValueObj(id))
                .orElseGet(() -> null);
        if (content != null && content.getStatus() == ContentStatusDomainEnum.PUBLISHED
                && content.getVisibility() == VisibilityDomainEnum.PUBLIC) {
            // 公开内容（PUBLISHED + PUBLIC）对登录用户开放只读，属主之外也可访问
            recordUserRead(id, ownerId);
            return detailWithAuthor(content);
        }
        recordUserRead(id, ownerId);
        return detailWithAuthor(requireOwnedContent(id, ownerId));
    }

    @Override
    public PageResult<ContentAppDto> page(int page, int size, String keyword, String type, List<String> tagIds,
            String ownerId) {
        if (AuthConstantsDomainValueObj.ANONYMOUS_USER_ID.equals(ownerId)) {
            ensureAnonymousReadGranted();
            return contentDetailPage(contentRepository.findPublicPage(page, size, keyword, type, tagIds,
                    ContentSortDomainEnum.HEAT, null));
        }
        PageResult<ContentDomainAggregate> result = contentRepository.findPage(page, size, keyword, type, tagIds,
                ownerId);
        return contentDetailPage(result);
    }

    /**
     * 全站公开内容分页（PUBLISHED + PUBLIC），登录与匿名口径一致，供博客首页信息流使用。
     *
     * @param page    页码
     * @param size    每页大小
     * @param keyword 关键字
     * @param type    内容类型
     * @param tagIds  标签 ID 列表
     * @return 公开内容分页结果（含作者展示名）
     */
    @Override
    public PageResult<ContentAppDto> publicPage(int page, int size, String keyword, String type, List<String> tagIds,
            String sort, String readerId) {
        ContentSortDomainEnum sortPolicy = resolvePublicSort(sort);
        String reader = normalizeReaderId(readerId);
        return enrichWithAuthor(contentDetailPage(contentRepository
                .findPublicPage(page, size, keyword, type, tagIds, sortPolicy, reader)));
    }

    /** 解析公开列表排序策略：未指定或非法值回退热度优先。 */
    private ContentSortDomainEnum resolvePublicSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return ContentSortDomainEnum.HEAT;
        }
        try {
            return ContentSortDomainEnum.valueOf(sort.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknownSort) {
            return ContentSortDomainEnum.HEAT;
        }
    }

    /** 费曼学习法排序需要登录用户维度：匿名与空标识归一为 null，仓储按热度回退。 */
    private String normalizeReaderId(String readerId) {
        if (readerId == null || readerId.isBlank()
                || AuthConstantsDomainValueObj.ANONYMOUS_USER_ID.equals(readerId)) {
            return null;
        }
        return readerId;
    }

    /**
     * 全站公开内容检索（与 {@link #publicPage} 同口径），优先全文索引，带标签时回退数据库连表。
     *
     * @param page    页码
     * @param size    每页大小
     * @param keyword 关键字
     * @param type    内容类型
     * @param tagIds  标签 ID 列表
     * @return 公开内容检索结果（含作者展示名）
     */
    @Override
    public PageResult<ContentAppDto> publicSearch(int page, int size, String keyword, String type,
            List<String> tagIds) {
        if (tagIds != null && !tagIds.isEmpty()) {
            return publicPage(page, size, keyword, type, tagIds, null, null);
        }
        try {
            return enrichWithAuthor(searchFromIndex(page, size, keyword, type, null, true));
        } catch (RuntimeException e) {
            domainLogger.warn("公开全文检索失败，降级为公开分页 keyword={} error={}", keyword, e.getMessage());
            return publicPage(page, size, keyword, type, tagIds, null, null);
        }
    }

    @Override
    public PageResult<ContentAppDto> search(int page, int size, String keyword, String type, List<String> tagIds,
            String ownerId) {
        if (AuthConstantsDomainValueObj.ANONYMOUS_USER_ID.equals(ownerId)) {
            ensureAnonymousReadGranted();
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
        long start = System.currentTimeMillis();
        int page = 1;
        int size = 100;
        int indexed = 0;
        int failed = 0;
        PageResult<ContentDomainAggregate> batch;
        // 全库逻辑分页（不按属主过滤），把所有内容重建进索引；文档仍带 status/visibility，
        // 检索端按语义过滤（属主检索不加归属过滤条件之外的字段，匿名检索加 PUBLIC 过滤）。
        do {
            batch = contentRepository.findPage(page, size, null, null, null, null);
            for (ContentDomainAggregate content : batch.getRecords()) {
                try {
                    contentIndexPort.index(toIndexEntry(content));
                    indexed++;
                } catch (RuntimeException e) {
                    failed++;
                    domainLogger.warn("内容索引重建失败 contentId={} error={}", content.getId().getValue(), e.getMessage());
                }
            }
            page++;
        } while (batch.getRecords().size() == size);
        domainLogger.trace(start, "内容索引全量重建", Map.of("operatorId", operatorId, "indexed", indexed, "failed", failed));
        return indexed;
    }

    @Override
    public void delete(String id, String ownerId) {
        long start = System.currentTimeMillis();
        ContentDomainAggregate content = requireOwnedContent(id, ownerId);
        contentRepository.deleteById(content.getId());
        removeIndex(id);
        domainLogger.trace(start, "删除内容",
                Map.of("contentId", content.getId().getValue(), "ownerId", content.getOwnerId()));
    }

    @Override
    public List<AttachmentAppDto> listAttachments(String contentId, String ownerId) {
        requireOwnedContent(contentId, ownerId);
        return attachmentRepository.findByContentId(contentId).stream().map(this::toAttachmentResult).toList();
    }

    @Override
    public AttachmentAppDto addAttachment(String contentId, String ownerId, String fileName, String contentType,
            long size, InputStream inputStream) {
        long start = System.currentTimeMillis();
        ContentDomainAggregate content = requireOwnedContent(contentId, ownerId);
        String objectKey = objectKey(contentId, fileName);
        byte[] fileBytes;
        try {
            fileBytes = inputStream.readAllBytes();
        } catch (Exception e) {
            throw new RuntimeException("读取附件内容失败", e);
        }
        objectStoragePort.putObject(objectKey, new java.io.ByteArrayInputStream(fileBytes), size, contentType);
        ContentAttachmentKindDomainEnum kind = resolveKind(contentType);
        String extractedText = null;
        if (kind == ContentAttachmentKindDomainEnum.DOCUMENT) {
            extractedText = textExtractionPort.extractText(new java.io.ByteArrayInputStream(fileBytes), contentType);
        }
        ContentAttachmentDomainValueObj attachment = new ContentAttachmentDomainValueObj(UUID.randomUUID().toString(),
                contentId, objectKey, fileName, contentType, size, kind, null, null, extractedText, LocalDateTime.now(),
                false, null, null);
        attachment = attachmentRepository.save(attachment);
        reindexContent(content);
        domainLogger.trace(start, "上传内容附件",
                Map.of("contentId", contentId, "attachmentId", attachment.getId(), "fileName", fileName, "size", size));
        return toAttachmentResult(attachment);
    }

    @Override
    public String getAttachmentUrl(String contentId, String attachmentId, String ownerId) {
        requireOwnedContent(contentId, ownerId);
        // 存在性校验（非属主/不存在会抛领域异常）；返回后端代理访问 URL（相对路径，前端基于当前页面域名自动补全协议/host/端口，不写死 IP:端口）
        requireAttachment(contentId, attachmentId);
        return objectStoragePort.buildAttachmentProxyUrl(contentId, attachmentId);
    }

    @Override
    public String getAttachmentViewUrl(String contentId, String attachmentId, String readerId) {
        ContentDomainAggregate content = contentRepository.findById(new ContentIdDomainValueObj(contentId))
                .orElseThrow(() -> new ContentNotFoundExceptionDomainException(contentId));
        boolean publicReadable = ContentStatusDomainEnum.PUBLISHED.equals(content.getStatus())
                && VisibilityDomainEnum.PUBLIC.equals(content.getVisibility());
        if (!publicReadable) {
            // 非公开内容维持属主口径：匿名读者一律按不属于当前用户拒绝
            requireOwnedContent(contentId, readerId);
        }
        // 存在性校验（不存在会抛领域异常）；返回后端代理访问 URL（相对路径，前端基于当前页面域名自动补全协议/host/端口，不写死 IP:端口）
        requireAttachment(contentId, attachmentId);
        return objectStoragePort.buildAttachmentProxyUrl(contentId, attachmentId);
    }

    @Override
    public AttachmentViewStreamAppDto getAttachmentViewStreamAppDto(String contentId, String attachmentId,
            String readerId) {
        ContentDomainAggregate content = contentRepository.findById(new ContentIdDomainValueObj(contentId))
                .orElseThrow(() -> new ContentNotFoundExceptionDomainException(contentId));
        boolean publicReadable = ContentStatusDomainEnum.PUBLISHED.equals(content.getStatus())
                && VisibilityDomainEnum.PUBLIC.equals(content.getVisibility());
        if (!publicReadable) {
            // 非公开内容维持属主口径：匿名读者一律按不属于当前用户拒绝
            requireOwnedContent(contentId, readerId);
        }
        ContentAttachmentDomainValueObj attachment = requireAttachment(contentId, attachmentId);
        InputStream inputStream = objectStoragePort.getObject(attachment.getObjectKey());
        return new AttachmentViewStreamAppDto(inputStream, attachment.getFileName(), attachment.getMimeType(),
                attachment.getSizeBytes());
    }

    @Override
    public void deleteAttachment(String contentId, String attachmentId, String ownerId) {
        archiveAttachment(contentId, attachmentId, ownerId);
    }

    @Override
    public void archiveAttachment(String contentId, String attachmentId, String ownerId) {
        long start = System.currentTimeMillis();
        requireOwnedContent(contentId, ownerId);
        ContentAttachmentDomainValueObj attachment = requireAttachment(contentId, attachmentId);
        if (Boolean.TRUE.equals(attachment.getArchived())) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        attachmentRepository.archiveById(attachmentId, now, now.plusDays(30));
        domainLogger.trace(start, "归档内容附件",
                Map.of("contentId", contentId, "attachmentId", attachmentId, "purgeAt", now.plusDays(30)));
    }

    @Override
    public void restoreAttachment(String contentId, String attachmentId, String ownerId) {
        long start = System.currentTimeMillis();
        requireOwnedContent(contentId, ownerId);
        ContentAttachmentDomainValueObj attachment = requireAttachment(contentId, attachmentId);
        if (!Boolean.TRUE.equals(attachment.getArchived())) {
            return;
        }
        attachmentRepository.restoreById(attachmentId);
        domainLogger.trace(start, "恢复内容附件", Map.of("contentId", contentId, "attachmentId", attachmentId));
    }

    @Override
    public void purgeAttachment(String contentId, String attachmentId, String ownerId) {
        long start = System.currentTimeMillis();
        requireOwnedContent(contentId, ownerId);
        ContentAttachmentDomainValueObj attachment = requireAttachment(contentId, attachmentId);
        try {
            objectStoragePort.deleteObject(attachment.getObjectKey());
        } catch (RuntimeException e) {
            domainLogger.warn("彻底删除对象存储文件失败 objectKey={} error={}", attachment.getObjectKey(), e.getMessage());
        }
        attachmentRepository.deleteById(attachmentId);
        domainLogger.trace(start, "彻底删除内容附件", Map.of("contentId", contentId, "attachmentId", attachmentId));
    }

    @Override
    public PageResult<AttachmentAppDto> listAttachments(int page, int size, String keyword, String kind,
            Boolean archived, String sortBy, boolean asc, String ownerId) {
        // 管理端口径：列出全部附件（含归档），支持关键字（文件名/内容标题）与类型/归档筛选、排序
        List<String> contentIds = null;
        if (keyword != null && !keyword.isBlank()) {
            // 查出标题命中的内容 ID，与文件名关键字共同作为 OR 筛选条件
            List<ContentDomainAggregate> titleMatched = contentRepository.findByTitleLike(keyword);
            contentIds = titleMatched.stream().map(ContentDomainAggregate::getId).map(ContentIdDomainValueObj::getValue)
                    .toList();
        }
        PageResult<ContentAttachmentDomainValueObj> attachmentPage = attachmentRepository.findPage(page, size, keyword,
                kind, archived, contentIds, sortBy, asc);
        List<ContentAttachmentDomainValueObj> attachments = attachmentPage.getRecords();
        // 批量查关联内容标题
        List<String> attachmentContentIds = attachments.stream().map(ContentAttachmentDomainValueObj::getContentId)
                .toList();
        List<ContentDomainAggregate> contents = contentRepository
                .findByIds(attachmentContentIds.stream().map(ContentIdDomainValueObj::new).toList());
        Map<String, String> titleMap = contents.stream()
                .collect(Collectors.toMap(c -> c.getId().getValue(), ContentDomainAggregate::getTitle, (a, b) -> a));
        List<AttachmentAppDto> results = attachments.stream().map(a -> {
            String contentTitle = titleMap.get(a.getContentId());
            // 返回后端代理访问 URL（相对路径，前端基于当前页面域名自动补全协议/host/端口，不写死 IP:端口）
            String url = objectStoragePort.buildAttachmentProxyUrl(a.getContentId(), a.getId());
            return new AttachmentAppDto(a.getId(), a.getContentId(), a.getFileName(), a.getMimeType(), a.getSizeBytes(),
                    a.getKind().name(), url, a.getArchived(), a.getArchivedAt(), a.getPurgeAt(), a.getCreatedAt(),
                    contentTitle);
        }).toList();
        return new PageResult<>(results, attachmentPage.getTotal(), attachmentPage.getPage(), attachmentPage.getSize());
    }

    @Override
    public int purgeArchivedAttachments() {
        long start = System.currentTimeMillis();
        LocalDateTime now = LocalDateTime.now();
        List<ContentAttachmentDomainValueObj> due = attachmentRepository.findPurgeDue(now);
        int count = 0;
        for (ContentAttachmentDomainValueObj attachment : due) {
            try {
                objectStoragePort.deleteObject(attachment.getObjectKey());
            } catch (RuntimeException e) {
                domainLogger.warn("定时清理对象存储文件失败 objectKey={} error={}", attachment.getObjectKey(), e.getMessage());
                continue;
            }
            attachmentRepository.deleteById(attachment.getId());
            domainLogger.trace(start, "定时清理归档附件",
                    Map.of("attachmentId", attachment.getId(), "objectKey", attachment.getObjectKey()));
            count++;
        }
        return count;
    }

    @Override
    public List<RevisionAppDto> listRevisions(String contentId, String ownerId) {
        requireOwnedContent(contentId, ownerId);
        return revisionRepository.findByContentId(contentId).stream().map(this::toRevisionResult).toList();
    }

    @Override
    public RevisionAppDto getRevision(String contentId, int revNo, String ownerId) {
        requireOwnedContent(contentId, ownerId);
        return toRevisionResult(requireRevision(contentId, revNo));
    }

    @Override
    public ContentAppDto revert(String contentId, int revNo, String ownerId) {
        long start = System.currentTimeMillis();
        ContentDomainAggregate content = requireOwnedContent(contentId, ownerId);
        ContentRevisionDomainValueObj revision = requireRevision(contentId, revNo);
        snapshotCurrent(content, "回滚到版本 " + revNo, ownerId);
        content.setTitle(revision.getTitle());
        content.setSummary(revision.getSummary());
        content.setBody(revision.getBody());
        content = contentRepository.save(content);
        indexContent(content);
        domainLogger.trace(start, "回滚内容", Map.of("contentId", contentId, "revNo", revNo, "ownerId", ownerId));
        return detailResult(content);
    }

    @Override
    public ContentAppDto publish(String id, String ownerId) {
        return applyTransition(id, ownerId, ContentDomainAggregate::publish, "发布");
    }

    @Override
    public ContentAppDto unpublish(String id, String ownerId) {
        return applyTransition(id, ownerId, ContentDomainAggregate::unpublish, "取消发布");
    }

    @Override
    public ContentAppDto archive(String id, String ownerId) {
        return applyTransition(id, ownerId, ContentDomainAggregate::archive, "归档");
    }

    @Override
    public ContentAppDto unarchive(String id, String ownerId) {
        return applyTransition(id, ownerId, ContentDomainAggregate::unarchive, "取消归档");
    }

    @Override
    public ShareAppDto createShare(String contentId, String ownerId) {
        long start = System.currentTimeMillis();
        // 生成分享链接视为一次内容修改：与编辑共用 api.contents.update，
        // 避免"有编辑权但无分享权"的前端/后端判定不一致。
        ContentDomainAggregate content = requireOwnedContent(contentId, ownerId);
        if (content.getStatus() != ContentStatusDomainEnum.PUBLISHED
                || content.getVisibility() != VisibilityDomainEnum.PUBLIC) {
            throw new ContentNotPublishedExceptionDomainException(contentId);
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        ContentShareDomainValueObj share = shareRepository.save(new ContentShareDomainValueObj(token, contentId,
                LocalDateTime.now().plusDays(SHARE_DAYS), LocalDateTime.now()));
        domainLogger.trace(start, "创建内容分享",
                Map.of("contentId", contentId, "token", token, "expiresAt", share.getExpiresAt()));
        return new ShareAppDto(share.getToken(), share.getContentId(), share.getExpiresAt(), SHARE_PATH + token);
    }

    @Override
    public ContentAppDto getSharedContent(String token) {
        ContentShareDomainValueObj share = shareRepository.findByToken(token)
                .orElseThrow(() -> new ContentShareNotFoundExceptionDomainException(token));
        if (share.isExpired()) {
            throw new ContentShareExpiredExceptionDomainException(token);
        }
        ContentDomainAggregate content = contentRepository.findById(new ContentIdDomainValueObj(share.getContentId()))
                .filter(c -> c.getStatus() == ContentStatusDomainEnum.PUBLISHED)
                .orElseThrow(() -> new ContentShareNotFoundExceptionDomainException(token));
        return detailWithAuthor(content);
    }

    @Override
    public List<TagCategoryNodeDomainValueObj> getTagTree() {
        return tagQueryPort.findTagTree();
    }

    private PageResult<ContentAppDto> searchFromIndex(int page, int size, String keyword, String type, String ownerId) {
        return searchFromIndex(page, size, keyword, type, ownerId, false);
    }

    private PageResult<ContentAppDto> searchFromIndex(int page, int size, String keyword, String type, String ownerId,
            boolean publicOnly) {
        ContentSearchOutcomeDomainValueObj outcome = contentIndexPort
                .search(new ContentSearchCriteriaDomainValueObj(keyword, ownerId, type, page, size, publicOnly));
        List<ContentIdDomainValueObj> ids = outcome.getContentIds().stream().map(ContentIdDomainValueObj::new).toList();
        Map<String, ContentDomainAggregate> contentMap = contentRepository.findByIds(ids).stream()
                .collect(Collectors.toMap(c -> c.getId().getValue(), Function.identity()));
        List<ContentDomainAggregate> ordered = outcome.getContentIds().stream().map(contentMap::get)
                .filter(Objects::nonNull).toList();
        Map<String, TagInfoDomainValueObj> tagIndex = loadTagIndex(
                ordered.stream().flatMap(c -> c.getTagIds().stream()).toList());
        List<ContentAppDto> records = ordered.stream().map(c -> toResult(c, tagIndex, List.of(),
                toHighlightResult(outcome.getHighlights().get(c.getId().getValue())))).toList();
        return new PageResult<>(records, outcome.getTotal(), page, size);
    }

    /**
     * 校验正文与类型能力匹配：不支持正文的类型不得携带正文/格式；支持正文的类型格式必须在允许集内； 正文必填的类型正文不能为空。
     *
     * @param type       内容类型
     * @param bodyFormat 请求的正文格式
     * @param body       请求的正文内容
     */
    private void validateBodyCapability(com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum type,
            String bodyFormat, String body) {
        boolean hasBody = body != null && !body.isBlank();
        boolean hasFormat = bodyFormat != null && !bodyFormat.isBlank();
        if (!type.allowsBody()) {
            if (hasBody || hasFormat) {
                throw new ContentBodyNotAllowedExceptionDomainException(
                        String.format("%s 类型不支持文本正文，请勿携带 body/bodyFormat", type.name()));
            }
            return;
        }
        if (hasFormat && !type.getAllowedBodyFormats().contains(bodyFormat)) {
            throw new ContentBodyNotAllowedExceptionDomainException(
                    String.format("正文格式 %s 不在 %s 类型允许集 %s 内", bodyFormat, type.name(), type.getAllowedBodyFormats()));
        }
        if (type.requiresBody() && !hasBody) {
            throw new ContentBodyNotAllowedExceptionDomainException(String.format("%s 类型正文必填", type.name()));
        }
    }

    private ContentDomainAggregate requireOwnedContent(String id, String ownerId) {
        ContentDomainAggregate content = contentRepository.findById(new ContentIdDomainValueObj(id))
                .orElseThrow(() -> new ContentNotFoundExceptionDomainException(id));
        if (!content.getOwnerId().equals(ownerId)) {
            throw new ContentNotBelongToUserExceptionDomainException(id);
        }
        return content;
    }

    /**
     * 匿名公开只读统一校验：经 auth 域 RBAC 判定匿名用户是否仍持有公开只读资源权限。
     */
    private void ensureAnonymousReadGranted() {
        anonymousReadGuardPort.checkAccess();
    }

    /**
     * 按公开可见语义读取内容（仅 PUBLISHED + PUBLIC，不按归属过滤）。
     *
     * @param id 内容 ID
     * @return 公开可见的内容聚合
     */
    private ContentDomainAggregate requirePublicContent(String id) {
        return contentRepository.findById(new ContentIdDomainValueObj(id))
                .filter(c -> c.getStatus() == ContentStatusDomainEnum.PUBLISHED
                        && c.getVisibility() == VisibilityDomainEnum.PUBLIC)
                .orElseThrow(() -> new ContentNotFoundExceptionDomainException(id));
    }

    /**
     * 把内容分页查询结果映射为详情级结果（统一补标签索引）。
     *
     * @param result 内容聚合分页
     * @return 内容结果分页
     */
    private PageResult<ContentAppDto> contentDetailPage(PageResult<ContentDomainAggregate> result) {
        Map<String, TagInfoDomainValueObj> tagIndex = loadTagIndex(
                result.getRecords().stream().flatMap(c -> c.getTagIds().stream()).toList());
        List<ContentAppDto> records = result.getRecords().stream().map(c -> toResult(c, tagIndex, List.of())).toList();
        return new PageResult<>(records, result.getTotal(), result.getPage(), result.getSize());
    }

    /**
     * 为内容结果分页批量补充作者展示名。
     *
     * @param result 内容结果分页
     * @return 携带作者展示名的分页
     */
    private PageResult<ContentAppDto> enrichWithAuthor(PageResult<ContentAppDto> result) {
        List<String> ownerIds = result.getRecords().stream().map(ContentAppDto::getOwnerId).distinct().toList();
        if (ownerIds.isEmpty()) {
            return result;
        }
        Map<String, String> names = contentAuthorPort.displayNames(ownerIds);
        List<ContentAppDto> records = result.getRecords().stream().map(r -> r.withAuthor(names.get(r.getOwnerId())))
                .toList();
        return new PageResult<>(records, result.getTotal(), result.getPage(), result.getSize());
    }

    /**
     * 取内容详情并携带作者展示名。
     *
     * @param content 内容聚合
     * @return 携带作者展示名的详情
     */
    private ContentAppDto detailWithAuthor(ContentDomainAggregate content) {
        // 阅览自增热度：公开内容详情页每次命中均计入热度，供公开列表按热度排序。
        // SQL 端原子 +1（不整行保存，避免写放大与并发丢失更新）；内存同步 +1，保证详情展示的 heatScore 为新鲜值。
        content.incrementHeatScore();
        contentRepository.increaseHeatScore(content.getId());
        String authorName = contentAuthorPort.displayNames(List.of(content.getOwnerId())).get(content.getOwnerId());
        return detailResult(content).withAuthor(authorName);
    }

    /** 登录用户阅览计数（「费曼学习法」排序的个性化指标）：匿名阅览不记录。读得越少越靠前，已掌握的内容排后面。 */
    private void recordUserRead(String id, String ownerId) {
        if (ownerId != null && !AuthConstantsDomainValueObj.ANONYMOUS_USER_ID.equals(ownerId)) {
            contentRepository.increaseUserRead(new ContentIdDomainValueObj(id), ownerId);
        }
    }

    private ContentAppDto applyTransition(String id, String ownerId,
            java.util.function.Consumer<ContentDomainAggregate> transition, String action) {
        long start = System.currentTimeMillis();
        ContentDomainAggregate content = requireOwnedContent(id, ownerId);
        transition.accept(content);
        content = contentRepository.save(content);
        indexContent(content);
        domainLogger.trace(start, "{}内容", Map.of("contentId", content.getId().getValue(), "ownerId", ownerId, "status",
                content.getStatus().name()));
        return detailResult(content);
    }

    private ContentAttachmentDomainValueObj requireAttachment(String contentId, String attachmentId) {
        return attachmentRepository.findById(attachmentId).filter(a -> a.getContentId().equals(contentId))
                .orElseThrow(() -> new ContentAttachmentNotFoundExceptionDomainException(attachmentId));
    }

    private ContentRevisionDomainValueObj requireRevision(String contentId, int revNo) {
        ContentRevisionDomainValueObj revision = revisionRepository.findByIdAndRevNo(contentId, revNo);
        if (revision == null) {
            throw new ContentRevisionNotFoundExceptionDomainException(contentId, revNo);
        }
        return revision;
    }

    private String normalizeIdempotencyKey(String key) {
        if (key == null) {
            return null;
        }
        String trimmed = key.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * 计算内容指纹：对影响内容语义的字段做规范化后取 SHA-256。
     *
     * @param content 内容聚合
     * @return 64 位十六进制指纹
     */
    private String computeContentHash(ContentDomainAggregate content) {
        List<String> tagIds = new ArrayList<>(content.getTagIds());
        Collections.sort(tagIds);
        String canonical = String.join("\u001f", content.getOwnerId(), content.getType().name(), content.getTitle(),
                nullToEmpty(content.getSummary()), nullToEmpty(content.getBodyFormat()),
                nullToEmpty(content.getBody()), content.getVisibility().name(),
                nullToEmpty(content.getCoverObjectKey()), String.join("\u001e", tagIds));
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 算法不可用", e);
        }
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private ContentAppDto replayCreate(ContentDomainAggregate content, long start) {
        domainLogger.trace(start, "幂等重放创建内容", Map.of("contentId", content.getId().getValue(), "ownerId",
                content.getOwnerId()));
        return toResult(content, loadTagIndex(content.getTagIds()), List.of());
    }

    private List<TagInfoDomainValueObj> resolveRequiredTags(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        List<TagInfoDomainValueObj> tags = tagQueryPort.findByIds(tagIds);
        java.util.Set<String> found = tags.stream().map(TagInfoDomainValueObj::getId).collect(Collectors.toSet());
        tagIds.stream().filter(tagId -> !found.contains(tagId)).findFirst().ifPresent(tagId -> {
            throw new ContentTagNotFoundExceptionDomainException(tagId);
        });
        return tags;
    }

    private Map<String, TagInfoDomainValueObj> loadTagIndex(List<String> tagIds) {
        if (tagIds.isEmpty()) {
            return Map.of();
        }
        return toTagIndex(tagQueryPort.findByIds(tagIds));
    }

    private Map<String, TagInfoDomainValueObj> toTagIndex(List<TagInfoDomainValueObj> tags) {
        return tags.stream().collect(Collectors.toMap(TagInfoDomainValueObj::getId, Function.identity()));
    }

    private ContentAppDto detailResult(ContentDomainAggregate content) {
        List<AttachmentAppDto> attachments = attachmentRepository.findByContentId(content.getId().getValue()).stream()
                .map(this::toAttachmentResult).toList();
        return toResult(content, loadTagIndex(content.getTagIds()), attachments);
    }

    private ContentAppDto toResult(ContentDomainAggregate content, Map<String, TagInfoDomainValueObj> tagIndex,
            List<AttachmentAppDto> attachments) {
        return toResult(content, tagIndex, attachments, null);
    }

    private ContentAppDto toResult(ContentDomainAggregate content, Map<String, TagInfoDomainValueObj> tagIndex,
            List<AttachmentAppDto> attachments, ContentHighlightAppDto highlight) {
        List<TagInfoDomainValueObj> tags = content.getTagIds().stream().map(tagIndex::get).filter(Objects::nonNull)
                .toList();
        return new ContentAppDto(content.getId().getValue(), content.getOwnerId(), content.getType().name(),
                content.getTitle(), content.getSummary(), content.getBodyFormat(), content.getBody(),
                content.getStatus().name(), content.getVisibility().name(), content.getCoverObjectKey(),
                content.getHeatScore(), tags, attachments, highlight, content.getCreatedBy(), content.getUpdatedBy(),
                content.getCreatedAt(), content.getUpdatedAt());
    }

    private ContentHighlightAppDto toHighlightResult(ContentSearchHighlightDomainValueObj highlight) {
        if (highlight == null) {
            return null;
        }
        return new ContentHighlightAppDto(highlight.getTitle(), highlight.getSummary(), highlight.getBody(),
                highlight.getAttachmentText());
    }

    private AttachmentAppDto toAttachmentResult(ContentAttachmentDomainValueObj attachment) {
        // 返回后端代理访问 URL（相对路径，前端基于当前页面域名自动补全协议/host/端口，不写死 IP:端口）
        String url = objectStoragePort.buildAttachmentProxyUrl(attachment.getContentId(), attachment.getId());
        return new AttachmentAppDto(attachment.getId(), attachment.getContentId(), attachment.getFileName(),
                attachment.getMimeType(), attachment.getSizeBytes(), attachment.getKind().name(), url,
                attachment.getArchived(), attachment.getArchivedAt(), attachment.getPurgeAt(),
                attachment.getCreatedAt());
    }

    private RevisionAppDto toRevisionResult(ContentRevisionDomainValueObj revision) {
        return new RevisionAppDto(revision.getRevNo(), revision.getTitle(), revision.getSummary(), revision.getBody(),
                revision.getChangeNote(), revision.getUpdatedBy(), revision.getCreatedAt());
    }

    private void snapshotCurrent(ContentDomainAggregate content, String changeNote, String operatorId) {
        int revNo = revisionRepository.nextRevNo(content.getId().getValue());
        ContentRevisionDomainValueObj revision = new ContentRevisionDomainValueObj(UUID.randomUUID().toString(),
                content.getId().getValue(), revNo, content.getTitle(), content.getSummary(), content.getBody(),
                changeNote, operatorId, LocalDateTime.now());
        revisionRepository.append(revision);
    }

    private void indexContent(ContentDomainAggregate content) {
        try {
            contentIndexPort.index(toIndexEntry(content));
        } catch (RuntimeException e) {
            domainLogger.warn("内容索引失败 contentId={} error={}", content.getId().getValue(), e.getMessage());
        }
    }

    private void reindexContent(ContentDomainAggregate content) {
        try {
            contentIndexPort.index(toIndexEntry(content));
        } catch (RuntimeException e) {
            domainLogger.warn("内容重新索引失败 contentId={} error={}", content.getId().getValue(), e.getMessage());
        }
    }

    private String aggregateAttachmentText(String contentId) {
        List<ContentAttachmentDomainValueObj> attachments = attachmentRepository.findByContentId(contentId);
        return attachments.stream().filter(a -> a.getExtractedText() != null && !a.getExtractedText().isBlank())
                .map(ContentAttachmentDomainValueObj::getExtractedText)
                .collect(java.util.stream.Collectors.joining("\n"));
    }

    private void removeIndex(String contentId) {
        try {
            contentIndexPort.delete(contentId);
        } catch (RuntimeException e) {
            domainLogger.warn("删除内容索引失败 contentId={} error={}", contentId, e.getMessage());
        }
    }

    private ContentIndexEntryDomainValueObj toIndexEntry(ContentDomainAggregate content) {
        long updatedAt = content.getUpdatedAt() == null ? System.currentTimeMillis()
                : content.getUpdatedAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        String attachmentText = aggregateAttachmentText(content.getId().getValue());
        return new ContentIndexEntryDomainValueObj(content.getId().getValue(), content.getOwnerId(),
                content.getType().name(), content.getTitle(), content.getSummary() == null ? "" : content.getSummary(),
                content.getBody(), attachmentText, content.getStatus().name(), content.getVisibility().name(),
                updatedAt);
    }

    private String objectKey(String contentId, String fileName) {
        String extension = "";
        int dot = fileName == null ? -1 : fileName.lastIndexOf('.');
        if (dot >= 0 && dot < fileName.length() - 1) {
            extension = fileName.substring(dot);
        }
        return "content/" + contentId + "/" + UUID.randomUUID() + extension;
    }

    private ContentAttachmentKindDomainEnum resolveKind(String contentType) {
        if (contentType == null) {
            return ContentAttachmentKindDomainEnum.OTHER;
        }
        String mime = contentType.toLowerCase();
        if (mime.startsWith("image/")) {
            return ContentAttachmentKindDomainEnum.IMAGE;
        }
        if (mime.startsWith("video/")) {
            return ContentAttachmentKindDomainEnum.VIDEO;
        }
        if (mime.startsWith("audio/")) {
            return ContentAttachmentKindDomainEnum.AUDIO;
        }
        if (mime.contains("pdf") || mime.contains("officedocument") || mime.contains("msword")
                || mime.contains("ms-excel") || mime.contains("ms-powerpoint") || mime.contains("text/plain")
                || mime.contains("text/markdown")) {
            return ContentAttachmentKindDomainEnum.DOCUMENT;
        }
        return ContentAttachmentKindDomainEnum.OTHER;
    }

}
