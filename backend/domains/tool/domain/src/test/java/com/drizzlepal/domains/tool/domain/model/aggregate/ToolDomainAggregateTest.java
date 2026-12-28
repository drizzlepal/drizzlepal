package com.drizzlepal.domains.tool.domain.model.aggregate;

import java.util.Arrays;
import java.util.List;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.tool.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.tool.domain.model.enums.ToolCategoryDomainEnum;
import com.drizzlepal.domains.tool.domain.model.valueobject.ToolIdDomainValueObj;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ToolDomainAggregateTest implements DomainAggregate {

    private ToolDomainAggregate newTool(String id, String code, String name, String description,
            ToolCategoryDomainEnum category, List<String> tagIds) {
        return new ToolDomainAggregate(new ToolIdDomainValueObj(id), code, name, description, category, "att:1", true, 1,
                false, tagIds);
    }

    @Test
    void shouldConstructWithAllFieldsAndExposeGetters() {
        TestIo.input("id", "tool-1");
        ToolDomainAggregate tool = newTool("tool-1", "base64.encode", "Base64 编码", "编码工具",
                ToolCategoryDomainEnum.ENCODING, List.of("tag-1", "tag-2"));
        TestIo.output("code", tool.getCode());
        assertEquals("tool-1", tool.getId().getValue());
        assertEquals("base64.encode", tool.getCode());
        assertEquals("Base64 编码", tool.getName());
        assertEquals("编码工具", tool.getDescription());
        assertEquals(ToolCategoryDomainEnum.ENCODING, tool.getCategory());
        assertEquals("att:1", tool.getIcon());
        assertTrue(tool.isEnabled());
        assertEquals(1, tool.getSortOrder());
        assertFalse(tool.isBuiltIn());
        assertEquals(List.of("tag-1", "tag-2"), tool.getTagIds());
    }

    @Test
    void shouldDefaultCategoryToEncodingWhenNull() {
        TestIo.input("category", (Object) null);
        ToolDomainAggregate tool = newTool("tool-2", "color.pick", "取色器", null, null, null);
        TestIo.output("category", tool.getCategory().name());
        assertEquals(ToolCategoryDomainEnum.ENCODING, tool.getCategory());
        assertNull(tool.getDescription());
        assertTrue(tool.getTagIds().isEmpty());
    }

    @Test
    void shouldNormalizeTagIdsByFilteringBlankAndDuplicates() {
        List<String> rawTagIds = Arrays.asList("tag-1", null, "  ", "tag-1", "tag-2");
        TestIo.input("tagIds", "tag-1,null,blank,tag-1,tag-2");
        ToolDomainAggregate tool = newTool("tool-3", "format.json", "JSON 格式化", null,
                ToolCategoryDomainEnum.FORMAT, rawTagIds);
        TestIo.output("tagIds", tool.getTagIds().toString());
        assertEquals(List.of("tag-1", "tag-2"), tool.getTagIds());
    }

    @Test
    void shouldThrowWhenIdCodeOrNameMissing() {
        TestIo.input("id", (Object) null);
        TestIo.output("exceptionClass", IllegalArgumentException.class.getSimpleName());
        assertThrows(NullPointerException.class,
                () -> new ToolDomainAggregate(null, "code", "name", null, null, null, true, 0, false, null));
        ToolIdDomainValueObj id = new ToolIdDomainValueObj("tool-4");
        assertThrows(IllegalArgumentException.class,
                () -> new ToolDomainAggregate(id, null, "name", null, null, null, true, 0, false, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ToolDomainAggregate(id, "  ", "name", null, null, null, true, 0, false, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ToolDomainAggregate(id, "code", null, null, null, null, true, 0, false, null));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new ToolDomainAggregate(id, "code", "   ", null, null, null, true, 0, false, null));
        assertEquals("工具名不能为空", ex.getMessage());
    }

    @Test
    void shouldUpdateMutableFieldsViaSetters() {
        TestIo.input("rename", "新工具名");
        ToolDomainAggregate tool = newTool("tool-5", "crypto.aes", "旧名", "旧描述",
                ToolCategoryDomainEnum.CRYPTO, null);
        tool.setName("新工具名");
        tool.setDescription("新描述");
        tool.setCategory(ToolCategoryDomainEnum.NETWORK);
        tool.setIcon("icon-url");
        tool.setEnabled(false);
        tool.setSortOrder(9);
        tool.setTagIds(List.of("tag-3"));
        TestIo.output("name", tool.getName());
        assertEquals("新工具名", tool.getName());
        assertEquals("新描述", tool.getDescription());
        assertEquals(ToolCategoryDomainEnum.NETWORK, tool.getCategory());
        assertEquals("icon-url", tool.getIcon());
        assertFalse(tool.isEnabled());
        assertEquals(9, tool.getSortOrder());
        assertEquals(List.of("tag-3"), tool.getTagIds());
    }

    @Test
    void shouldThrowWhenRenamingToBlank() {
        TestIo.input("rename", "   ");
        ToolDomainAggregate tool = newTool("tool-6", "crypto.aes", "旧名", null, null, null);
        TestIo.output("exceptionClass", IllegalArgumentException.class.getSimpleName());
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> tool.setName("   "));
        assertEquals("工具名不能为空", ex.getMessage());
    }

    @Test
    void shouldDefaultCategoryToEncodingOnNullSetter() {
        TestIo.input("category", (Object) null);
        ToolDomainAggregate tool = newTool("tool-7", "crypto.aes", "名称", null, ToolCategoryDomainEnum.CRYPTO, null);
        tool.setCategory(null);
        TestIo.output("category", tool.getCategory().name());
        assertEquals(ToolCategoryDomainEnum.ENCODING, tool.getCategory());
    }

    @Test
    void shouldThrowWhenBuiltInToolDeletedWithoutGrant() {
        TestIo.input("builtIn", true);
        ToolDomainAggregate tool = new ToolDomainAggregate(new ToolIdDomainValueObj("tool-8"), "crypto.aes",
                "内置工具", null, null, null, true, 0, true, null);
        TestIo.output("exceptionClass", BuiltInEntityProtectedExceptionDomainException.class.getSimpleName());
        BuiltInEntityProtectedExceptionDomainException ex = assertThrows(
                BuiltInEntityProtectedExceptionDomainException.class, () -> tool.assertDeletable(false));
        assertEquals("BuiltInEntityProtected", ex.getErrorCode());
    }

    @Test
    void shouldAllowDeletionAccordingToBuiltInAndGrant() {
        TestIo.input("builtIn", false);
        ToolDomainAggregate nonBuiltIn = newTool("tool-9", "crypto.aes", "普通工具", null, null, null);
        nonBuiltIn.assertDeletable(false);
        TestIo.output("nonBuiltInDeletableWithoutGrant", true);
        ToolDomainAggregate builtIn = newTool("tool-10", "crypto.rsa", "内置工具", null, null, null);
        builtIn.assertDeletable(true);
        TestIo.output("builtInDeletableWithGrant", true);
        assertDoesNotThrow(() -> nonBuiltIn.assertDeletable(false));
    }

    @Test
    void shouldFilterNullAndBlankEntriesOnTagIdsSetter() {
        TestIo.input("tagIds", "tag-1,null,blank,tag-1");
        ToolDomainAggregate tool = newTool("tool-11", "path.norm", "路径工具", null, null, null);
        tool.setTagIds(Arrays.asList("tag-1", null, "  ", "tag-1"));
        TestIo.output("tagIds", tool.getTagIds().toString());
        assertEquals(List.of("tag-1"), tool.getTagIds());
    }

    @Test
    void shouldExposeBuiltInFlagSetByInfrastructure() {
        TestIo.input("builtIn", true);
        ToolDomainAggregate tool = new ToolDomainAggregate(new ToolIdDomainValueObj("tool-12"), "image.resize",
                "图片缩放", null, null, null, true, 0, true, null);
        TestIo.output("builtIn", tool.isBuiltIn());
        assertTrue(tool.isBuiltIn());
    }

}
