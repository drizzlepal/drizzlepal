package com.drizzlepal.domains.content.application.port;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

/**
 * content 域授权端口：匿名公开只读等功能权限判定由 auth 域 RBAC 提供，经 AuthRpcApi 门面完成校验。
 */
public interface ContentAuthorizationAppPort extends ApplicationPort {

    /**
     * 匿名公开只读资源编码，对应 auth 域菜单外公开资源 seed（api.content.public.read），
     * 由「匿名访客」角色绑定，控制未登录用户可见的内容范围。
     */
    String RESOURCE_PUBLIC_READ = "api.content.public.read";

    /**
     * 内容索引重建资源编码（管理端运维操作），对应 auth 域资源 seed（api.admin.content.reindex），
     * 由超级管理员权限绑定控制。
     */
    String RESOURCE_INDEX_REBUILD = "api.admin.content.reindex";

    /** 新建内容。 */
    String RESOURCE_CREATE = "api.contents.create";

    /** 编辑内容 / 版本回滚。 */
    String RESOURCE_UPDATE = "api.contents.update";

    /** 删除内容。 */
    String RESOURCE_DELETE = "api.contents.delete";

    /** 发布 / 取消发布。 */
    String RESOURCE_PUBLISH = "api.contents.publish";

    /** 归档 / 取消归档。 */
    String RESOURCE_ARCHIVE = "api.contents.archive";

    /** 内容附件管理（上传、删除、归档、恢复、彻底删除）。 */
    String RESOURCE_ATTACHMENT = "api.contents.attachment.manage";

    /**
     * 校验用户是否拥有指定资源权限，无权限抛
     * {@link com.drizzlepal.domains.common.application.exception.AccessDeniedException}。
     *
     * @param userId
     *        用户ID
     * @param resourceId
     *        资源编码
     */
    void ensureResourceGranted(String userId, String resourceId);

    /**
     * 判定用户是否拥有指定资源权限（不抛异常）。
     *
     * @param userId
     *        用户ID
     * @param resourceId
     *        资源编码
     * @return 是否放行
     */
    boolean isResourceGranted(String userId, String resourceId);

}
