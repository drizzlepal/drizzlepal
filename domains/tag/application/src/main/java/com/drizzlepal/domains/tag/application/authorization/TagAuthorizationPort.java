package com.drizzlepal.domains.tag.application.authorization;

public interface TagAuthorizationPort {

    void ensureResourceGranted(String userId, String resourceId);

    TagDataScopeResult resolveDataScope(String userId, String resourceId);

    void ensureTagInScope(String operatorId, String tagId, String categoryId, String createdBy, String resourceId);

    void ensureTagCategoryInScope(String operatorId, String categoryId, String createdBy, String resourceId);

}
