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

    /**
     * 获取 Provider ID。
     *
     * @return Provider ID
     */
    public String getId() {
        return id;
    }

    /**
     * 设置 Provider ID。
     *
     * @param id Provider ID
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 获取 Provider 名称。
     *
     * @return Provider 名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置 Provider 名称。
     *
     * @param name Provider 名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取文档链接。
     *
     * @return 文档链接
     */
    public String getDoc() {
        return doc;
    }

    /**
     * 设置文档链接。
     *
     * @param doc 文档链接
     */
    public void setDoc(String doc) {
        this.doc = doc;
    }

    /**
     * 获取 API 基础地址。
     *
     * @return API 基础地址
     */
    public String getApi() {
        return api;
    }

    /**
     * 设置 API 基础地址。
     *
     * @param api API 基础地址
     */
    public void setApi(String api) {
        this.api = api;
    }

    /**
     * 获取所需环境变量名列表。
     *
     * @return 环境变量名列表
     */
    public List<String> getEnv() {
        return env;
    }

    /**
     * 设置所需环境变量名列表。
     *
     * @param env 环境变量名列表
     */
    public void setEnv(List<String> env) {
        this.env = env;
    }

    /**
     * 获取 npm 包名。
     *
     * @return npm 包名
     */
    public String getNpm() {
        return npm;
    }

    /**
     * 设置 npm 包名。
     *
     * @param npm npm 包名
     */
    public void setNpm(String npm) {
        this.npm = npm;
    }

    /**
     * 获取模型元数据映射。
     *
     * @return 模型元数据映射（modelId -> LlmModel）
     */
    public Map<String, LlmModel> getModels() {
        return models;
    }

    /**
     * 设置模型元数据映射。
     *
     * @param models 模型元数据映射
     */
    public void setModels(Map<String, LlmModel> models) {
        this.models = models;
    }
}
