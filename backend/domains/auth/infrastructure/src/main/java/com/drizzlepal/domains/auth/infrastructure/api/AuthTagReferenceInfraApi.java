package com.drizzlepal.domains.auth.infrastructure.api;

import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.auth.api.AuthTagReferenceRpcApi;
import com.drizzlepal.domains.auth.api.result.AuthTagReferenceCountRpcApiResult;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationTagInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.ResourceInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingTagInfraMapper;

/**
 * auth 域标签引用门面实现：统计/重映射 resources.tag_id、organization_tag、setting_tag 与
 * data_permission_policy_scope_values（关联表）中的标签引用。
 */
@Component
@DubboService
public class AuthTagReferenceInfraApi implements AuthTagReferenceRpcApi, InfrastructureApi {

    /**
     * 资源持久化 Mapper，用于按标签 ID 统计资源引用
     */
    private final ResourceInfraMapper resourceMapper;

    /**
     * 组织标签持久化 Mapper，用于按标签 ID 统计组织标签引用
     */
    private final OrganizationTagInfraMapper organizationTagMapper;

    /**
     * 配置标签持久化 Mapper，用于按标签 ID 统计配置标签引用
     */
    private final SettingTagInfraMapper settingTagMapper;

    /**
     * 数据权限策略持久化 Mapper，用于按标签 ID 统计策略作用域值引用
     */
    private final DataPermissionPolicyInfraMapper dataPermissionPolicyMapper;

    /**
     * 构造标签引用统计服务实现。
     *
     * @param resourceMapper
     *        资源 Mapper
     * @param organizationTagMapper
     *        组织标签 Mapper
     * @param settingTagMapper
     *        配置标签 Mapper
     * @param dataPermissionPolicyMapper
     *        数据权限策略 Mapper
     */
    public AuthTagReferenceInfraApi(ResourceInfraMapper resourceMapper,
            OrganizationTagInfraMapper organizationTagMapper, SettingTagInfraMapper settingTagMapper,
            DataPermissionPolicyInfraMapper dataPermissionPolicyMapper) {
        this.resourceMapper = resourceMapper;
        this.organizationTagMapper = organizationTagMapper;
        this.settingTagMapper = settingTagMapper;
        this.dataPermissionPolicyMapper = dataPermissionPolicyMapper;
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.tag-metadata.read")
    public AuthTagReferenceCountRpcApiResult countTagReferences(String tagId) {
        return new AuthTagReferenceCountRpcApiResult(resourceMapper.countByTagId(tagId),
                organizationTagMapper.countByTagId(tagId) + settingTagMapper.countByTagId(tagId),
                dataPermissionPolicyMapper.countByTagIdInScopeValues(tagId));
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.tags.update")
    public long remapTagReferences(String fromTagId, String toTagId) {
        long remapped = resourceMapper.remapTagId(fromTagId, toTagId);
        remapped += organizationTagMapper.remapTagId(fromTagId, toTagId);
        remapped += settingTagMapper.remapTagId(fromTagId, toTagId);
        remapped += dataPermissionPolicyMapper.updateScopeValue(fromTagId, toTagId);
        return remapped;
    }

}
