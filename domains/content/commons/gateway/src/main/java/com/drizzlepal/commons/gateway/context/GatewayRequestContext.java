package com.drizzlepal.commons.gateway.context;

/**
 * 当前 HTTP 请求的统一上下文：纯值对象，由 MVC 或 Reactive 过滤器在请求入口创建。
 * <ul>
 * <li>MVC（Servlet）场景：由 {@code RequestContextFilter} 构建并绑定到 ThreadLocal， 各过滤器通过
 * {@link #bind}/{@link #unbind}/{@link #current} 访问；</li>
 * <li>Reactive（WebFlux）场景：由 {@code RequestContextWebFilter} 构建并存入
 * {@code ServerWebExchange.getAttributes()}，过滤器通过
 * {@link com.drizzlepal.commons.gateway.reactive.GatewayExchangeContext}
 * 访问。</li>
 * </ul>
 */
public class GatewayRequestContext {

    private static final ThreadLocal<GatewayRequestContext> HOLDER = new ThreadLocal<>();

    private final long startTimeMillis;
    private final String method;
    private final String path;
    private final String clientIp;
    private final String traceId;
    private final String deviceId;

    /**
     * 构造请求上下文。
     */
    public GatewayRequestContext(String method, String path, String clientIp, String traceId, String deviceId) {
        this.startTimeMillis = System.currentTimeMillis();
        this.method = method;
        this.path = path;
        this.clientIp = clientIp;
        this.traceId = traceId;
        this.deviceId = deviceId;
    }

    /** 绑定当前线程的请求上下文（MVC 专用）。 */
    public static void bind(GatewayRequestContext context) {
        HOLDER.set(context);
    }

    /** 解绑当前线程的请求上下文（MVC 专用，请求结束必须在 finally 中调用）。 */
    public static void unbind() {
        HOLDER.remove();
    }

    /** 获取当前线程绑定的请求上下文，未绑定时返回 {@code null}。 */
    public static GatewayRequestContext current() {
        return HOLDER.get();
    }

    /** 请求起始时间（毫秒）。 */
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

    /** 客户端 IP。 */
    public String getClientIp() {
        return clientIp;
    }

    /** 当前请求的 traceId。 */
    public String getTraceId() {
        return traceId;
    }

    /** 当前请求的前端设备指纹（浏览器端 {@code X-Device-Id} 请求头，未设置时为 {@code null}）。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 从请求开始到当前时刻的耗时（毫秒）。 */
    public long costMillis() {
        return System.currentTimeMillis() - startTimeMillis;
    }

}
