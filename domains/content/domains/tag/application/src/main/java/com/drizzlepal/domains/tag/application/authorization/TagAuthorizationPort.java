package com.drizzlepal.domains.tag.application.authorization;

import java.util.Collection;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

public interface TagAuthorizationPort extends ApplicationPort {

    void ensureResourceGranted(String userId, String resourceId);

    boolean isResourceGranted(String userId, String resourceId);

    TagDataScopeResult resolveDataScope(String userId, String resourceId);

    void ensureTagInScope(String operatorId, String tagId, Collection<String> categoryIds, String createdBy,
            String resourceId);

    void ensureTagCategoryInScope(String operatorId, String categoryId, String createdBy, String resourceId);

}
