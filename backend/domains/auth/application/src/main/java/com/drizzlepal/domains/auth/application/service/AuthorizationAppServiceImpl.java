package com.drizzlepal.domains.auth.application.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.application.dto.DataScopeFilterAppDto;
import com.drizzlepal.domains.auth.application.dto.ResourceAccessAppDto;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataAccessScope;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepository;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepository;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.application.service.ApplicationService;

public class AuthorizationAppServiceImpl implements AuthorizationAppService, ApplicationService {

    private final AuthQueryRepository authQueryRepository;

    private final DataPermissionPolicyRepository dataPermissionPolicyRepository;

    public AuthorizationAppServiceImpl(AuthQueryRepository authQueryRepository,
            DataPermissionPolicyRepository dataPermissionPolicyRepository) {
        this.authQueryRepository = authQueryRepository;
        this.dataPermissionPolicyRepository = dataPermissionPolicyRepository;
    }

    @Override
    public void ensureResourceGranted(String userId, String resourceId) {
        if (!isResourceGranted(userId, resourceId)) {
            throw new AccessDeniedException("无权访问资源: " + resourceId);
        }
    }

    @Override
    public boolean isResourceGranted(String userId, String resourceId) {
        Set<ResourceId> resourceIds = authQueryRepository.findResourceIdsByUserId(new UserId(userId));
        return resourceIds.contains(new ResourceId(resourceId));
    }

    @Override
    public DataScopeType resolveDataScope(String userId, String resourceId) {
        Set<RoleId> roleIds = new LinkedHashSet<>(authQueryRepository.findRoleIdsByUserId(new UserId(userId)));
        if (roleIds.isEmpty()) {
            throw new AccessDeniedException("当前用户未分配角色，无法解析数据权限");
        }
        List<DataPermissionPolicy> policies = dataPermissionPolicyRepository.findByRoleIdsAndResourceId(roleIds,
                new ResourceId(resourceId));
        for (DataPermissionPolicy policy : policies) {
            if (policy.getScopeType() == DataScopeType.ALL) {
                return DataScopeType.ALL;
            }
        }
        for (DataPermissionPolicy policy : policies) {
            if (policy.getScopeType() == DataScopeType.SELF) {
                return DataScopeType.SELF;
            }
        }
        throw new AccessDeniedException("未配置数据权限策略: " + resourceId);
    }

    @Override
    public DataScopeFilterAppDto resolveDataScopeFilter(String userId, String resourceId) {
        Set<RoleId> roleIds = new LinkedHashSet<>(authQueryRepository.findRoleIdsByUserId(new UserId(userId)));
        if (roleIds.isEmpty()) {
            throw new AccessDeniedException("当前用户未分配角色，无法解析数据权限");
        }
        List<DataPermissionPolicy> policies = dataPermissionPolicyRepository.findByRoleIdsAndResourceId(roleIds,
                new ResourceId(resourceId));
        if (policies.isEmpty()) {
            return DataScopeFilterAppDto.allowAll();
        }
        return toFilter(normalizeScope(policies));
    }

    @Override
    public void ensureUserScope(String operatorId, String targetUserId, String resourceId) {
        ensureResourceGranted(operatorId, resourceId);
        DataScopeFilterAppDto filter = resolveDataScopeFilter(operatorId, resourceId);
        if (filter.isSelfOnly() && !operatorId.equals(targetUserId)) {
            throw new AccessDeniedException("仅允许操作自己的用户数据");
        }
    }

    @Override
    public ResourceAccessAppDto resolveResourceAccess(String userId, String resourceId) {
        Set<ResourceId> resourceIds = authQueryRepository.findResourceIdsByUserId(new UserId(userId));
        boolean granted = resourceIds.contains(new ResourceId(resourceId));
        if (!granted) {
            return new ResourceAccessAppDto(false, null);
        }
        Set<RoleId> roleIds = new LinkedHashSet<>(authQueryRepository.findRoleIdsByUserId(new UserId(userId)));
        List<DataPermissionPolicy> policies = dataPermissionPolicyRepository.findByRoleIdsAndResourceId(roleIds,
                new ResourceId(resourceId));
        if (policies.isEmpty()) {
            return new ResourceAccessAppDto(true, null);
        }
        return new ResourceAccessAppDto(true, normalizeScope(policies));
    }

    /**
     * 把多角色策略归一化为统一 {@link DataAccessScope}（黑名单优先，类别与标签两级 AND）。
     *
     * @param policies 角色数据权限策略列表
     * @return 归一化后的数据访问范围
     */
    private DataAccessScope normalizeScope(List<DataPermissionPolicy> policies) {
        Set<String> categoryWhitelist = new LinkedHashSet<>();
        Set<String> categoryBlacklist = new LinkedHashSet<>();
        Set<String> tagWhitelist = new LinkedHashSet<>();
        Set<String> tagBlacklist = new LinkedHashSet<>();
        Set<String> organizationWhitelist = new LinkedHashSet<>();
        Set<String> organizationBlacklist = new LinkedHashSet<>();
        Set<String> ownerWhitelist = new LinkedHashSet<>();
        Set<String> ownerBlacklist = new LinkedHashSet<>();
        Set<String> resourceTypeWhitelist = new LinkedHashSet<>();
        Set<String> resourceTypeBlacklist = new LinkedHashSet<>();
        boolean selfOnly = false;
        boolean hasAll = false;
        for (DataPermissionPolicy policy : policies) {
            DataScopeType scopeType = policy.getScopeType();
            if (scopeType == DataScopeType.ALL) {
                hasAll = true;
            } else if (scopeType == DataScopeType.SELF) {
                selfOnly = true;
            } else if (scopeType == DataScopeType.TAG_CATEGORY_ID_WHITELIST) {
                categoryWhitelist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeType.TAG_CATEGORY_ID_BLACKLIST) {
                categoryBlacklist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeType.TAG_ID_WHITELIST) {
                tagWhitelist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeType.TAG_ID_BLACKLIST) {
                tagBlacklist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeType.ORGANIZATION_ID_WHITELIST) {
                organizationWhitelist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeType.ORGANIZATION_ID_BLACKLIST) {
                organizationBlacklist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeType.OWNER_ID_WHITELIST) {
                ownerWhitelist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeType.OWNER_ID_BLACKLIST) {
                ownerBlacklist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeType.RESOURCE_TYPE_WHITELIST) {
                resourceTypeWhitelist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeType.RESOURCE_TYPE_BLACKLIST) {
                resourceTypeBlacklist.addAll(policy.getScopeValues());
            }
        }
        if (hasAll) {
            // ALL 只清空对应维度的白/黑名单限制，不短路放行整条 scope。
            return new DataAccessScope(selfOnly, Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), Set.of(),
                    Set.of(), Set.of(), Set.of());
        }
        return new DataAccessScope(selfOnly, categoryWhitelist, categoryBlacklist, tagWhitelist, tagBlacklist,
                organizationWhitelist, organizationBlacklist, ownerWhitelist, ownerBlacklist, resourceTypeWhitelist,
                resourceTypeBlacklist);
    }

    private static DataScopeFilterAppDto toFilter(DataAccessScope scope) {
        if (scope == null) {
            return DataScopeFilterAppDto.allowAll();
        }
        return new DataScopeFilterAppDto(scope.isSelfOnly(), scope.getCategoryBlacklist(), scope.getTagBlacklist(),
                scope.getOrganizationBlacklist(), scope.getOwnerBlacklist(), scope.getResourceTypeBlacklist());
    }

}
