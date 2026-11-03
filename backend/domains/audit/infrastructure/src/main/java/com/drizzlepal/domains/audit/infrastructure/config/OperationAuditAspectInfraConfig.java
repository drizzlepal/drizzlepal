package com.drizzlepal.domains.audit.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import java.time.LocalDateTime;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.AuditRecordPolicyChecker;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.audit.application.dto.OperationAuditAppDto;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 操作审计切面：拦截标注 {@link AuditLog} 的方法，采集模块/动作/参数脱敏摘要并异步入队。
 */
@Aspect
@Component
public class OperationAuditAspectInfraConfig implements InfrastructureConfig {

    private static final String RESULT_SUCCESS = "SUCCESS";

    private static final String RESULT_FAIL = "FAIL";

    private final AuditIngestAppService ingestService;

    private final TokenContextProvider tokenContextProvider;

    private final AuditBlacklistInfraConfig blacklist;

    private final AuditRecordPolicyChecker auditRecordPolicyChecker;

    /**
     * 构造操作审计切面。
     *
     * @param ingestService
     *        审计采集应用服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     * @param blacklist
     *        操作审计黑名单（站长大屏取数等高频接口默认不记录）
     * @param auditRecordPolicyChecker
     *        操作审计记录策略检查器（由 {@link AuditLog} 注解属性 {@code recordPolicy} 驱动，通用能力）
     */
    public OperationAuditAspectInfraConfig(AuditIngestAppService ingestService,
            TokenContextProvider tokenContextProvider, AuditBlacklistInfraConfig blacklist,
            AuditRecordPolicyChecker auditRecordPolicyChecker) {
        this.ingestService = ingestService;
        this.tokenContextProvider = tokenContextProvider;
        this.blacklist = blacklist;
        this.auditRecordPolicyChecker = auditRecordPolicyChecker;
    }

    /**
     * 环绕通知：执行目标方法并采集审计事件。
     *
     * @param joinPoint
     *        切点
     * @param auditLog
     *        审计注解
     * @return 目标方法返回值
     * @throws Throwable
     *         目标方法异常（透传不打断业务，审计失败仅记录丢弃）
     */
    @Around("@annotation(com.drizzlepal.commons.logging.AuditLog)")
    public Object aroundAnnotated(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();
        String result = RESULT_SUCCESS;
        String errorCode = null;
        try {
            return joinPoint.proceed();
        } catch (Throwable exception) {
            result = RESULT_FAIL;
            errorCode = exception.getClass().getSimpleName();
            throw exception;
        } finally {
            enqueueAuditEvent(joinPoint, result, errorCode, (int) (System.currentTimeMillis() - start));
        }
    }

    private void enqueueAuditEvent(ProceedingJoinPoint joinPoint, String result, String errorCode, int costMs) {
        try {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            AuditLog annotation = signature.getMethod().getAnnotation(AuditLog.class);
            GatewayRequestContext gateway = GatewayRequestContext.current();
            AccessToken token = tokenContextProvider.get().orElse(null);
            String module = StringUtils.hasText(annotation.module())
                    ? annotation.module()
                    : moduleOf(signature.getDeclaringType().getSimpleName());
            String action = StringUtils.hasText(annotation.action())
                    ? annotation.action()
                    : signature.getMethod().getName();
            // 从当前请求上下文中提取客户端 IP、HTTP 方法、请求路径、traceId；缺省时回退到 null
            String clientIp = gateway == null ? null : gateway.getClientIp();
            String httpMethod = gateway == null ? null : gateway.getMethod();
            String path = gateway == null ? null : gateway.getPath();
            // 按注解属性 {@link AuditLog#recordPolicy()} 判断是否记录（通用能力，下沉 commons/logging）
            if (path != null && !auditRecordPolicyChecker.shouldRecord(annotation, path)) {
                return;
            }
            // 黑名单命中（配置文件方式兜底）时静默丢弃，不记录操作审计
            if (path != null && !blacklist.shouldRecord(path)) {
                return;
            }
            String traceId = gateway == null ? null : gateway.getTraceId();
            // 若请求上下文未绑定 traceId，直接从 MDC 获取（TraceIdFilter 已设置）或自动生成
            if (traceId == null) {
                traceId = TraceId.getOrCreate();
            }
            String deviceId = gateway == null ? null : gateway.getDeviceId();
            // 从当前请求属性中获取 userAgent
            String userAgent = null;
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                HttpServletRequest request = attributes.getRequest();
                if (request != null) {
                    userAgent = request.getHeader("User-Agent");
                }
            }
            ingestService.enqueueOperation(
                    new OperationAuditAppDto(null, traceId, LocalDateTime.now(),
                            token == null ? null : token.getUserId(), token == null ? null : token.getUsername(),
                            module, action, httpMethod, path, annotation.targetType(),
                            null, AuditParamsDigestInfraConfig.digest(joinPoint.getArgs()), result, errorCode, clientIp,
                            userAgent, deviceId, costMs));
        } catch (RuntimeException exception) {
            LogUtils.warn("采集操作审计事件失败 result={} reason={}", result, exception.getMessage());
        }
    }

    private String moduleOf(String declaringClassSimpleName) {
        String className = declaringClassSimpleName;
        if (className.endsWith("Controller")) {
            className = className.substring(0, className.length() - "Controller".length());
        }
        return className.toLowerCase();
    }
}
