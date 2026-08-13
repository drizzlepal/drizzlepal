package com.drizzlepal.domains.auth.application.authorization;

import java.util.LinkedHashSet;
import java.util.Set;

import com.drizzlepal.domains.auth.application.repository.AuthQueryRepository;
import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepository;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;

public class AuthorizationServiceImpl implements AuthorizationService {

    private final AuthQueryRepository authQueryRepository;

    private final DataPermissionPolicyRepository dataPermissionPolicyRepository;

    public AuthorizationServiceImpl(AuthQueryRepository authQueryRepository,
            DataPermissionPolicyRepository dataPermissionPolicyRepository) {
        this.authQueryRepository = authQueryRepository;
        this.dataPermissionPolicyRepository = dataPermissionPolicyRepository;
    }

    @Override
    public void ensureResourceGranted(String userId, String resourceId) {
        Set<ResourceId> resourceIds = authQueryRepository.findResourceIdsByUserId(new UserId(userId));
        if (!resourceIds.contains(new ResourceId(resourceId))) {
            throw new AccessDeniedException("无权访问资源: " + resourceId);
        }
    }

    @Override
    public DataScopeType resolveDataScope(String userId, String resourceId) {
        Set<RoleId> roleIds = new LinkedHashSet<>(authQueryRepository.findRoleIdsByUserId(new UserId(userId)));
        if (roleIds.isEmpty()) {
            throw new AccessDeniedException("当前用户未分配角色，无法解析数据权限");
        }
        for (DataPermissionPolicy policy : dataPermissionPolicyRepository.findByRoleIdsAndResourceId(roleIds,
                new ResourceId(resourceId))) {
            if (policy.getScopeType() == DataScopeType.ALL) {
                return DataScopeType.ALL;
            }
        }
        for (DataPermissionPolicy policy : dataPermissionPolicyRepository.findByRoleIdsAndResourceId(roleIds,
                new ResourceId(resourceId))) {
            if (policy.getScopeType() == DataScopeType.SELF) {
                return DataScopeType.SELF;
            }
        }
        throw new AccessDeniedException("未配置数据权限策略: " + resourceId);
    }

    @Override
    public void ensureUserScope(String operatorId, String targetUserId, String resourceId) {
        ensureResourceGranted(operatorId, resourceId);
        DataScopeType dataScopeType = resolveDataScope(operatorId, resourceId);
        if (dataScopeType == DataScopeType.SELF && !operatorId.equals(targetUserId)) {
            throw new AccessDeniedException("仅允许操作自己的用户数据");
        }
    }

}
