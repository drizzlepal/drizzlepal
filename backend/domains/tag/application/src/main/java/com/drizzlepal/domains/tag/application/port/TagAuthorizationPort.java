package com.drizzlepal.domains.tag.application.port;

import java.util.Collection;

import com.drizzlepal.domains.common.application.port.ApplicationPort;
import com.drizzlepal.domains.tag.application.dto.TagDataScopeResult;

public interface TagAuthorizationPort extends ApplicationPort {

    void ensureResourceGranted(String userId, String resourceId);

    boolean isResourceGranted(String userId, String resourceId);

    TagDataScopeResult resolveDataScope(String userId, String resourceId);

    void ensureTagInScope(String operatorId, String tagId, Collection<String> categoryIds, String createdBy,
            String resourceId);

    void ensureTagCategoryInScope(String operatorId, String categoryId, String createdBy, String resourceId);

}
