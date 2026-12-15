package com.drizzlepal.domains.content.application.port;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

/**
 * content 域动作级资源码：写操作接口鉴权与前端按钮显示共用同一份编码。
 *
 * <p>
 * 接口侧由 {@code @RequirePermission} 注解完成校验；匿名公开只读主体固定在 {@code anonymous.user}，
 * 由匿名读守卫以固定主体校验。
 * </p>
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

}
