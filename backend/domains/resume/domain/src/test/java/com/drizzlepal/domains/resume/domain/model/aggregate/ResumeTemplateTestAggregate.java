package com.drizzlepal.domains.resume.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ResumeTemplateTestAggregate implements DomainAggregate {

    @Test
    void shouldConstructAndReturnGetters() {
        ResumeTemplateDomainAggregate tpl = new ResumeTemplateDomainAggregate(
                new ResumeTemplateIdDomainValueObj("tpl-1"), "u1", "模板名", "描述", "{\"cols\":2}", false);
        TestIo.input("id", "tpl-1");
        TestIo.output("name", tpl.getName());
        assertEquals("tpl-1", tpl.getId().getValue());
        assertEquals("u1", tpl.getOwnerId());
        assertEquals("模板名", tpl.getName());
        assertEquals("描述", tpl.getDescription());
        assertEquals("{\"cols\":2}", tpl.getLayoutJson());
        assertFalse(tpl.isBuiltin());
    }

    @Test
    void shouldRejectNullIdAndBlankNameAndLayout() {
        TestIo.input("id", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new ResumeTemplateDomainAggregate(null, "u1", "模板名", "描述", "{}", false));
        assertThrows(IllegalArgumentException.class,
                () -> new ResumeTemplateDomainAggregate(new ResumeTemplateIdDomainValueObj("tpl-1"), "u1", "   ",
                        "描述", "{}", false));
        assertThrows(IllegalArgumentException.class,
                () -> new ResumeTemplateDomainAggregate(new ResumeTemplateIdDomainValueObj("tpl-1"), "u1", "模板名",
                        "描述", "   ", false));
    }

    @Test
    void shouldMarkBuiltinAndBlockUpdateInfo() {
        ResumeTemplateDomainAggregate tpl = new ResumeTemplateDomainAggregate(
                new ResumeTemplateIdDomainValueObj("tpl-1"), null, "模板名", "描述", "{}", true);
        tpl.markBuiltin();
        TestIo.output("builtin", tpl.isBuiltin());
        assertTrue(tpl.isBuiltin());
        assertThrows(IllegalStateException.class,
                () -> tpl.updateInfo("新名", "新描述", "{\"cols\":3}"));
        assertThrows(IllegalStateException.class, tpl::assertNotBuiltin);
    }

    @Test
    void shouldUpdateInfoWhenNotBuiltin() {
        ResumeTemplateDomainAggregate tpl = new ResumeTemplateDomainAggregate(
                new ResumeTemplateIdDomainValueObj("tpl-1"), "u1", "模板名", "描述", "{}", false);
        tpl.updateInfo("新名", "新描述", "{\"cols\":3}");
        assertEquals("新名", tpl.getName());
        assertEquals("新描述", tpl.getDescription());
        assertEquals("{\"cols\":3}", tpl.getLayoutJson());
        assertFalse(tpl.isBuiltin());
    }

    @Test
    void shouldCallSetDescriptionAndSetBuiltin() {
        ResumeTemplateDomainAggregate tpl = new ResumeTemplateDomainAggregate(
                new ResumeTemplateIdDomainValueObj("tpl-1"), "u1", "模板名", "描述", "{}", false);
        tpl.setDescription("新描述");
        tpl.setBuiltin(true);
        TestIo.output("description", tpl.getDescription());
        TestIo.output("builtin", tpl.isBuiltin());
        assertEquals("新描述", tpl.getDescription());
        assertTrue(tpl.isBuiltin());
    }

}
