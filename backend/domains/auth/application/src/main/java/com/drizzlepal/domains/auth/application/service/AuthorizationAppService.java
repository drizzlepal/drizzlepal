package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.auth.application.dto.DataScopeFilterAppDto;
import com.drizzlepal.domains.auth.application.dto.ResourceAccessAppDto;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;

public interface AuthorizationAppService extends ApplicationService {

    /** 确保资源已授权。 */
    void ensureResourceGranted(String userId, String resourceId);

    /** 判断资源是否已授权。 */
    boolean isResourceGranted(String userId, String resourceId);

    /**
     * 解析数据范围类型（deprecated：多策略合成后无法用单枚举表达，新代码用 {@link #resolveDataScopeFilter}）。
     */
    @Deprecated
    DataScopeTypeDomainEnum resolveDataScope(String userId, String resourceId);

    /**
     * 解析归一化数据范围过滤器（selfOnly + 各黑名单集合）。
     *
     * @param userId
     *        用户ID
     * @param resourceId
     *        资源ID
     * @return 数据范围过滤器；无策略配置时返回 {@link DataScopeFilterAppDto#allowAll()}
     */
    DataScopeFilterAppDto resolveDataScopeFilter(String userId, String resourceId);

    /** 确保用户数据范围。 */
    void ensureUserScope(String operatorId, String targetUserId, String resourceId);

    /** 解析资源访问权限。 */
    ResourceAccessAppDto resolveResourceAccess(String userId, String resourceId);

}
