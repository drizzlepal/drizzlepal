package com.drizzlepal.domains.tag.application.port;

import java.util.Collection;

import com.drizzlepal.domains.common.application.port.ApplicationPort;
import com.drizzlepal.domains.tag.application.dto.TagDataScopeAppDto;

public interface TagAuthorizationAppPort extends ApplicationPort {

    /** 确保资源已授权。 */
    void ensureResourceGranted(String userId, String resourceId);

    /** 判断资源是否已授权。 */
    boolean isResourceGranted(String userId, String resourceId);

    /** 解析数据范围。 */
    TagDataScopeAppDto resolveDataScope(String userId, String resourceId);

    /** 确保标签在数据范围内。 */
    void ensureTagInScope(String operatorId, String tagId, Collection<String> categoryIds, String createdBy,
            String resourceId);

    /** 确保标签类别在数据范围内。 */
    void ensureTagCategoryInScope(String operatorId, String categoryId, String createdBy, String resourceId);

}
