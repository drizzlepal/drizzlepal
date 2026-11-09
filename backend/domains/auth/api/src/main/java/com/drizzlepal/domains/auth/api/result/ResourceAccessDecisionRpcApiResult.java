package com.drizzlepal.domains.auth.api.result;

import java.util.Collection;
import java.util.Set;

import com.drizzlepal.domains.common.api.result.RpcApiResult;

/**
 * 跨域资源访问判定结果：判定逻辑收口在 auth 域，消费方直接调用静态方法做薄壳判定。
 */
public class ResourceAccessDecisionRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    /**
     * 是否允许访问该资源。
     */
    private final boolean allowed;

    /**
     * 构造判定结果。
     *
     * @param allowed
     *        是否允许访问
     */
    public ResourceAccessDecisionRpcApiResult(boolean allowed) {
        this.allowed = allowed;
    }

    /** 是否允许访问该资源。 */
    public boolean isAllowed() {
        return allowed;
    }

    /**
     * 判定是否允许访问标签（类别与标签两级 AND，黑名单优先于白名单，类别任一命中）。
     *
     * @param selfOnly
     *        是否仅限自有数据
     * @param operatorId
     *        操作人ID
     * @param tagId
     *        标签ID
     * @param categoryIds
     *        标签所属类别集合
     * @param categoryWhitelist
     *        类别白名单
     * @param categoryBlacklist
     *        类别黑名单
     * @param tagWhitelist
     *        标签白名单
     * @param tagBlacklist
     *        标签黑名单
     * @param createdBy
     *        标签创建人
     * @return 允许访问返回 {@code true}
     */
    public static boolean allowsTag(boolean selfOnly, String operatorId, String tagId, Collection<String> categoryIds,
            Collection<String> categoryWhitelist, Collection<String> categoryBlacklist, Collection<String> tagWhitelist,
            Collection<String> tagBlacklist, String createdBy) {
        if (selfOnly && !operatorId.equals(createdBy)) {
            return false;
        }
        Collection<String> cats = categoryIds == null ? Set.of() : categoryIds;
        if (!blacklistPass(categoryBlacklist, cats)) {
            return false;
        }
        if (!whitelistPass(categoryWhitelist, cats)) {
            return false;
        }
        if (!blacklistPass(tagBlacklist, Set.of(tagId)) || !whitelistPass(tagWhitelist, Set.of(tagId))) {
            return false;
        }
        return true;
    }

    /**
     * 判定是否允许访问标签类别。
     *
     * @param selfOnly
     *        是否仅限自有数据
     * @param operatorId
     *        操作人ID
     * @param categoryId
     *        类别ID
     * @param categoryWhitelist
     *        类别白名单
     * @param categoryBlacklist
     *        类别黑名单
     * @param createdBy
     *        类别创建人
     * @return 允许访问返回 {@code true}
     */
    public static boolean allowsTagCategory(boolean selfOnly, String operatorId, String categoryId,
            Collection<String> categoryWhitelist, Collection<String> categoryBlacklist, String createdBy) {
        if (selfOnly && !operatorId.equals(createdBy)) {
            return false;
        }
        if (!blacklistPass(categoryBlacklist, Set.of(categoryId))) {
            return false;
        }
        return whitelistPass(categoryWhitelist, Set.of(categoryId));
    }

    /**
     * 判定是否允许访问组织资源。
     *
     * @param selfOnly
     *        是否仅限自有数据
     * @param operatorId
     *        操作人ID
     * @param organizationId
     *        组织ID
     * @param organizationWhitelist
     *        组织白名单
     * @param organizationBlacklist
     *        组织黑名单
     * @param createdBy
     *        创建人
     * @return 允许访问返回 {@code true}
     */
    public static boolean allowsOrganization(boolean selfOnly, String operatorId, String organizationId,
            Collection<String> organizationWhitelist, Collection<String> organizationBlacklist, String createdBy) {
        if (selfOnly && !operatorId.equals(createdBy)) {
            return false;
        }
        if (!blacklistPass(organizationBlacklist, Set.of(organizationId))) {
            return false;
        }
        return whitelistPass(organizationWhitelist, Set.of(organizationId));
    }

    /**
     * 判定是否允许访问所有者/资源类型维度。
     *
     * @param ownerWhitelist
     *        所有者白名单
     * @param ownerBlacklist
     *        所有者黑名单
     * @param ownerId
     *        资源所有者ID
     * @param resourceTypeWhitelist
     *        资源类型白名单
     * @param resourceTypeBlacklist
     *        资源类型黑名单
     * @param resourceType
     *        资源类型
     * @return 允许访问返回 {@code true}
     */
    public static boolean allowsOwnerAndResourceType(Collection<String> ownerWhitelist,
            Collection<String> ownerBlacklist, String ownerId, Collection<String> resourceTypeWhitelist,
            Collection<String> resourceTypeBlacklist, String resourceType) {
        if (!blacklistPass(ownerBlacklist, Set.of(ownerId)) || !whitelistPass(ownerWhitelist, Set.of(ownerId))) {
            return false;
        }
        if (!blacklistPass(resourceTypeBlacklist, Set.of(resourceType))
                || !whitelistPass(resourceTypeWhitelist, Set.of(resourceType))) {
            return false;
        }
        return true;
    }

    private static boolean blacklistPass(Collection<String> blacklist, Collection<String> values) {
        return blacklist == null || blacklist.isEmpty() || values.stream().noneMatch(blacklist::contains);
    }

    private static boolean whitelistPass(Collection<String> whitelist, Collection<String> values) {
        return whitelist == null || whitelist.isEmpty() || values.stream().anyMatch(whitelist::contains);
    }

}
