package com.drizzlepal.domains.auth.application.port;

import com.drizzlepal.domains.auth.application.model.AuthLoginAuditEventAppModel;
import com.drizzlepal.domains.common.application.port.ApplicationPort;

/**
 * 认证审计上报端口：由应用服务在认证事件发生时调用，基础设施适配器投递到 audit 域。
 *
 * <p>
 * 采集契约：实现方必须吞掉全部异常（缓冲有界、满则丢弃），审计采集绝不影响认证主流程；
 * audit 域不可用（如单体未部署审计模块）时自动降级为本地日志（warn）。
 * </p>
 */
public interface LoginAuditRecorderAppPort extends ApplicationPort {

    /**
     * 上报一条认证审计事件。
     *
     * @param event
     *        认证审计事件
     */
    void record(AuthLoginAuditEventAppModel event);

}
