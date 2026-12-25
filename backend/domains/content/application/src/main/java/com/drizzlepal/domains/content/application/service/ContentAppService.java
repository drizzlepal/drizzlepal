package com.drizzlepal.domains.content.application.service;

import java.io.InputStream;
import java.util.List;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.content.application.dto.AttachmentAppDto;
import com.drizzlepal.domains.content.application.dto.AttachmentViewStreamAppDto;
import com.drizzlepal.domains.content.application.dto.ContentAppDto;
import com.drizzlepal.domains.content.application.dto.CreateContentAppDto;
import com.drizzlepal.domains.content.application.dto.RevisionAppDto;
import com.drizzlepal.domains.content.application.dto.ShareAppDto;
import com.drizzlepal.domains.content.application.dto.UpdateContentAppDto;
import com.drizzlepal.domains.content.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public interface ContentAppService extends ApplicationService {

    /** 创建。 */
    ContentAppDto create(CreateContentAppDto command, String ownerId);

    /** 更新。 */
    ContentAppDto update(UpdateContentAppDto command, String ownerId);

    /** 按ID查询。 */
    ContentAppDto findById(String id, String ownerId);

    /** 分页查询内容列表。 */
    PageResult<ContentAppDto> page(int page, int size, String keyword, String type, List<String> tagIds,
            String ownerId);

    /** 检索内容列表。 */
    PageResult<ContentAppDto> search(int page, int size, String keyword, String type, List<String> tagIds,
            String ownerId);

    /**
     * 全站公开内容分页：登录与匿名口径一致，仅返回 PUBLISHED + PUBLIC 的内容（供博客首页信息流使用）。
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
     * @param sort
     *        排序策略（HEAT/LATEST/FEYNMAN，缺省热度；FEYNMAN 未登录回退热度）
     * @param readerId
     *        当前登录用户标识（匿名为 null，费曼学习法排序使用）
     * @return 公开内容分页结果
     */
    PageResult<ContentAppDto> publicPage(int page, int size, String keyword, String type, List<String> tagIds,
            String sort, String readerId);

    /**
     * 全站公开内容检索：与 publicPage 同口径，优先走全文索引（带标签过滤时回退数据库连表）。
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
     * @return 公开内容检索结果
     */
    PageResult<ContentAppDto> publicSearch(int page, int size, String keyword, String type, List<String> tagIds);

    /**
     * 全量重建内容全文索引（管理端运维操作），返回成功索引的内容数。
     *
     * @param operatorId
     *        操作者用户标识（须持有索引重建权限）
     * @return 成功索引的内容数量
     */
    int reindexAll(String operatorId);

    /** 删除。 */
    void delete(String id, String ownerId);

    /** 查询内容附件列表。 */
    List<AttachmentAppDto> listAttachments(String contentId, String ownerId);

    /** 添加内容附件。 */
    AttachmentAppDto addAttachment(String contentId, String ownerId, String fileName, String contentType, long size,
            InputStream inputStream);

    /** 获取附件访问地址。 */
    String getAttachmentUrl(String contentId, String attachmentId, String ownerId);

    /**
     * 获取附件访问直链（公开可读口径）。
     *
     * <p>
     * 与 {@link #getAttachmentUrl(String, String, String)} 的属主口径不同：当目标内容处于
     * PUBLISHED + PUBLIC 时，任何读者（含匿名）都可获得后端代理访问链接用于站内图片渲染；
     * 其余情况仍要求读者为内容属主。返回的 URL 为后端代理路径（/api/contents/{id}/attachments/{attachmentId}/raw），
     * 前端浏览器访问时由后端从对象存储代理返回字节流，不再直连 MinIO。
     * </p>
     *
     * @param contentId
     *        内容 ID
     * @param attachmentId
     *        附件 ID
     * @param readerId
     *        当前读者 ID（匿名时为
     *        {@code AuthConstantsDomainValueObj.ANONYMOUS_USER_ID}）
     * @return 后端代理访问链接
     */
    String getAttachmentViewUrl(String contentId, String attachmentId, String readerId);

    /**
     * 获取附件文件字节流（后端代理对象存储）。
     *
     * @param contentId
     *        内容 ID
     * @param attachmentId
     *        附件 ID
     * @param readerId
     *        当前读者 ID（匿名时为
     *        {@code AuthConstantsDomainValueObj.ANONYMOUS_USER_ID}）
     * @return 附件输入流及元数据（文件名、MIME 类型、大小）
     */
    AttachmentViewStreamAppDto getAttachmentViewStreamAppDto(String contentId, String attachmentId, String readerId);

    /** 删除内容附件。 */
    void deleteAttachment(String contentId, String attachmentId, String ownerId);

    /**
     * 将附件标记为归档（正文解除引用时调用），不物理删除 MinIO 对象，30 天内可恢复。
     *
     * @param contentId
     *        内容 ID
     * @param attachmentId
     *        附件 ID
     * @param ownerId
     *        操作者用户标识（须为内容属主）
     */
    void archiveAttachment(String contentId, String attachmentId, String ownerId);

    /**
     * 恢复已归档附件，取消归档标记。
     *
     * @param contentId
     *        内容 ID
     * @param attachmentId
     *        附件 ID
     * @param ownerId
     *        操作者用户标识
     */
    void restoreAttachment(String contentId, String attachmentId, String ownerId);

    /**
     * 立即彻底删除附件（物理删除 MinIO 对象并移除数据库记录），仅管理员或内容属主在归档后使用。
     *
     * @param contentId
     *        内容 ID
     * @param attachmentId
     *        附件 ID
     * @param ownerId
     *        操作者用户标识
     */
    void purgeAttachment(String contentId, String attachmentId, String ownerId);

    /**
     * 列出所有附件（含归档态），支持分页、关键字（文件名）与类型/归档筛选、排序，用于附件管理页。
     *
     * @param page
     *        页码（从 1 开始）
     * @param size
     *        每页大小
     * @param keyword
     *        关键字（匹配文件名，大小写不敏感；可为 null）
     * @param kind
     *        附件类型（如 IMAGE/VIDEO/DOC，可为 null）
     * @param archived
     *        是否归档（可为 null）
     * @param sortBy
     *        排序字段（sizeBytes/createdAt，可为 null 则按 created_at 降序）
     * @param asc
     *        是否升序
     * @param ownerId
     *        操作者用户标识
     * @return 附件分页结果
     */
    PageResult<AttachmentAppDto> listAttachments(int page, int size, String keyword, String kind, Boolean archived,
            String sortBy, boolean asc, String ownerId);

    /**
     * 后台定时任务：物理删除已超彻底删除时限的归档附件，并移除数据库记录。
     *
     * @return 本次清理的附件数量
     */
    int purgeArchivedAttachments();

    /** 查询内容修订列表。 */
    List<RevisionAppDto> listRevisions(String contentId, String ownerId);

    /** 获取修订版本。 */
    RevisionAppDto getRevision(String contentId, int revNo, String ownerId);

    /** 回退到指定修订版本。 */
    ContentAppDto revert(String contentId, int revNo, String ownerId);

    /** 发布内容。 */
    ContentAppDto publish(String id, String ownerId);

    /** 取消发布内容。 */
    ContentAppDto unpublish(String id, String ownerId);

    /** 归档内容。 */
    ContentAppDto archive(String id, String ownerId);

    /** 取消归档内容。 */
    ContentAppDto unarchive(String id, String ownerId);

    /** 创建内容分享。 */
    ShareAppDto createShare(String contentId, String ownerId);

    /** 获取分享内容。 */
    ContentAppDto getSharedContent(String token);

    /** 获取标签树。 */
    List<TagCategoryNodeDomainValueObj> getTagTree();

}
