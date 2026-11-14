package com.drizzlepal.domains.resume.domain.model.valueobject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import static org.junit.jupiter.api.Assertions.*;

/** {@link ResumeTemplateIdDomainValueObj} 单元测试。 */
class ResumeTemplateIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        ResumeTemplateIdDomainValueObj id = new ResumeTemplateIdDomainValueObj("t-1");
        TestIo.input("value", "t-1");
        TestIo.output("value", id.getValue());
        assertEquals("t-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ResumeTemplateIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ResumeTemplateIdDomainValueObj("  "));
    }

    @Test
    void shouldUseIdentityEqualityWithoutEqualsOverride() {
        ResumeTemplateIdDomainValueObj id = new ResumeTemplateIdDomainValueObj("t-1");
        ResumeTemplateIdDomainValueObj sameValue = new ResumeTemplateIdDomainValueObj("t-1");
        TestIo.input("value", "t-1");
        TestIo.output("equalsSelf", id.equals(id));
        assertTrue(id.equals(id));
        assertFalse(id.equals(sameValue));
        assertFalse(id.equals(null));
        assertFalse(id.equals("t-1"));
    }

}
