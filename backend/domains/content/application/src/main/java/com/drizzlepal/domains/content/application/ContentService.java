package com.drizzlepal.domains.content.application;

import java.io.InputStream;
import java.util.List;

import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.content.application.command.CreateContentCommand;
import com.drizzlepal.domains.content.application.command.UpdateContentCommand;
import com.drizzlepal.domains.content.application.result.AttachmentResult;
import com.drizzlepal.domains.content.application.result.ContentResult;
import com.drizzlepal.domains.content.application.result.RevisionResult;
import com.drizzlepal.domains.content.application.result.ShareResult;
import com.drizzlepal.domains.content.domain.model.valueobject.TagCategoryNode;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public interface ContentService extends ApplicationService {

    ContentResult create(CreateContentCommand command, String ownerId);

    ContentResult update(UpdateContentCommand command, String ownerId);

    ContentResult findById(String id, String ownerId);

    PageResult<ContentResult> page(int page, int size, String keyword, String type, List<String> tagIds,
            String ownerId);

    PageResult<ContentResult> search(int page, int size, String keyword, String type, List<String> tagIds,
            String ownerId);

    /**
     * 全量重建内容全文索引（管理端运维操作），返回成功索引的内容数。
     *
     * @param operatorId
     *        操作者用户标识（须持有索引重建权限）
     * @return 成功索引的内容数量
     */
    int reindexAll(String operatorId);

    void delete(String id, String ownerId);

    List<AttachmentResult> listAttachments(String contentId, String ownerId);

    AttachmentResult addAttachment(String contentId, String ownerId, String fileName, String contentType, long size,
            InputStream inputStream);

    String getAttachmentUrl(String contentId, String attachmentId, String ownerId);

    /**
     * 获取附件访问直链（公开可读口径）。
     *
     * <p>与 {@link #getAttachmentUrl(String, String, String)} 的属主口径不同：当目标内容处于
     * PUBLISHED + PUBLIC 时，任何读者（含匿名）都可获得预签名直链用于站内图片渲染；
     * 其余情况仍要求读者为内容属主。</p>
     *
     * @param contentId
     *        内容 ID
     * @param attachmentId
     *        附件 ID
     * @param readerId
     *        当前读者 ID（匿名时为 {@code AuthConstants.ANONYMOUS_USER_ID}）
     * @return 预签名访问直链
     */
    String getAttachmentViewUrl(String contentId, String attachmentId, String readerId);

    void deleteAttachment(String contentId, String attachmentId, String ownerId);

    List<RevisionResult> listRevisions(String contentId, String ownerId);

    RevisionResult getRevision(String contentId, int revNo, String ownerId);

    ContentResult revert(String contentId, int revNo, String ownerId);

    ContentResult publish(String id, String ownerId);

    ContentResult unpublish(String id, String ownerId);

    ContentResult archive(String id, String ownerId);

    ContentResult unarchive(String id, String ownerId);

    ShareResult createShare(String contentId, String ownerId);

    ContentResult getSharedContent(String token);

    List<TagCategoryNode> getTagTree();

}
