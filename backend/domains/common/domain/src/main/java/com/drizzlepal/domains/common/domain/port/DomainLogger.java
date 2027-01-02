package com.drizzlepal.domains.common.domain.port;

import java.util.Map;

public interface DomainLogger extends DomainPort {

    /** 事件类型：登录成功（与 audit 域 AuthAuditEventTypeDomainValueObj 对齐）。 */
    String EVENT_LOGIN_SUCCESS = "LOGIN_SUCCESS";

    /** 事件类型：登录失败（密码错误/账号不存在/账号停用）。 */
    String EVENT_LOGIN_FAIL = "LOGIN_FAIL";

    /** 事件类型：登录失败（账号锁定）。 */
    String EVENT_LOGIN_LOCKED = "LOGIN_LOCKED";

    /** 事件类型：退出登录（单会话）。 */
    String EVENT_LOGOUT = "LOGOUT";

    /** 事件类型：退出全部登录。 */
    String EVENT_LOGOUT_ALL = "LOGOUT_ALL";

    /** 事件类型：刷新令牌被拒（过期/吊销/会话失效）。 */
    String EVENT_REFRESH_REJECT = "REFRESH_REJECT";

    /** 事件类型：资源权限检查通过（权限校验未抛异常）。 */
    String EVENT_PERMISSION_GRANTED = "PERMISSION_GRANTED";

    /** 事件类型：资源权限检查拒绝（切面校验无权限）。 */
    String EVENT_PERMISSION_DENIED = "PERMISSION_DENIED";

    /** 事件类型：资源访问授权（resolveResourceAccess 返回 granted=true）。 */
    String EVENT_RESOURCE_ACCESS_GRANTED = "RESOURCE_ACCESS_GRANTED";

    /** 事件类型：数据权限范围解析成功（resolveDataScopeFilter 正常返回）。 */
    String EVENT_DATA_SCOPE_RESOLVED = "DATA_SCOPE_RESOLVED";

    /** 事件类型：用户作用域检查通过（ensureUserScope 未抛异常）。 */
    String EVENT_USER_SCOPE_CHECKED = "USER_SCOPE_CHECKED";

    /** 载荷字段：登录标识（用户名/用户编码）。 */
    String FIELD_IDENTIFIER = "identifier";

    /** 载荷字段：用户编码。 */
    String FIELD_USER_ID = "userId";

    /** 载荷字段：用户名。 */
    String FIELD_USERNAME = "username";

    /** 载荷字段：会话标识。 */
    String FIELD_SESSION_ID = "sessionId";

    /** 载荷字段：登录终端。 */
    String FIELD_TERMINAL = "terminal";

    /** 载荷字段：设备标识。 */
    String FIELD_DEVICE_ID = "deviceId";

    /** 载荷字段：客户端 IP。 */
    String FIELD_CLIENT_IP = "clientIp";

    /** 载荷字段：浏览器 UA。 */
    String FIELD_USER_AGENT = "userAgent";

    /** 载荷字段：资源标识（菜单/页面/按钮/接口等资源编码）。 */
    String FIELD_RESOURCE_ID = "resourceId";

    /** 载荷字段：操作结果（granted/denied/resolved 等）。 */
    String FIELD_RESULT = "result";

    /** 载荷字段：失败原因/操作描述。 */
    String FIELD_REASON = "reason";

    /**
     * 记录接口访问日志。
     *
     * @param startMs 开始时间毫秒
     * @param desc    操作描述
     * @param params  请求参数
     */
    void trace(long startMs, String desc, Map<String, Object> params);

    /**
     * 记录审计日志。
     *
     * @param format 日志格式
     * @param args   日志参数
     */
    void audit(String format, Object... args);

    /**
     * 记录结构化认证审计事件：适配实现应按「事件类型|JSON 载荷」约定（解析方为 commons/logging 的
     * AuditLogOutputStrategy）序列化载荷后落审计日志；默认实现退化为拼接文本审计，不影响业务。
     *
     * @param eventType 事件类型（EVENT_* 常量，与 audit 域 AuthAuditEventTypeDomainValueObj 对齐）
     * @param payload   载荷映射（FIELD_* 键，允许缺省，缺失字段由审计侧回退日志上下文）
     */
    default void auditEvent(String eventType, Map<String, Object> payload) {
        // 手动构造标准 JSON 载荷，避免依赖外部 JSON 库（domain 层不可依赖 commons/logging）。
        // 输出格式：事件类型|{"key":"value",...}，供 commons/logging 的 AuditLogOutputStrategy 解析上送。
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : payload.entrySet()) {
            if (!first) {
                json.append(",");
            }
            first = false;
            json.append('"').append(entry.getKey()).append('"').append(':');
            Object value = entry.getValue();
            if (value == null) {
                json.append("null");
            } else if (value instanceof String) {
                json.append('"').append(((String) value).replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
            } else {
                json.append(value);
            }
        }
        json.append('}');
        audit("{}", eventType + "|" + json);
    }

    /**
     * 记录调试日志。
     *
     * @param format 日志格式
     * @param args   日志参数
     */
    void debug(String format, Object... args);

    /**
     * 记录信息日志。
     *
     * @param format 日志格式
     * @param args   日志参数
     */
    void info(String format, Object... args);

    /**
     * 记录警告日志。
     *
     * @param format 日志格式
     * @param args   日志参数
     */
    void warn(String format, Object... args);

    /**
     * 记录错误日志。
     *
     * @param format 日志格式
     * @param args   日志参数
     */
    void error(String format, Object... args);

    /**
     * 记录错误日志。
     *
     * @param throwable 异常
     * @param format    日志格式
     * @param args      日志参数
     */
    void error(Throwable throwable, String format, Object... args);

}
