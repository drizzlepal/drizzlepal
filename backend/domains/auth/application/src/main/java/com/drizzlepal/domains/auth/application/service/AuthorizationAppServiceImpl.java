package com.drizzlepal.domains.auth.application.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.drizzlepal.domains.auth.application.dto.DataScopeFilterAppDto;
import com.drizzlepal.domains.auth.application.dto.ResourceAccessAppDto;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicyDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataAccessScopeDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

public class AuthorizationAppServiceImpl implements AuthorizationAppService {

    /**
     * 认证查询仓储
     */
    private final AuthQueryRepositoryDomainRepository authQueryRepository;

    /**
     * 数据权限策略仓储
     */
    private final DataPermissionPolicyRepositoryDomainRepository dataPermissionPolicyRepository;

    /** 领域日志。 */
    private final DomainLogger domainLogger;

    /** 构造AuthorizationAppServiceImpl。 */
    public AuthorizationAppServiceImpl(AuthQueryRepositoryDomainRepository authQueryRepository,
            DataPermissionPolicyRepositoryDomainRepository dataPermissionPolicyRepository, DomainLogger domainLogger) {
        this.authQueryRepository = authQueryRepository;
        this.dataPermissionPolicyRepository = dataPermissionPolicyRepository;
        this.domainLogger = domainLogger;
    }

    @Override
    public void ensureResourceGranted(String userId, String resourceId) {
        if (!isResourceGranted(userId, resourceId)) {
            throw new AccessDeniedException("无权访问资源: " + resourceId);
        }
        domainLogger.auditEvent(DomainLogger.EVENT_PERMISSION_GRANTED,
                Map.of(DomainLogger.FIELD_USER_ID, userId, DomainLogger.FIELD_RESOURCE_ID, resourceId,
                        DomainLogger.FIELD_RESULT, "granted", DomainLogger.FIELD_REASON, "资源权限检查通过"));
    }

    @Override
    public boolean isResourceGranted(String userId, String resourceId) {
        Set<ResourceIdDomainValueObj> resourceIds = authQueryRepository
                .findResourceIdsByUserId(new UserIdDomainValueObj(userId));
        return resourceIds.contains(new ResourceIdDomainValueObj(resourceId));
    }

    @Override
    public DataScopeTypeDomainEnum resolveDataScope(String userId, String resourceId) {
        Set<RoleIdDomainValueObj> roleIds = new LinkedHashSet<>(
                authQueryRepository.findRoleIdsByUserId(new UserIdDomainValueObj(userId)));
        if (roleIds.isEmpty()) {
            throw new AccessDeniedException("当前用户未分配角色，无法解析数据权限");
        }
        List<DataPermissionPolicyDomainAggregate> policies = dataPermissionPolicyRepository
                .findByRoleIdsAndResourceId(roleIds, new ResourceIdDomainValueObj(resourceId));
        for (DataPermissionPolicyDomainAggregate policy : policies) {
            if (policy.getScopeType() == DataScopeTypeDomainEnum.ALL) {
                return DataScopeTypeDomainEnum.ALL;
            }
        }
        for (DataPermissionPolicyDomainAggregate policy : policies) {
            if (policy.getScopeType() == DataScopeTypeDomainEnum.SELF) {
                return DataScopeTypeDomainEnum.SELF;
            }
        }
        throw new AccessDeniedException("未配置数据权限策略: " + resourceId);
    }

    @Override
    public DataScopeFilterAppDto resolveDataScopeFilter(String userId, String resourceId) {
        Set<RoleIdDomainValueObj> roleIds = new LinkedHashSet<>(
                authQueryRepository.findRoleIdsByUserId(new UserIdDomainValueObj(userId)));
        if (roleIds.isEmpty()) {
            throw new AccessDeniedException("当前用户未分配角色，无法解析数据权限");
        }
        List<DataPermissionPolicyDomainAggregate> policies = dataPermissionPolicyRepository
                .findByRoleIdsAndResourceId(roleIds, new ResourceIdDomainValueObj(resourceId));
        if (policies.isEmpty()) {
            domainLogger.auditEvent(DomainLogger.EVENT_DATA_SCOPE_RESOLVED,
                    Map.of(DomainLogger.FIELD_USER_ID, userId, DomainLogger.FIELD_RESOURCE_ID, resourceId,
                            DomainLogger.FIELD_RESULT, "resolved", DomainLogger.FIELD_REASON, "无数据权限策略配置，允许全部"));
            return DataScopeFilterAppDto.allowAll();
        }
        domainLogger.auditEvent(DomainLogger.EVENT_DATA_SCOPE_RESOLVED,
                Map.of(DomainLogger.FIELD_USER_ID, userId, DomainLogger.FIELD_RESOURCE_ID, resourceId,
                        DomainLogger.FIELD_RESULT, "resolved", DomainLogger.FIELD_REASON, "数据权限策略已解析"));
        return toFilter(normalizeScope(policies));
    }

    @Override
    public void ensureUserScope(String operatorId, String targetUserId, String resourceId) {
        ensureResourceGranted(operatorId, resourceId);
        DataScopeFilterAppDto filter = resolveDataScopeFilter(operatorId, resourceId);
        if (filter.isSelfOnly() && !operatorId.equals(targetUserId)) {
            throw new AccessDeniedException("仅允许操作自己的用户数据");
        }
        domainLogger.auditEvent(DomainLogger.EVENT_USER_SCOPE_CHECKED,
                Map.of(DomainLogger.FIELD_USER_ID, operatorId, DomainLogger.FIELD_RESOURCE_ID, resourceId,
                        DomainLogger.FIELD_RESULT, "granted", DomainLogger.FIELD_REASON, "用户作用域检查通过"));
    }

    @Override
    public ResourceAccessAppDto resolveResourceAccess(String userId, String resourceId) {
        Set<ResourceIdDomainValueObj> resourceIds = authQueryRepository
                .findResourceIdsByUserId(new UserIdDomainValueObj(userId));
        boolean granted = resourceIds.contains(new ResourceIdDomainValueObj(resourceId));
        if (!granted) {
            return new ResourceAccessAppDto(false, null);
        }
        domainLogger.auditEvent(DomainLogger.EVENT_RESOURCE_ACCESS_GRANTED,
                Map.of(DomainLogger.FIELD_USER_ID, userId, DomainLogger.FIELD_RESOURCE_ID, resourceId,
                        DomainLogger.FIELD_RESULT, "granted", DomainLogger.FIELD_REASON, "资源访问权限已授权"));
        Set<RoleIdDomainValueObj> roleIds = new LinkedHashSet<>(
                authQueryRepository.findRoleIdsByUserId(new UserIdDomainValueObj(userId)));
        List<DataPermissionPolicyDomainAggregate> policies = dataPermissionPolicyRepository
                .findByRoleIdsAndResourceId(roleIds, new ResourceIdDomainValueObj(resourceId));
        if (policies.isEmpty()) {
            return new ResourceAccessAppDto(true, null);
        }
        return new ResourceAccessAppDto(true, normalizeScope(policies));
    }

    /**
     * 把多角色策略归一化为统一 {@link DataAccessScopeDomainValueObj}（黑名单优先，类别与标签两级 AND）。
     *
     * @param policies 角色数据权限策略列表
     * @return 归一化后的数据访问范围
     */
    private DataAccessScopeDomainValueObj normalizeScope(List<DataPermissionPolicyDomainAggregate> policies) {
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
        for (DataPermissionPolicyDomainAggregate policy : policies) {
            DataScopeTypeDomainEnum scopeType = policy.getScopeType();
            if (scopeType == DataScopeTypeDomainEnum.ALL) {
                hasAll = true;
            } else if (scopeType == DataScopeTypeDomainEnum.SELF) {
                selfOnly = true;
            } else if (scopeType == DataScopeTypeDomainEnum.TAG_CATEGORY_ID_WHITELIST) {
                categoryWhitelist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeTypeDomainEnum.TAG_CATEGORY_ID_BLACKLIST) {
                categoryBlacklist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeTypeDomainEnum.TAG_ID_WHITELIST) {
                tagWhitelist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeTypeDomainEnum.TAG_ID_BLACKLIST) {
                tagBlacklist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeTypeDomainEnum.ORGANIZATION_ID_WHITELIST) {
                organizationWhitelist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeTypeDomainEnum.ORGANIZATION_ID_BLACKLIST) {
                organizationBlacklist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeTypeDomainEnum.OWNER_ID_WHITELIST) {
                ownerWhitelist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeTypeDomainEnum.OWNER_ID_BLACKLIST) {
                ownerBlacklist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeTypeDomainEnum.RESOURCE_TYPE_WHITELIST) {
                resourceTypeWhitelist.addAll(policy.getScopeValues());
            } else if (scopeType == DataScopeTypeDomainEnum.RESOURCE_TYPE_BLACKLIST) {
                resourceTypeBlacklist.addAll(policy.getScopeValues());
            }
        }
        if (hasAll) {
            // ALL 只清空对应维度的白/黑名单限制，不短路放行整条 scope。
            return new DataAccessScopeDomainValueObj(selfOnly, Set.of(), Set.of(), Set.of(), Set.of(), Set.of(),
                    Set.of(), Set.of(), Set.of(), Set.of(), Set.of());
        }
        return new DataAccessScopeDomainValueObj(selfOnly, categoryWhitelist, categoryBlacklist, tagWhitelist,
                tagBlacklist, organizationWhitelist, organizationBlacklist, ownerWhitelist, ownerBlacklist,
                resourceTypeWhitelist, resourceTypeBlacklist);
    }

    private static DataScopeFilterAppDto toFilter(DataAccessScopeDomainValueObj scope) {
        if (scope == null) {
            return DataScopeFilterAppDto.allowAll();
        }
        return new DataScopeFilterAppDto(scope.isSelfOnly(), scope.getCategoryBlacklist(), scope.getTagBlacklist(),
                scope.getOrganizationBlacklist(), scope.getOwnerBlacklist(), scope.getResourceTypeBlacklist());
    }

}
