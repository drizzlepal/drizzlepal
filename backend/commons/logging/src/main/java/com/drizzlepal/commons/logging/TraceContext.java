package com.drizzlepal.commons.logging;

import java.util.Map;
import java.util.function.Consumer;

import org.slf4j.MDC;

import com.alibaba.fastjson2.JSON;

public class TraceContext {

    private String traceId;

    private String clientIp;

    private String domainTraceDesc;

    private Map<String, Object> domainTraceParams;

    private long domainTraceCostMs;

    private int status;

    private String path;

    private String method;

    public static void doWith(Consumer<TraceContext> contextConsumer) {
        TraceContext traceContext;
        String string = MDC.get(TraceContext.class.getName());
        if (string == null) {
            traceContext = new TraceContext();
        } else {
            traceContext = JSON.parseObject(string, TraceContext.class);
        }
        contextConsumer.accept(traceContext);
        MDC.put(TraceContext.class.getName(), JSON.toJSONString(traceContext));
    }

    public void setTraceLogRecord(TraceLogRecord traceLogRecord) {}

    public void setDomainTraceDesc(String desc) {
        this.domainTraceDesc = desc;
    }

    public void setDomainTraceParams(Map<String, Object> params) {
        this.domainTraceParams = params;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public void setClientIp(String ip) {
        this.clientIp = ip;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

}
