package com.drizzlepal.domains.content.domain.model.valueobject;

import java.util.ArrayList;
import java.util.List;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 标签信息值对象测试：覆盖构造取值与类别列表归一化（null 防御 + 不可变拷贝）。
 */
class TagInfoTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldReturnAllFields() {
        TagInfoDomainValueObj tag = new TagInfoDomainValueObj("tag-1", "标签一", List.of("cat-1", "cat-2"), "#FF0000",
                "描述");
        TestIo.input("id", "tag-1");
        TestIo.input("name", "标签一");
        TestIo.output("categoryIds", tag.getCategoryIds());
        TestIo.output("color", tag.getColor());
        TestIo.output("description", tag.getDescription());
        assertEquals("tag-1", tag.getId());
        assertEquals("标签一", tag.getName());
        assertEquals(List.of("cat-1", "cat-2"), tag.getCategoryIds());
        assertEquals("#FF0000", tag.getColor());
        assertEquals("描述", tag.getDescription());
    }

    @Test
    void shouldUseEmptyListWhenCategoryIdsIsNull() {
        TagInfoDomainValueObj tag = new TagInfoDomainValueObj("tag-2", "标签二", null, null, null);
        TestIo.input("categoryIds", (Object) null);
        TestIo.output("categoryIds", String.valueOf(tag.getCategoryIds()));
        assertNotNull(tag.getCategoryIds());
        assertTrue(tag.getCategoryIds().isEmpty());
        assertNull(tag.getColor());
        assertNull(tag.getDescription());
    }

    @Test
    void shouldCopyCategoryIdsDefensively() {
        List<String> mutable = new ArrayList<>();
        mutable.add("cat-1");
        TagInfoDomainValueObj tag = new TagInfoDomainValueObj("tag-3", "标签三", mutable, null, null);
        mutable.add("cat-2");
        TestIo.input("categoryIds", mutable);
        TestIo.output("categoryIds", tag.getCategoryIds());
        assertEquals(List.of("cat-1"), tag.getCategoryIds());
        assertThrows(UnsupportedOperationException.class, () -> tag.getCategoryIds().add("cat-3"));
    }

}
