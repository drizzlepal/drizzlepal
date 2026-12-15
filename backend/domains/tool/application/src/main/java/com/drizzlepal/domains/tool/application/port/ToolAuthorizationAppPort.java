package com.drizzlepal.domains.tool.application.port;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

/** 工具域授权端口：跨域经 Dubbo 回 auth 域做资源级功能鉴权。 */
public interface ToolAuthorizationAppPort extends ApplicationPort {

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
