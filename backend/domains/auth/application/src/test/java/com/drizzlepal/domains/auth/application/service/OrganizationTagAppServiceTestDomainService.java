package com.drizzlepal.domains.auth.application.service;

import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.OrganizationTagValidationExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.valueobject.CategoryInfoDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class OrganizationTagAppServiceTestDomainService {

    private List<CategoryInfoDomainValueObj> tree() {
        CategoryInfoDomainValueObj leaf = new CategoryInfoDomainValueObj("cat-3", "三级", "cat-2", List.of());
        CategoryInfoDomainValueObj middle = new CategoryInfoDomainValueObj("cat-2", "二级", "cat-1", List.of(leaf));
        CategoryInfoDomainValueObj root = new CategoryInfoDomainValueObj("cat-1", "一级", null, List.of(middle));
        return List.of(root);
    }

    @Test
    void shouldSkipWhenNoChildOrParentTags() {
        OrganizationTagAppService service = new OrganizationTagAppService();
        TestIo.input("child", "empty");
        TestIo.output("skipped", true);
        assertDoesNotThrow(() -> service.validateChildTags(Set.of("cat-1"), Set.of(), tree()));
        assertDoesNotThrow(() -> service.validateChildTags(Set.of(), Set.of("cat-1"), tree()));
        assertDoesNotThrow(() -> service.validateChildTags(null, null, tree()));
    }

    @Test
    void shouldAcceptDescendantCategory() {
        OrganizationTagAppService service = new OrganizationTagAppService();
        TestIo.input("child", "cat-3");
        TestIo.output("valid", true);
        assertDoesNotThrow(() -> service.validateChildTags(Set.of("cat-1"), Set.of("cat-2", "cat-3"), tree()));
    }

    @Test
    void shouldRejectCategoryOutsideParentTree() {
        OrganizationTagAppService service = new OrganizationTagAppService();
        TestIo.input("child", "cat-9");
        TestIo.output("exception", OrganizationTagValidationExceptionDomainException.class.getSimpleName());
        assertThrows(OrganizationTagValidationExceptionDomainException.class,
                () -> service.validateChildTags(Set.of("cat-1"), Set.of("cat-9"), tree()));
    }

}
