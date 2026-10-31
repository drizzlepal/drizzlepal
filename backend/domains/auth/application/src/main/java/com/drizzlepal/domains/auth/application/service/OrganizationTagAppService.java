package com.drizzlepal.domains.auth.application.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.OrganizationTagValidationExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.valueobject.CategoryInfoDomainValueObj;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 组织标签类别校验服务。
 *
 * <p>
 * 校验规则：子组织标签的类别必须是父组织标签类别的自身或后代。
 * </p>
 */
public class OrganizationTagAppService implements ApplicationService {

    /**
     * 校验子组织标签是否合法。
     *
     * @param parentTagCategoryIds
     *        父组织标签的类别 ID 集合
     * @param childTagCategoryIds
     *        子组织标签的类别 ID 集合
     * @param categoryTree
     *        标签类别树（用于查找后代）
     * @throws OrganizationTagValidationExceptionDomainException
     *         校验不通过时抛出
     */
    public void validateChildTags(Set<String> parentTagCategoryIds, Set<String> childTagCategoryIds,
            List<CategoryInfoDomainValueObj> categoryTree) {
        if (childTagCategoryIds == null || childTagCategoryIds.isEmpty()) {
            return;
        }
        if (parentTagCategoryIds == null || parentTagCategoryIds.isEmpty()) {
            return;
        }
        Set<String> allowedCategoryIds = new HashSet<>();
        for (String parentId : parentTagCategoryIds) {
            collectDescendantIds(categoryTree, parentId, allowedCategoryIds);
        }
        for (String childCategoryId : childTagCategoryIds) {
            if (!allowedCategoryIds.contains(childCategoryId)) {
                throw new OrganizationTagValidationExceptionDomainException(childCategoryId);
            }
        }
    }

    private void collectDescendantIds(List<CategoryInfoDomainValueObj> categories, String targetId,
            Set<String> result) {
        for (CategoryInfoDomainValueObj category : categories) {
            if (category.getId().equals(targetId)) {
                result.add(category.getId());
                collectAllDescendantIds(category.getChildren(), result);
                return;
            }
            collectDescendantIds(category.getChildren(), targetId, result);
        }
    }

    private void collectAllDescendantIds(List<CategoryInfoDomainValueObj> categories, Set<String> result) {
        for (CategoryInfoDomainValueObj category : categories) {
            result.add(category.getId());
            collectAllDescendantIds(category.getChildren(), result);
        }
    }

}
