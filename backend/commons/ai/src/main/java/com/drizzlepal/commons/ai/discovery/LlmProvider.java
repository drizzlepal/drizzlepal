package com.drizzlepal.commons.ai.discovery;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * models.dev API 响应的 provider 结构。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class LlmProvider {

    /** Provider ID */
    private String id;
    /** Provider 名称 */
    private String name;
    /** 文档链接 */
    private String doc;
    /** API 基础地址 */
    private String api;
    /** 所需环境变量名列表 */
    private List<String> env;
    /** npm 包名 */
    private String npm;
    /** 模型元数据映射（modelId -> LlmModel） */
    private Map<String, LlmModel> models;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDoc() {
        return doc;
    }

    public void setDoc(String doc) {
        this.doc = doc;
    }

    public String getApi() {
        return api;
    }

    public void setApi(String api) {
        this.api = api;
    }

    public List<String> getEnv() {
        return env;
    }

    public void setEnv(List<String> env) {
        this.env = env;
    }

    public String getNpm() {
        return npm;
    }

    public void setNpm(String npm) {
        this.npm = npm;
    }

    public Map<String, LlmModel> getModels() {
        return models;
    }

    public void setModels(Map<String, LlmModel> models) {
        this.models = models;
    }
}
