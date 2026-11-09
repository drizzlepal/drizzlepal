package com.drizzlepal.commons.rpc.dubbo;

import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.RpcContext;

/**
 * Dubbo 附件上下文代理：统一把跨 RPC 透传的数据收口到单个 attachment key 上， 避免多个 key 分散读写。
 */
public final class DubboAttachmentContext {

    /** 统一 RPC 附件 envelope 的 key。 */
    public static final String ATTACHMENT_KEY = "drizzlepal-rpc-context";

    /** envelope 内 traceId 字段的 key。 */
    public static final String TRACE_ID_KEY = "traceId";

    /** envelope 内 authorization 字段的 key。 */
    public static final String AUTHORIZATION_KEY = "authorization";

    private DubboAttachmentContext() {}

    /** 获取客户端 traceId。 */
    public static String getClientTraceId() {
        return getString(RpcContext.getClientAttachment(), TRACE_ID_KEY);
    }

    /** 设置客户端 traceId。 */
    public static void setClientTraceId(String traceId) {
        setString(RpcContext.getClientAttachment(), TRACE_ID_KEY, traceId);
    }

    /** 获取客户端 authorization。 */
    public static String getClientAuthorization() {
        return getString(RpcContext.getClientAttachment(), AUTHORIZATION_KEY);
    }

    /** 设置客户端 authorization。 */
    public static void setClientAuthorization(String authorization) {
        setString(RpcContext.getClientAttachment(), AUTHORIZATION_KEY, authorization);
    }

    /** 清除客户端上下文。 */
    public static void clearClientContext() {
        RpcContext.getClientAttachment().removeAttachment(ATTACHMENT_KEY);
    }

    /** 获取服务 authorization。 */
    public static String getServiceAuthorization() {
        return getString(RpcContext.getServiceContext(), AUTHORIZATION_KEY);
    }

    /** 设置服务 authorization。 */
    public static void setServiceAuthorization(String authorization) {
        setString(RpcContext.getServiceContext(), AUTHORIZATION_KEY, authorization);
    }

    /** 获取服务端 authorization。 */
    public static String getServerAuthorization() {
        return getString(RpcContext.getServerAttachment(), AUTHORIZATION_KEY);
    }

    /** 设置服务端 authorization。 */
    public static void setServerAuthorization(String authorization) {
        setString(RpcContext.getServerAttachment(), AUTHORIZATION_KEY, authorization);
    }

    /** 清除提供者上下文。 */
    public static void clearProviderContext() {
        RpcContext.getServiceContext().removeAttachment(ATTACHMENT_KEY);
        RpcContext.getServerAttachment().removeAttachment(ATTACHMENT_KEY);
    }

    /** 获取调用 traceId。 */
    public static String getInvocationTraceId(Invocation invocation) {
        return getString(invocation, TRACE_ID_KEY);
    }

    /** 获取调用 authorization。 */
    public static String getInvocationAuthorization(Invocation invocation) {
        return getString(invocation, AUTHORIZATION_KEY);
    }

    /** 从附件中读取字符串值。 */
    private static String getString(RpcContext attachment, String key) {
        Map<String, String> context = contextMap(attachment.getObjectAttachment(ATTACHMENT_KEY));
        return context.get(key);
    }

    /** 从 Invocation 中读取字符串值。 */
    private static String getString(Invocation invocation, String key) {
        Map<String, String> context = contextMap(invocation.getObjectAttachment(ATTACHMENT_KEY));
        return context.get(key);
    }

    /** 将字符串值写入附件。 */
    private static void setString(RpcContext attachment, String key, String value) {
        Map<String, String> context = contextMap(attachment.getObjectAttachment(ATTACHMENT_KEY));
        if (value == null || value.isBlank()) {
            context.remove(key);
        } else {
            context.put(key, value);
        }
        if (context.isEmpty()) {
            attachment.removeAttachment(ATTACHMENT_KEY);
        } else {
            attachment.setObjectAttachment(ATTACHMENT_KEY, context);
        }
    }

    /** 将对象附件解析为字符串映射。 */
    @SuppressWarnings("unchecked")
    private static Map<String, String> contextMap(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, String> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() instanceof String key && entry.getValue() instanceof String stringValue) {
                    result.put(key, stringValue);
                }
            }
            return result;
        }
        return new LinkedHashMap<>();
    }

}
