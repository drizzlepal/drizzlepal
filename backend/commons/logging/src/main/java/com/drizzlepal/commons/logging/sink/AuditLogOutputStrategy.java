package com.drizzlepal.commons.logging.sink;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.slf4j.Marker;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.LogMarkers;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.domains.audit.api.LogRpcApi;
import com.drizzlepal.domains.audit.api.command.AuditLogRpcApiCommand;
import com.drizzlepal.domains.audit.api.command.TraceLogRpcApiCommand;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Context;

/**
 * 审计日志输出策略
 *
 */
public class AuditLogOutputStrategy implements LogOutputStrategy {

    /**
     * 模型
     */
    private final String model;

    /**
     * 网关模型标识（model + ":GATEWAY"）
     */
    private final String modelGateway;

    /**
     * 日志服务
     */
    private final LogRpcApi logRpcApi;

    /**
     * 构造函数
     *
     * @param model     模型
     * @param logRpcApi 日志服务
     */
    public AuditLogOutputStrategy(String model, LogRpcApi logRpcApi) {
        this.model = model;
        this.modelGateway = model + ":GATEWAY";
        this.logRpcApi = logRpcApi;
    }

    /**
     * 获取名称
     *
     * @return 名称
     */
    @Override
    public String name() {
        return "AuditLogOutputStrategy";
    }

    /**
     * 初始化
     *
     * @param context 上下文
     */
    @Override
    public void start(Context context) {
        LogUtils.info("审计日志策略初始化 name: {}  model:{}", name(), model);
    }

    /** 未知用户占位文案。 */
    public static final String UNKNOW = "未知！";

    /** 结构化认证审计事件分隔符：审计日志消息约定为「事件类型|JSON 载荷」。 */
    public static final String AUDIT_EVENT_SEPARATOR = "|";

    /** 事件类型：登录成功（与 DomainLogger 端口事件类型常量对齐，值同 audit 域 LoginAuditEventTypeDomainValueObj；本模块不依赖 common-domain）。 */
    public static final String EVENT_LOGIN_SUCCESS = "LOGIN_SUCCESS";

    /** 事件类型：登录失败（密码错误/账号不存在/账号停用），对应 {@code DomainLogger.EVENT_LOGIN_FAIL}。 */
    public static final String EVENT_LOGIN_FAIL = "LOGIN_FAIL";

    /** 事件类型：登录失败（账号锁定），对应 {@code DomainLogger.EVENT_LOGIN_LOCKED}。 */
    public static final String EVENT_LOGIN_LOCKED = "LOGIN_LOCKED";

    /** 事件类型：退出登录（单会话），对应 {@code DomainLogger.EVENT_LOGOUT}。 */
    public static final String EVENT_LOGOUT = "LOGOUT";

    /** 事件类型：退出全部登录，对应 {@code DomainLogger.EVENT_LOGOUT_ALL}。 */
    public static final String EVENT_LOGOUT_ALL = "LOGOUT_ALL";

    /** 事件类型：刷新令牌被拒（过期/吊销/会话失效），对应 {@code DomainLogger.EVENT_REFRESH_REJECT}。 */
    public static final String EVENT_REFRESH_REJECT = "REFRESH_REJECT";

    /** 载荷字段：登录标识（用户名/用户编码），对应 {@code DomainLogger.FIELD_IDENTIFIER}。 */
    public static final String FIELD_IDENTIFIER = "identifier";

    /** 载荷字段：用户编码，对应 {@code DomainLogger.FIELD_USER_ID}。 */
    public static final String FIELD_USER_ID = "userId";

    /** 载荷字段：用户名，对应 {@code DomainLogger.FIELD_USERNAME}。 */
    public static final String FIELD_USERNAME = "username";

    /** 载荷字段：会话标识，对应 {@code DomainLogger.FIELD_SESSION_ID}。 */
    public static final String FIELD_SESSION_ID = "sessionId";

    /** 载荷字段：登录终端，对应 {@code DomainLogger.FIELD_TERMINAL}。 */
    public static final String FIELD_TERMINAL = "terminal";

    /** 载荷字段：设备标识，对应 {@code DomainLogger.FIELD_DEVICE_ID}。 */
    public static final String FIELD_DEVICE_ID = "deviceId";

    /** 载荷字段：客户端 IP，对应 {@code DomainLogger.FIELD_CLIENT_IP}。 */
    public static final String FIELD_CLIENT_IP = "clientIp";

    /** 载荷字段：浏览器 UA，对应 {@code DomainLogger.FIELD_USER_AGENT}。 */
    public static final String FIELD_USER_AGENT = "userAgent";

    /** 载荷字段：失败原因，对应 {@code DomainLogger.FIELD_REASON}。 */
    public static final String FIELD_REASON = "reason";

    /** 事件发生时间格式（ISO-8601 含毫秒，audit 侧 LocalDateTime.parse 直接兼容）。 */
    private static final DateTimeFormatter EVENT_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS");

    /**
     * 输出
     *
     * @param event 日志事件
     */
    @Override
    public void output(ILoggingEvent event) {
        List<Marker> markerList = event.getMarkerList();
        for (Marker marker : markerList) {
            if (LogMarkers.isKnownCategory(marker.getName())) {
                if (LogMarkers.AUDIT.equals(marker)) {
                    outputAuditLog(event);
                } else if (LogMarkers.TRACE.equals(marker)) {
                    logRpcApi.recordTraceLog(new TraceLogRpcApiCommand(LogContext.getTraceId().get(),
                            LocalDateTime.ofInstant(
                                    Instant.ofEpochMilli(
                                            LogContext.getTraceEndAt().orElseGet(System::currentTimeMillis)),
                                    ZoneId.systemDefault()),
                            LogContext.getUserId().orElseGet(() -> UNKNOW),
                            LogContext.getUsername().orElseGet(() -> UNKNOW),
                            LogContext.getGatewayFlag().get() ? modelGateway : model,
                            LogContext.getInterfaceDesc().orElseGet(() -> "-"), LogContext.getInterfaceCode().get(),
                            LogContext.getHttpPath().get(), LogUtils.toJson(LogContext.getInterfaceParams().get()),
                            LogContext.getResult().orElse(null), LogContext.getErrorCode().orElse(null),
                            LogContext.getRemoteClientIp().get(), LogContext.getUserAgent().orElseGet(() -> UNKNOW),
                            LogContext.getDeviceId().orElseGet(() -> UNKNOW),
                            LogContext.getTraceCostMs().get().intValue()));
                }
                return;
            }
        }
        // 系统运行日志（WARN/ERROR → runtime_logs）由 RuntimeLogCollectorAppender 直接挂 root logger 采集，
        // 本策略只处理被 markerStrategies 路由进来的 AUDIT/TRACE 分类事件，勿在此重复采集系统运行日志。
    }

    /**
     * 处理认证审计事件：按「事件类型|JSON 载荷」约定解析消息并上送审计域认证日志。
     *
     * <p>
     * 载荷字段见 FIELD_* 常量，缺失项回退 {@link LogContext}（Appender 工作线程已按事件 MDC 快照恢复，
     * 读取安全）。非结构化审计日志（如切面的方法级审计文本）不满足事件约定，仅由 file 策略落审计文件，
     * 不上送登录日志。采集契约：绝不向外抛异常；本方法打日志不得再带 AUDIT/TRACE Marker，避免路由回环。
     * </p>
     *
     * @param event 日志事件
     */
    private void outputAuditLog(ILoggingEvent event) {
        String message = event.getFormattedMessage();
        int separatorIndex = message.indexOf(AUDIT_EVENT_SEPARATOR);
        String eventType = separatorIndex > 0 ? message.substring(0, separatorIndex).trim() : "";
        String payloadJson = separatorIndex > 0 ? message.substring(separatorIndex + 1).trim() : "";
        if (!isAuditEventType(eventType)) {
            LogUtils.debug("非结构化审计日志，仅落审计文件不上送登录日志: {}", message);
            return;
        }
        try {
            JSONObject payload = JSON.parseObject(payloadJson);
            String occurredAt = LocalDateTime
                    .ofInstant(Instant.ofEpochMilli(event.getTimeStamp()), ZoneId.systemDefault())
                    .format(EVENT_TIME_FORMAT);
            logRpcApi.recordAuditLog(new AuditLogRpcApiCommand(LogContext.getTraceId().orElseGet(TraceId::generate),
                    occurredAt, eventType,
                    firstNonBlank(payload.getString(FIELD_IDENTIFIER), payload.getString(FIELD_USER_ID)),
                    firstNonBlank(payload.getString(FIELD_USER_ID), LogContext.getUserId().orElse(null)),
                    firstNonBlank(payload.getString(FIELD_USERNAME), LogContext.getUsername().orElse(null)),
                    payload.getString(FIELD_SESSION_ID), firstNonBlank(payload.getString(FIELD_TERMINAL), "WEB"),
                    firstNonBlank(payload.getString(FIELD_DEVICE_ID), LogContext.getDeviceId().orElse(null)),
                    firstNonBlank(payload.getString(FIELD_CLIENT_IP), LogContext.getRemoteClientIp().orElse(null)),
                    firstNonBlank(payload.getString(FIELD_USER_AGENT), LogContext.getUserAgent().orElse(null)),
                    firstNonBlank(payload.getString(FIELD_REASON), payloadJson)));
        } catch (Exception exception) {
            LogUtils.warn("记录认证审计事件失败 eventType={} payload={}", eventType, payloadJson);
        }
    }

    /**
     * 判断事件类型字符串是否为本策略已知的认证事件类型（EVENT_* 常量之一）。
     *
     * @param eventType 事件类型字符串
     * @return 是否为已知认证事件类型
     */
    private boolean isAuditEventType(String eventType) {
        return EVENT_LOGIN_SUCCESS.equals(eventType) || EVENT_LOGIN_FAIL.equals(eventType)
                || EVENT_LOGIN_LOCKED.equals(eventType) || EVENT_LOGOUT.equals(eventType)
                || EVENT_LOGOUT_ALL.equals(eventType) || EVENT_REFRESH_REJECT.equals(eventType);
    }

    /**
     * 取第一个非空白字符串，均空白时返回 {@code null}。
     *
     * @param first  优先值
     * @param second 回退值
     * @return 第一个非空白字符串，均空白时为 null
     */
    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second != null && !second.isBlank() ? second : null;
    }

}
