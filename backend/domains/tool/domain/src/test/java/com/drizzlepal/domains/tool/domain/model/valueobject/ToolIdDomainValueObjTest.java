package com.drizzlepal.domains.tool.domain.model.valueobject;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ToolIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructWithValue() {
        TestIo.input("value", "tool-1");
        ToolIdDomainValueObj id = new ToolIdDomainValueObj("tool-1");
        TestIo.output("value", id.getValue());
        assertEquals("tool-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNull() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionClass", IllegalArgumentException.class.getSimpleName());
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> new ToolIdDomainValueObj(null));
        assertEquals("工具标识不能为空", ex.getMessage());
    }

    @Test
    void shouldThrowWhenValueIsBlank() {
        TestIo.input("value", "   ");
        TestIo.output("exceptionClass", IllegalArgumentException.class.getSimpleName());
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> new ToolIdDomainValueObj("   "));
        assertEquals("工具标识不能为空", ex.getMessage());
    }

    @Test
    void shouldEqualIdsWithSameValue() {
        TestIo.input("left", "tool-1");
        ToolIdDomainValueObj left = new ToolIdDomainValueObj("tool-1");
        ToolIdDomainValueObj right = new ToolIdDomainValueObj("tool-1");
        ToolIdDomainValueObj different = new ToolIdDomainValueObj("tool-2");
        TestIo.output("equalsSameValue", left.equals(right));
        assertTrue(left.equals(right));
        assertTrue(left.equals(left));
        assertFalse(left.equals(different));
        assertFalse(left.equals(null));
        assertFalse(left.equals("tool-1"));
        assertEquals(left.hashCode(), right.hashCode());
    }

}
