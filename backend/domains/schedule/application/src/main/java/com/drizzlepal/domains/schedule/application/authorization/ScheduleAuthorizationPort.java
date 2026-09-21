package com.drizzlepal.domains.schedule.application.authorization;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

/**
 * 日程域授权端口：跨域经 Dubbo 回 auth 域做资源级功能鉴权。
 */
public interface ScheduleAuthorizationPort extends ApplicationPort {

    /**
     * 校验用户在指定资源下是否有权访问，无权抛 {@code AccessDeniedException}。
     *
     * @param userId
     *        操作人
     * @param resourceId
     *        动作级资源码（api.admin.schedules.*）
     */
    void ensureResourceGranted(String userId, String resourceId);

}