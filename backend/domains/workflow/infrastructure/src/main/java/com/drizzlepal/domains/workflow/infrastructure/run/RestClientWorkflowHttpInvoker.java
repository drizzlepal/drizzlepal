package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.Map;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 基于 {@link RestClient} 的 HTTP 节点调用实现。
 */
@Component
public class RestClientWorkflowHttpInvoker implements WorkflowHttpInvoker {

    private final RestClient restClient;

    /**
     * 构造 HTTP 调用器。
     *
     * @param restClientBuilder
     *        REST 客户端构建器
     */
    public RestClientWorkflowHttpInvoker(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @Override
    public HttpInvokeResult invoke(String method, String url, Map<String, String> headers, Object body) {
        var requestBuilder = restClient.method(HttpMethod.valueOf(method)).uri(url);
        if (headers != null) {
            for (var entry : headers.entrySet()) {
                requestBuilder.header(entry.getKey(), entry.getValue());
            }
        }
        boolean bodyAllowed = !"GET".equals(method) && !"HEAD".equals(method) && body != null;
        if (bodyAllowed) {
            if (body instanceof Map || body instanceof java.util.List) {
                requestBuilder.header("Content-Type", "application/json");
                requestBuilder.body(body);
            } else {
                requestBuilder.body(body.toString());
            }
        }
        var response = requestBuilder.retrieve().onStatus(HttpStatusCode::isError, (req, resp) -> {
            throw new IllegalStateException("HTTP 节点调用失败 status=" + resp.getStatusCode().value());
        }).toEntity(String.class);
        return new HttpInvokeResult(response.getStatusCode().value(), response.getBody(),
                response.getHeaders().toSingleValueMap());
    }
}