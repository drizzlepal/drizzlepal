package com.drizzlepal.commons.logging;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Trace 日志记录，封装追踪码、描述、方法参数与请求记录。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TraceLogRecord {

    /** 追踪码 */
    private String traceCode;

    /** 追踪描述 */
    private String traceDesc;

    /** 方法参数映射（参数名 → 参数值） */
    private Map<String, Object> params;

    /** 请求记录（HTTP/Dubbo 调用上下文） */
    private TraceLogRequestRecord requestRecord;

}
