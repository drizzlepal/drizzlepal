package com.drizzlepal.domains.auth.application.model;

import java.util.Set;
import com.drizzlepal.domains.common.application.model.ApplicationModel;

/**
 * 资源访问缓存值（JSON 可序列化快照；按缓存场景填充其中一组字段）。
 *
 * @param granted
 *        功能权限判定（null 表示未缓存该判定）
 * @param dataScopeType
 *        数据权限范围枚举名，"DENIED" 表示未配置策略；仅数据范围解析缓存时使用
 * @param selfOnly
 *        数据范围 selfOnly 快照（"true"/"false"）；仅资源访问解析缓存时使用
 * @param categoryWhitelist
 *        类别白名单
 * @param categoryBlacklist
 *        类别黑名单
 * @param tagWhitelist
 *        标签白名单
 * @param tagBlacklist
 *        标签黑名单
 */

public record CachedAccessAppModel(Boolean granted, String dataScopeType, String selfOnly,
        Set<String> categoryWhitelist, Set<String> categoryBlacklist, Set<String> tagWhitelist,
        Set<String> tagBlacklist, Set<String> organizationWhitelist, Set<String> organizationBlacklist,
        Set<String> ownerWhitelist, Set<String> ownerBlacklist, Set<String> resourceTypeWhitelist,
        Set<String> resourceTypeBlacklist) implements ApplicationModel {}
