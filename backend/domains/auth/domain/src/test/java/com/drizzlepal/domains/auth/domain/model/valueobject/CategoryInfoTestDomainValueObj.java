package com.drizzlepal.domains.auth.domain.model.valueobject;

import java.util.List;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class CategoryInfoTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructWithChildrenAndReturnGetters() {
        CategoryInfoDomainValueObj child = new CategoryInfoDomainValueObj("cat-2", "子类别", "cat-1", List.of());
        CategoryInfoDomainValueObj parent = new CategoryInfoDomainValueObj("cat-1", "父类别", null, List.of(child));
        TestIo.input("id", "cat-1");
        TestIo.output("childrenSize", parent.getChildren().size());
        assertEquals("cat-1", parent.getId());
        assertEquals("父类别", parent.getName());
        assertNull(parent.getParentId());
        assertEquals(1, parent.getChildren().size());
        assertEquals(child, parent.getChildren().get(0));
        assertEquals("cat-1", child.getParentId());
        assertEquals(0, child.getChildren().size());
    }

}
