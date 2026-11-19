package com.drizzlepal.domains.tool.domain.model.enums;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ToolCategoryDomainEnumTest implements DomainEnum {

    @Test
    void shouldHaveNineCategories() {
        TestIo.input("enum", ToolCategoryDomainEnum.class.getSimpleName());
        ToolCategoryDomainEnum[] values = ToolCategoryDomainEnum.values();
        TestIo.output("count", values.length);
        assertEquals(9, values.length);
        assertEquals(ToolCategoryDomainEnum.ENCODING, ToolCategoryDomainEnum.valueOf("ENCODING"));
        assertEquals(ToolCategoryDomainEnum.CRYPTO, ToolCategoryDomainEnum.valueOf("CRYPTO"));
        assertEquals(ToolCategoryDomainEnum.FORMAT, ToolCategoryDomainEnum.valueOf("FORMAT"));
        assertEquals(ToolCategoryDomainEnum.COLOR, ToolCategoryDomainEnum.valueOf("COLOR"));
        assertEquals(ToolCategoryDomainEnum.PATH, ToolCategoryDomainEnum.valueOf("PATH"));
        assertEquals(ToolCategoryDomainEnum.IMAGE, ToolCategoryDomainEnum.valueOf("IMAGE"));
        assertEquals(ToolCategoryDomainEnum.ID_PHOTO, ToolCategoryDomainEnum.valueOf("ID_PHOTO"));
        assertEquals(ToolCategoryDomainEnum.NETWORK, ToolCategoryDomainEnum.valueOf("NETWORK"));
        assertEquals(ToolCategoryDomainEnum.LIFE, ToolCategoryDomainEnum.valueOf("LIFE"));
    }

    @Test
    void shouldExposeStableNames() {
        TestIo.input("category", ToolCategoryDomainEnum.CRYPTO.name());
        TestIo.output("name", ToolCategoryDomainEnum.CRYPTO.name());
        assertEquals("CRYPTO", ToolCategoryDomainEnum.CRYPTO.name());
        assertEquals("ID_PHOTO", ToolCategoryDomainEnum.ID_PHOTO.name());
    }

}
