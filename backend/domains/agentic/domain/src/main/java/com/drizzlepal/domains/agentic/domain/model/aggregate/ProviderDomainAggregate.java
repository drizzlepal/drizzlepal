package com.drizzlepal.domains.agentic.domain.model.aggregate;

import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 模型提供商聚合。
 *
 * <p>
 * 封装外部 LLM 服务的连接信息与默认模型。<br>
 * api_key 以密文形式持久化，仅在创建/更新时由应用层传入明文。<br>
 * 通过 {@link #isAvailable()} 判断是否已启用且可对话使用。
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ProviderDomainAggregate extends AbstractAuditableAggregate {

    /** 提供商 ID。 */
    private ProviderIdDomainValueObj id;

    /** 提供商名称。 */
    private String name;

    /** 服务基础地址。 */
    private String baseUrl;

    /** 密文 api_key。 */
    private String apiKeyEncrypted;

    /** 默认模型。 */
    private String defaultModel;

    /** 是否启用。 */
    private Boolean enabled;

    /**
     * 全字段构造。
     *
     * @param name
     *        提供商名称
     * @param baseUrl
     *        服务地址
     * @param apiKeyEncrypted
     *        密文 api_key
     * @param defaultModel
     *        默认模型
     * @param enabled
     *        是否启用
     */
    public ProviderDomainAggregate(ProviderIdDomainValueObj id, String name, String baseUrl, String apiKeyEncrypted,
            String defaultModel, Boolean enabled) {
        this.id = id;
        this.name = textRequired(name, "提供商名称不能为空");
        this.baseUrl = textRequired(baseUrl, "base_url 不能为空");
        this.apiKeyEncrypted = apiKeyEncrypted;
        this.defaultModel = defaultModel;
        this.enabled = enabled != null ? enabled : true;
    }

    /** 创建新的提供商实例。明文 api_key 将在持久化前被加密。 */
    public static ProviderDomainAggregate create(String name, String baseUrl, String apiKeyEncrypted,
            String defaultModel) {
        ProviderDomainAggregate provider = new ProviderDomainAggregate(ProviderIdDomainValueObj.newId(), name, baseUrl,
                apiKeyEncrypted, defaultModel, true);
        provider.markCreated("system");
        return provider;
    }

    /** 更新提供商连接信息；api_key 传 null 时保持原值。 */
    public void update(String name, String baseUrl, String apiKeyEncrypted, String defaultModel) {
        this.name = textRequired(name, "提供商名称不能为空");
        this.baseUrl = textRequired(baseUrl, "base_url 不能为空");
        if (apiKeyEncrypted != null) {
            this.apiKeyEncrypted = apiKeyEncrypted;
        }
        this.defaultModel = defaultModel;
        this.markUpdated("system");
    }

    /** 逻辑删除提供商。 */
    public void delete() {
        this.enabled = false;
        this.markDeleted("system");
    }

    /** 是否可用（已启用且未删除）。 */
    public boolean isAvailable() {
        return Boolean.TRUE.equals(this.enabled);
    }

    private static String textRequired(String value, String errorMessage) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(errorMessage);
        }
        return value;
    }
}