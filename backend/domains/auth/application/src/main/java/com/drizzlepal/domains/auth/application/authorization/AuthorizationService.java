package com.drizzlepal.domains.auth.application.authorization;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import com.drizzlepal.domains.auth.domain.model.enums.DataScopeType;

public interface AuthorizationService extends ApplicationService {

    void ensureResourceGranted(String userId, String resourceId);

    boolean isResourceGranted(String userId, String resourceId);

    DataScopeType resolveDataScope(String userId, String resourceId);

    void ensureUserScope(String operatorId, String targetUserId, String resourceId);

    ResourceAccessResult resolveResourceAccess(String userId, String resourceId);

}
