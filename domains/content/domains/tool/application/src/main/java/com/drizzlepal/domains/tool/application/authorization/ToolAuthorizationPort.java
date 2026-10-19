package com.drizzlepal.domains.tool.application.authorization;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

/** 工具域授权端口：跨域经 Dubbo 回 auth 域做资源级功能鉴权。 */
public interface ToolAuthorizationPort extends ApplicationPort {

    /**
     * 校验用户在指定资源下是否有权访问，无权抛 {@code AccessDeniedException}。
     *
     * @param userId
     *        操作人
     * @param resourceId
     *        动作级资源码（api.admin.tools.*）
     */
    void ensureResourceGranted(String userId, String resourceId);

    /**
     * 判定用户在指定资源下是否有权访问。
     *
     * @param userId
     *        操作人
     * @param resourceId
     *        动作级资源码
     * @return 是否有权
     */
    boolean isResourceGranted(String userId, String resourceId);

}
