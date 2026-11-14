package com.drizzlepal.domains.resume.domain.model.valueobject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import static org.junit.jupiter.api.Assertions.*;

/** {@link KnowledgeEntryIdDomainValueObj} 单元测试。 */
class KnowledgeEntryIdDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnValue() {
        KnowledgeEntryIdDomainValueObj id = new KnowledgeEntryIdDomainValueObj("k-1");
        TestIo.input("value", "k-1");
        TestIo.output("value", id.getValue());
        assertEquals("k-1", id.getValue());
    }

    @Test
    void shouldThrowWhenValueIsNullOrBlank() {
        TestIo.input("value", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new KnowledgeEntryIdDomainValueObj(null));
        TestIo.input("value", "  ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new KnowledgeEntryIdDomainValueObj("  "));
    }

    @Test
    void shouldUseIdentityEqualityWithoutEqualsOverride() {
        KnowledgeEntryIdDomainValueObj id = new KnowledgeEntryIdDomainValueObj("k-1");
        KnowledgeEntryIdDomainValueObj sameValue = new KnowledgeEntryIdDomainValueObj("k-1");
        TestIo.input("value", "k-1");
        TestIo.output("equalsSelf", id.equals(id));
        assertTrue(id.equals(id));
        assertFalse(id.equals(sameValue));
        assertFalse(id.equals(null));
        assertFalse(id.equals("k-1"));
    }

}
