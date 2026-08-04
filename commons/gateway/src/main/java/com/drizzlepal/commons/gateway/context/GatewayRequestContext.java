package com.drizzlepal.commons.gateway.context;

import jakarta.servlet.http.HttpServletRequest;

import com.drizzlepal.commons.gateway.util.RemoteAddressResolver;
import com.drizzlepal.commons.logging.TraceId;

/**
 * 当前 HTTP 请求的统一上下文：由最外层的 {@code RequestContextFilter} 在请求入口创建并
 * 绑定到当前线程，供网关各过滤器（AccessLog/TrafficStat/RateLimit 等）共享同一份 请求信息（方法、路径、客户端
 * IP、traceId、请求起始时间），请求结束在 {@code finally} 中解绑清理，避免线程复用导致串号。
 */
public class GatewayRequestContext {

    private static final ThreadLocal<GatewayRequestContext> HOLDER = new ThreadLocal<>();

    private final long startTimeMillis;
    private final String method;
    private final String path;
    private final String clientIp;
    private final String traceId;

    public GatewayRequestContext(String method, String path, String clientIp, String traceId) {
        this.startTimeMillis = System.currentTimeMillis();
        this.method = method;
        this.path = path;
        this.clientIp = clientIp;
        this.traceId = traceId;
    }

    /** 从 HTTP 请求构建请求上下文（客户端 IP 统一走 {@link RemoteAddressResolver}）。 */
    public static GatewayRequestContext of(HttpServletRequest request) {
        return new GatewayRequestContext(request.getMethod(), request.getRequestURI(),
                RemoteAddressResolver.resolve(request), TraceId.get());
    }

    /** 绑定当前线程的请求上下文。 */
    public static void bind(GatewayRequestContext context) {
        HOLDER.set(context);
    }

    /** 解绑当前线程的请求上下文（请求结束必须在 finally 中调用）。 */
    public static void unbind() {
        HOLDER.remove();
    }

    /** 获取当前线程绑定的请求上下文，未绑定（非 Web 请求）时返回 {@code null}。 */
    public static GatewayRequestContext current() {
        return HOLDER.get();
    }

    /** 请求起始时间（毫秒，与上下文创建时刻对齐，用于计算总耗时）。 */
    public long getStartTimeMillis() {
        return startTimeMillis;
    }

    /** HTTP 方法（如 GET/POST）。 */
    public String getMethod() {
        return method;
    }

    /** 请求路径（不含查询串）。 */
    public String getPath() {
        return path;
    }

    /** 客户端 IP（已按 {@code X-Forwarded-For} 首个地址解析）。 */
    public String getClientIp() {
        return clientIp;
    }

    /** 当前请求的 traceId（由 TraceIdFilter 写入 MDC 后捕获）。 */
    public String getTraceId() {
        return traceId;
    }

    /** 从请求开始到当前时刻的耗时（毫秒）。 */
    public long costMillis() {
        return System.currentTimeMillis() - startTimeMillis;
    }

}
