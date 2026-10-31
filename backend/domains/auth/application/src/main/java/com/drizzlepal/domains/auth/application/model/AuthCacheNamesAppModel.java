package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.application.model.ApplicationModel;

/** 权限缓存区域名常量。 */
public final class AuthCacheNamesAppModel implements ApplicationModel {

    /** 用户角色集合（key=userId）。 */
    public static final String ROLE_IDS = "auth-role-ids";

    /** 用户权限集合（key=userId）。 */
    public static final String PERMISSION_IDS = "auth-permission-ids";

    /** 用户资源集合（key=userId）。 */
    public static final String RESOURCE_IDS = "auth-resource-ids";

    /** 资源访问判定与数据权限解析结果（key=userId:resourceId）。 */
    public static final String RESOURCE_ACCESS = "auth-resource-access";

    private AuthCacheNamesAppModel() {}

}
