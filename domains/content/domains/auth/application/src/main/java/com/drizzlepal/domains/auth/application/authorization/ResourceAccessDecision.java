package com.drizzlepal.domains.auth.application.authorization;

import java.util.Collection;
import java.util.Set;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

/**
 * 统一资源访问判定结果：把数据权限判定收口到 auth 单点，消费方只做薄壳映射。
 */
public class ResourceAccessDecision extends AbstractApplicationResult {

    private final boolean allowed;

    /**
     * 构造判定结果。
     *
     * @param allowed
     *        是否允许访问
     */
    public ResourceAccessDecision(boolean allowed) {
        this.allowed = allowed;
    }

    public boolean isAllowed() {
        return allowed;
    }

    /**
     * 判定是否允许访问标签（类别与标签两级 AND，黑名单优先于白名单，类别任一命中）。
     *
     * @param scope
     *        数据访问范围
     * @param operatorId
     *        操作人ID
     * @param tagId
     *        标签ID
     * @param categoryIds
     *        标签所属类别集合
     * @param createdBy
     *        标签创建人
     * @return 允许访问返回 {@code true}
     */
    public static boolean allowsTag(DataAccessScope scope, String operatorId, String tagId,
            Collection<String> categoryIds, String createdBy) {
        if (scope == null) {
            return true;
        }
        if (scope.isSelfOnly() && !operatorId.equals(createdBy)) {
            return false;
        }
        Collection<String> cats = categoryIds == null ? Set.of() : categoryIds;
        if (!scope.getCategoryBlacklist().isEmpty() && cats.stream().anyMatch(scope.getCategoryBlacklist()::contains)) {
            return false;
        }
        if (!scope.getCategoryWhitelist().isEmpty()
                && cats.stream().noneMatch(scope.getCategoryWhitelist()::contains)) {
            return false;
        }
        if (!scope.getTagBlacklist().isEmpty() && scope.getTagBlacklist().contains(tagId)) {
            return false;
        }
        if (!scope.getTagWhitelist().isEmpty() && !scope.getTagWhitelist().contains(tagId)) {
            return false;
        }
        return true;
    }

    /**
     * 判定是否允许访问标签类别。
     *
     * @param scope
     *        数据访问范围
     * @param operatorId
     *        操作人ID
     * @param categoryId
     *        类别ID
     * @param createdBy
     *        类别创建人
     * @return 允许访问返回 {@code true}
     */
    public static boolean allowsTagCategory(DataAccessScope scope, String operatorId, String categoryId,
            String createdBy) {
        if (scope == null) {
            return true;
        }
        if (scope.isSelfOnly() && !operatorId.equals(createdBy)) {
            return false;
        }
        if (!scope.getCategoryBlacklist().isEmpty() && scope.getCategoryBlacklist().contains(categoryId)) {
            return false;
        }
        if (!scope.getCategoryWhitelist().isEmpty() && !scope.getCategoryWhitelist().contains(categoryId)) {
            return false;
        }
        return true;
    }

    /**
     * 判定是否允许访问组织资源。
     *
     * @param scope
     *        数据访问范围
     * @param operatorId
     *        操作人ID
     * @param organizationId
     *        组织ID
     * @param createdBy
     *        创建人
     * @return 允许访问返回 {@code true}
     */
    public static boolean allowsOrganization(DataAccessScope scope, String operatorId, String organizationId,
            String createdBy) {
        if (scope == null) {
            return true;
        }
        if (scope.isSelfOnly() && !operatorId.equals(createdBy)) {
            return false;
        }
        if (!scope.getOrganizationBlacklist().isEmpty()
                && scope.getOrganizationBlacklist().contains(organizationId)) {
            return false;
        }
        if (!scope.getOrganizationWhitelist().isEmpty()
                && !scope.getOrganizationWhitelist().contains(organizationId)) {
            return false;
        }
        return true;
    }

    /**
     * 判定是否允许访问所有者/资源类型维度（owner/resourceType）。
     *
     * @param scope
     *        数据访问范围
     * @param ownerId
     *        资源所有者ID
     * @param resourceType
     *        资源类型
     * @return 允许访问返回 {@code true}
     */
    public static boolean allowsOwnerAndResourceType(DataAccessScope scope, String ownerId, String resourceType) {
        if (scope == null) {
            return true;
        }
        if (!scope.getOwnerBlacklist().isEmpty() && scope.getOwnerBlacklist().contains(ownerId)) {
            return false;
        }
        if (!scope.getOwnerWhitelist().isEmpty() && !scope.getOwnerWhitelist().contains(ownerId)) {
            return false;
        }
        if (!scope.getResourceTypeBlacklist().isEmpty() && scope.getResourceTypeBlacklist().contains(resourceType)) {
            return false;
        }
        if (!scope.getResourceTypeWhitelist().isEmpty()
                && !scope.getResourceTypeWhitelist().contains(resourceType)) {
            return false;
        }
        return true;
    }

}
