package com.drizzlepal.domains.audit.api.service;

import com.drizzlepal.domains.audit.api.command.ApiLoginAuditCommand;
import com.drizzlepal.domains.common.api.service.ApiService;

/**
 * audit 域跨域审计门面：接收各业务域推送的结构化审计事件（当前为认证事件），由 audit 域异步批量落库。
 *
 * <p>
 * 采集契约：调用方失败不抛异常（内部队列有界，超量丢弃并本地计数），审计采集绝不影响业务主流程； audit
 * 域自身内核为无状态入队，落库由域内调度器批量完成。
 * </p>
 */
public interface AuditLogApiService extends ApiService {

    /**
     * 上报一条认证审计事件（登录成功/失败/锁定/登出/刷新拒绝）。
     *
     * @param command
     *        审计事件命令
     */
    void recordLoginAudit(ApiLoginAuditCommand command);

}
