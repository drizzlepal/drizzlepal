package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.Map;

/**
 * HTTP 节点调用的基础设施端口：将实际 HTTP 通信能力与节点编排解耦，便于单元测试注入替身。
 */
public interface WorkflowHttpInvoker {

    /**
     * 执行一次 HTTP 调用。
     *
     * @param method
     *        HTTP 方法（GET/POST/PUT/DELETE 等）
     * @param url
     *        目标地址
     * @param headers
     *        请求头（可为空）
     * @param body
     *        请求体（可为 null；Map/List 序列化为 JSON）
     * @return 响应结果
     */
    HttpInvokeResult invoke(String method, String url, Map<String, String> headers, Object body);

    /**
     * HTTP 调用响应。
     *
     * @param statusCode
     *        状态码
     * @param body
     *        响应体
     * @param headers
     *        响应头
     */
    record HttpInvokeResult(int statusCode, String body, Map<String, String> headers) { }
}