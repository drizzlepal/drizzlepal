package com.drizzlepal.domains.resume.domain.model.valueobject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import static org.junit.jupiter.api.Assertions.*;

/** {@link ProjectExperienceIdDomainValueObj} 单元测试。 */
class ProjectExperienceIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        ProjectExperienceIdDomainValueObj id = new ProjectExperienceIdDomainValueObj("p-1");
        TestIo.input("value", "p-1");
        TestIo.output("value", id.getValue());
        assertEquals("p-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ProjectExperienceIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new ProjectExperienceIdDomainValueObj("  "));
    }

    @Test
    void shouldUseIdentityEqualityWithoutEqualsOverride() {
        ProjectExperienceIdDomainValueObj id = new ProjectExperienceIdDomainValueObj("p-1");
        ProjectExperienceIdDomainValueObj sameValue = new ProjectExperienceIdDomainValueObj("p-1");
        TestIo.input("value", "p-1");
        TestIo.output("equalsSelf", id.equals(id));
        assertTrue(id.equals(id));
        assertFalse(id.equals(sameValue));
        assertFalse(id.equals(null));
        assertFalse(id.equals("p-1"));
    }

}
