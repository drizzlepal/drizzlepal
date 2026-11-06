package com.drizzlepal.commons.logging;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 请求记录，封装 HTTP/Dubbo 调用的 URI、请求头及是否为 Dubbo 调用的标志。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TraceLogRequestRecord {

    /** 请求 URI，如 {@code /com.drizzlepal.xxx.Service/method} */
    private String uri;

    /** 请求头映射（头名 → 头值，敏感头已脱敏） */
    private Map<String, Object> headers;

    /** 是否为 Dubbo RPC 调用 */
    private Boolean isDubboRpc;

}
