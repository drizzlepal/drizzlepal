package com.drizzlepal.commons.logging.sink;

import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.dubbo.common.URL;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcServiceContext;
import org.aspectj.lang.ProceedingJoinPoint;

import com.drizzlepal.commons.logging.TraceLogRequestRecord;

/**
 * Dubbo 调用的请求记录读取器：从 Dubbo RPC 上下文中提取服务接口与方法名，并读取附件中的透传信息，
 * 构造 {@link TraceLogRequestRecord} 用于操作审计日志采集。非 Dubbo 调用线程返回 {@code null}。
 */
public final class DubboRecordReader {

    /**
     * 从 Dubbo RPC 上下文中提取服务接口与方法名，并读取附件中的透传信息，
     * 构造 {@link TraceLogRequestRecord} 用于操作审计日志采集。非 Dubbo 调用线程返回 {@code null}。
     *
     * @param pjp 切入点，用于获取方法签名与上下文
     * @return 请求记录；若当前线程非 Dubbo 调用则返回 {@code null}
     */
    static TraceLogRequestRecord read(ProceedingJoinPoint pjp) {
        RpcServiceContext ctx = RpcContext.getServiceContext();
        URL url = ctx.getUrl();
        if (url == null) {
            return null; // 不是 Dubbo 调用线程
        }
        String uri = "/" + url.getServiceInterface() + "/" + pjp.getSignature().getName();
        Map<String, Object> attachments = new LinkedHashMap<>(RpcContext.getServerAttachment().getObjectAttachments());
        return new TraceLogRequestRecord(uri, attachments, true);
    }
}