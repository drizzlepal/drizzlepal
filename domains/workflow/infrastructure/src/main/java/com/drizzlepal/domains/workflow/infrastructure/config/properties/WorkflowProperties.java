package com.drizzlepal.domains.workflow.infrastructure.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** 工作流配置。 */
@ConfigurationProperties(prefix = "drizzlepal.workflow")
public class WorkflowProperties {

    /** Agent 节点调用 LLM 的基础地址（OpenAI 兼容接口）。 */
    private String llmBaseUrl = "https://api.openai.com/v1";

    /** Agent 节点调用 LLM 的 API Key。 */
    private String llmApiKey = "";

    /** Agent 节点调用 LLM 的模型名。 */
    private String llmModel = "gpt-4o-mini";

    /** HTTP 节点请求超时（秒）。 */
    private int httpTimeoutSeconds = 180;

    public String getLlmBaseUrl() {
        return llmBaseUrl;
    }

    public void setLlmBaseUrl(String llmBaseUrl) {
        this.llmBaseUrl = llmBaseUrl;
    }

    public String getLlmApiKey() {
        return llmApiKey;
    }

    public void setLlmApiKey(String llmApiKey) {
        this.llmApiKey = llmApiKey;
    }

    public String getLlmModel() {
        return llmModel;
    }

    public void setLlmModel(String llmModel) {
        this.llmModel = llmModel;
    }

    public int getHttpTimeoutSeconds() {
        return httpTimeoutSeconds;
    }

    public void setHttpTimeoutSeconds(int httpTimeoutSeconds) {
        this.httpTimeoutSeconds = httpTimeoutSeconds;
    }

}