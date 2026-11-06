package com.drizzlepal.domains.auth.application.model;

import java.util.Set;

import com.drizzlepal.domains.common.application.model.ApplicationModel;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 资源访问缓存值（JSON 可序列化快照；按缓存场景填充其中一组字段）。
 */
@Data
@AllArgsConstructor
public class CachedAccessAppModel implements ApplicationModel {

    /** 是否授权。 */
    Boolean granted;

    /** 数据权限范围类型。 */
    String dataScopeType;

    /** 是否仅自身数据。 */
    String selfOnly;

    /** 类别白名单。 */
    Set<String> categoryWhitelist;

    /** 类别黑名单。 */
    Set<String> categoryBlacklist;

    /** 标签白名单。 */
    Set<String> tagWhitelist;

    /** 标签黑名单。 */
    Set<String> tagBlacklist;

    /** 组织白名单。 */
    Set<String> organizationWhitelist;

    /** 组织黑名单。 */
    Set<String> organizationBlacklist;

    /** 所有者白名单。 */
    Set<String> ownerWhitelist;

    /** 所有者黑名单。 */
    Set<String> ownerBlacklist;

    /** 资源类型白名单。 */
    Set<String> resourceTypeWhitelist;

    /** 资源类型黑名单。 */
    Set<String> resourceTypeBlacklist;

}
