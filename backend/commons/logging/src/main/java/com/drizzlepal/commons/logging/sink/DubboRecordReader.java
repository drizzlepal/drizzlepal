package com.drizzlepal.commons.logging.sink;

import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.dubbo.common.URL;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcServiceContext;
import org.aspectj.lang.ProceedingJoinPoint;

import com.drizzlepal.commons.logging.TraceLogRequestRecord;

public final class DubboRecordReader {
    static TraceLogRequestRecord read(ProceedingJoinPoint pjp) {
        RpcServiceContext ctx = RpcContext.getServiceContext();
        URL url = ctx.getUrl();
        if (url == null) {
            return null; // 不是 Dubbo 调用线程
        }
        String uri = "/" + url.getServiceInterface() + "/" + pjp.getSignature().getName();
        Map<String, Object> attachments = new LinkedHashMap<>(RpcContext.getServerAttachment().getObjectAttachments());
        return new TraceLogRequestRecord(uri, "DUBBO", attachments);
    }
}