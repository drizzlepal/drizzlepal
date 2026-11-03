package com.drizzlepal.domains.audit.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import com.drizzlepal.commons.gateway.context.GatewayRequestContext;
import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.audit.application.dto.OperationAuditAppDto;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;

/**
 * 管理端写操作审计兜底拦截器：显式标注 {@link AuditLog} 的方法交给 AOP 切面， 其余 {@code /api/admin/**}
 * 写请求（登记跨域模式下）补充记录请求级操作日志，避免漏采。
 */
public class AdminOperationAuditInterceptorInfraConfig implements HandlerInterceptor, InfrastructureConfig {

    private final AuditIngestAppService ingestService;

    private final TokenContextProvider tokenContextProvider;

    private final AuditBlacklistInfraConfig blacklist;

    /**
     * 构造兜底拦截器。
     *
     * @param ingestService
     *        审计采集应用服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     * @param blacklist
     *        操作审计黑名单（站长大屏取数等高频接口默认不记录）
     */
    public AdminOperationAuditInterceptorInfraConfig(AuditIngestAppService ingestService,
            TokenContextProvider tokenContextProvider, AuditBlacklistInfraConfig blacklist) {
        this.ingestService = ingestService;
        this.tokenContextProvider = tokenContextProvider;
        this.blacklist = blacklist;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            Exception ex) {
        if (!(handler instanceof HandlerMethod handlerMethod) || !isWriteMethod(request)) {
            return;
        }
        if (handlerMethod.getMethod().isAnnotationPresent(AuditLog.class)) {
            // 显式注解的事件由 AOP 切面采集，避免重复
            return;
        }
        try {
            enqueueFallbackEvent(request, response, handlerMethod);
        } catch (RuntimeException exception) {
            LogUtils.warn("采集兜底操作审计失败 path={} reason={}", request.getRequestURI(), exception.getMessage());
        }
    }

    private boolean isWriteMethod(HttpServletRequest request) {
        return !"GET".equals(request.getMethod()) && !"HEAD".equals(request.getMethod());
    }

    private void enqueueFallbackEvent(HttpServletRequest request, HttpServletResponse response,
            HandlerMethod handlerMethod) {
        // 黑名单命中（站长大屏取数等高频接口）时静默丢弃，不记录操作审计
        if (!blacklist.shouldRecord(request.getRequestURI())) {
            return;
        }
        GatewayRequestContext gateway = GatewayRequestContext.current();
        AccessToken token = tokenContextProvider.get().orElse(null);
        boolean success = response.getStatus() < 400;
        ingestService.enqueueOperation(new OperationAuditAppDto(null, gateway == null ? null : gateway.getTraceId(),
                LocalDateTime.now(), token == null ? null : token.getUserId(),
                token == null ? null : token.getUsername(), moduleOf(handlerMethod), request.getMethod(),
                request.getMethod(), request.getRequestURI(), null, null, paramsDigestOf(request),
                success ? "SUCCESS" : "FAIL", null, gateway == null ? null : gateway.getClientIp(),
                request.getHeader("User-Agent"), gateway == null ? null : gateway.getDeviceId(),
                gateway == null ? 0 : (int) gateway.costMillis()));
    }

    private String moduleOf(HandlerMethod handlerMethod) {
        String simpleName = handlerMethod.getBeanType().getSimpleName();
        if (simpleName.endsWith("Controller")) {
            simpleName = simpleName.substring(0, simpleName.length() - "Controller".length());
        }
        return simpleName.toLowerCase();
    }

    private String paramsDigestOf(HttpServletRequest request) {
        Map<String, String[]> parameters = request.getParameterMap();
        if (parameters.isEmpty()) {
            return "";
        }
        Map<String, Object> flattened = parameters.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue()[0]));
        return AuditParamsDigestInfraConfig.digest((Object) flattened);
    }
}
