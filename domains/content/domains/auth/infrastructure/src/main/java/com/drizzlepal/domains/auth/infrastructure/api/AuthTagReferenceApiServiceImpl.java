package com.drizzlepal.domains.auth.infrastructure.api;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.api.result.ApiAuthTagReferenceCountResult;
import com.drizzlepal.domains.auth.api.service.AuthTagReferenceApiService;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.DataPermissionPolicyMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationTagMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.ResourceMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingTagMapper;
import com.drizzlepal.domains.common.api.service.AbstractApiService;

/**
 * auth 域标签引用门面实现：统计/重映射 resources.tag_id、organization_tag、setting_tag
 * 与 data_permission_policy_scope_values（关联表）中的标签引用。
 */
@Component
@DubboService
public class AuthTagReferenceApiServiceImpl extends AbstractApiService
        implements AuthTagReferenceApiService {

    private final ResourceMapper resourceMapper;

    private final OrganizationTagMapper organizationTagMapper;

    private final SettingTagMapper settingTagMapper;

    private final DataPermissionPolicyMapper dataPermissionPolicyMapper;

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
    public AuthTagReferenceApiServiceImpl(ResourceMapper resourceMapper,
            OrganizationTagMapper organizationTagMapper, SettingTagMapper settingTagMapper,
            DataPermissionPolicyMapper dataPermissionPolicyMapper) {
        this.resourceMapper = resourceMapper;
        this.organizationTagMapper = organizationTagMapper;
        this.settingTagMapper = settingTagMapper;
        this.dataPermissionPolicyMapper = dataPermissionPolicyMapper;
    }

    @Override
    public ApiAuthTagReferenceCountResult countTagReferences(String tagId) {
        return new ApiAuthTagReferenceCountResult(resourceMapper.countByTagId(tagId),
                organizationTagMapper.countByTagId(tagId) + settingTagMapper.countByTagId(tagId),
                dataPermissionPolicyMapper.countByTagIdInScopeValues(tagId));
    }

    @Override
    public long remapTagReferences(String fromTagId, String toTagId) {
        long remapped = resourceMapper.remapTagId(fromTagId, toTagId);
        remapped += organizationTagMapper.remapTagId(fromTagId, toTagId);
        remapped += settingTagMapper.remapTagId(fromTagId, toTagId);
        remapped += dataPermissionPolicyMapper.updateScopeValue(fromTagId, toTagId);
        return remapped;
    }

}
