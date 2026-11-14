package com.drizzlepal.domains.resume.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceIdDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ProjectExperienceTestAggregate implements DomainAggregate {

    @Test
    void shouldConstructAndReturnGetters() {
        ProjectExperienceDomainAggregate exp = new ProjectExperienceDomainAggregate(
                new ProjectExperienceIdDomainValueObj("proj-1"), "u1", "项目名", "组织", "角色", "2026-01", "2026-06",
                "Java,Spring", "亮点", "描述");
        TestIo.input("id", "proj-1");
        TestIo.output("name", exp.getName());
        assertEquals("proj-1", exp.getId().getValue());
        assertEquals("u1", exp.getOwnerId());
        assertEquals("项目名", exp.getName());
        assertEquals("组织", exp.getOrganization());
        assertEquals("角色", exp.getRole());
        assertEquals("2026-01", exp.getStartDate());
        assertEquals("2026-06", exp.getEndDate());
        assertEquals("Java,Spring", exp.getTechStack());
        assertEquals("亮点", exp.getHighlights());
        assertEquals("描述", exp.getDescription());
    }

    @Test
    void shouldRejectNullIdAndBlankOwnerIdAndName() {
        TestIo.input("id", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectExperienceDomainAggregate(null, "u1", "项目名", "组织", "角色", "2026-01", null, "栈", "亮",
                        "描"));
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectExperienceDomainAggregate(new ProjectExperienceIdDomainValueObj("proj-1"), "   ",
                        "项目名", "组织", "角色", "2026-01", null, "栈", "亮", "描"));
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectExperienceDomainAggregate(new ProjectExperienceIdDomainValueObj("proj-1"), "u1",
                        "   ", "组织", "角色", "2026-01", null, "栈", "亮", "描"));
    }

    @Test
    void shouldUpdateInfoAndSetters() {
        ProjectExperienceDomainAggregate exp = new ProjectExperienceDomainAggregate(
                new ProjectExperienceIdDomainValueObj("proj-1"), "u1", "项目名", "组织", "角色", "2026-01", null, "栈", "亮",
                "描");
        exp.updateInfo("新项目", "新组织", "新角色", "2026-02", "2026-07", "新栈", "新亮点", "新描述");
        exp.setEndDate(null);
        TestIo.input("name", "新项目");
        TestIo.output("endDate", exp.getEndDate());
        assertEquals("新项目", exp.getName());
        assertEquals("新组织", exp.getOrganization());
        assertEquals("新角色", exp.getRole());
        assertEquals("2026-02", exp.getStartDate());
        assertNull(exp.getEndDate());
        assertEquals("新栈", exp.getTechStack());
        assertEquals("新亮点", exp.getHighlights());
        assertEquals("新描述", exp.getDescription());
    }

    @Test
    void shouldCallDirectSetters() {
        ProjectExperienceDomainAggregate exp = new ProjectExperienceDomainAggregate(
                new ProjectExperienceIdDomainValueObj("proj-1"), "u1", "项目名", "组织", "角色", "2026-01", null, "栈", "亮",
                "描");
        exp.setOrganization("新组织");
        exp.setRole("新角色");
        exp.setStartDate("2026-02");
        exp.setEndDate("2026-08");
        exp.setTechStack("新栈");
        exp.setHighlights("新亮点");
        exp.setDescription("新描述");
        TestIo.input("organization", "新组织");
        TestIo.output("role", exp.getRole());
        assertEquals("新组织", exp.getOrganization());
        assertEquals("新角色", exp.getRole());
        assertEquals("2026-02", exp.getStartDate());
        assertEquals("2026-08", exp.getEndDate());
        assertEquals("新栈", exp.getTechStack());
        assertEquals("新亮点", exp.getHighlights());
        assertEquals("新描述", exp.getDescription());
    }

}
