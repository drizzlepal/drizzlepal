package com.drizzlepal.domains.resume.domain.model.valueobject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import static org.junit.jupiter.api.Assertions.*;

/** {@link ResumeIdDomainValueObj} 单元测试。 */
class ResumeIdTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        ResumeIdDomainValueObj id = new ResumeIdDomainValueObj("r-1");
        TestIo.input("value", "r-1");
        TestIo.output("value", id.getValue());
        assertEquals("r-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ResumeIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ResumeIdDomainValueObj("  "));
    }

    @Test
    void shouldUseIdentityEqualityWithoutEqualsOverride() {
        ResumeIdDomainValueObj id = new ResumeIdDomainValueObj("r-1");
        ResumeIdDomainValueObj sameValue = new ResumeIdDomainValueObj("r-1");
        TestIo.input("value", "r-1");
        TestIo.output("equalsSelf", id.equals(id));
        assertTrue(id.equals(id));
        assertFalse(id.equals(sameValue));
        assertFalse(id.equals(null));
        assertFalse(id.equals("r-1"));
    }

}
