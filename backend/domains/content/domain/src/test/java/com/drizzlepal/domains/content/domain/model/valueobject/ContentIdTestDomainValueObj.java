package com.drizzlepal.domains.content.domain.model.valueobject;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 内容标识值对象测试：覆盖构造校验与取值。
 */
class ContentIdTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructWhenValueIsValid() {
        ContentIdDomainValueObj id = new ContentIdDomainValueObj("content-123");
        TestIo.input("value", "content-123");
        TestIo.output("id", id.getValue());
        assertEquals("content-123", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNull() {
        TestIo.input("value", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ContentIdDomainValueObj(null));
    }

    @Test
    void shouldThrowWhenValueIsBlank() {
        TestIo.input("value", "   ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ContentIdDomainValueObj("   "));
    }

    @Test
    void shouldThrowWhenValueIsEmpty() {
        TestIo.input("value", "");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ContentIdDomainValueObj(""));
    }

    @Test
    void shouldBeReferenceEqualToItself() {
        ContentIdDomainValueObj id = new ContentIdDomainValueObj("content-1");
        TestIo.input("id", id.getValue());
        TestIo.output("equalsSelf", id.equals(id));
        assertSame(id, id);
    }

}
