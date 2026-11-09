package com.drizzlepal.domains.auth.api.result;

import com.drizzlepal.domains.common.api.result.RpcApiResult;

/**
 * auth 域标签引用计数结果：统计某标签在 auth 域被引用的次数。
 *
 * <p>
 * 覆盖三处引用：资源标签 {@code resources.tag_id}、组织标签 {@code organization_tag}、 数据权限策略
 * {@code data_permission_policies.scope_values}（仅 TAG_ID_* 策略）。
 * </p>
 */
public class AuthTagReferenceCountRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    /**
     * 资源标签引用次数。
     */
    private final long resourceReferences;

    /**
     * 组织标签引用次数。
     */
    private final long organizationReferences;

    /**
     * 数据权限策略标签引用次数。
     */
    private final long dataPolicyReferences;

    /**
     * 构造 auth 域标签引用计数结果。
     *
     * @param resourceReferences
     *        资源标签引用数
     * @param organizationReferences
     *        组织标签引用数
     * @param dataPolicyReferences
     *        数据权限策略引用数
     */
    public AuthTagReferenceCountRpcApiResult(long resourceReferences, long organizationReferences,
            long dataPolicyReferences) {
        this.resourceReferences = resourceReferences;
        this.organizationReferences = organizationReferences;
        this.dataPolicyReferences = dataPolicyReferences;
    }

    /** 获取资源标签引用次数。 */
    public long getResourceReferences() {
        return resourceReferences;
    }

    /** 获取组织标签引用次数。 */
    public long getOrganizationReferences() {
        return organizationReferences;
    }

    /** 获取数据权限策略标签引用次数。 */
    public long getDataPolicyReferences() {
        return dataPolicyReferences;
    }

    /**
     * auth 域引用总数（三处之和）。
     *
     * @return 引用总数
     */
    public long getTotal() {
        return resourceReferences + organizationReferences + dataPolicyReferences;
    }

}
