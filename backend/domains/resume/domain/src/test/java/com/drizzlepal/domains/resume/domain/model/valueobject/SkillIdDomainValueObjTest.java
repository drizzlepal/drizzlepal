package com.drizzlepal.domains.resume.domain.model.valueobject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import static org.junit.jupiter.api.Assertions.*;

/** {@link SkillIdDomainValueObj} 单元测试。 */
class SkillIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        SkillIdDomainValueObj id = new SkillIdDomainValueObj("s-1");
        TestIo.input("value", "s-1");
        TestIo.output("value", id.getValue());
        assertEquals("s-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SkillIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SkillIdDomainValueObj("  "));
    }

    @Test
    void shouldUseIdentityEqualityWithoutEqualsOverride() {
        SkillIdDomainValueObj id = new SkillIdDomainValueObj("s-1");
        SkillIdDomainValueObj sameValue = new SkillIdDomainValueObj("s-1");
        TestIo.input("value", "s-1");
        TestIo.output("equalsSelf", id.equals(id));
        assertTrue(id.equals(id));
        assertFalse(id.equals(sameValue));
        assertFalse(id.equals(null));
        assertFalse(id.equals("s-1"));
    }

}
