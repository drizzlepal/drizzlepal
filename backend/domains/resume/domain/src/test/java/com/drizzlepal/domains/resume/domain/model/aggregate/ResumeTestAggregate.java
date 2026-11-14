package com.drizzlepal.domains.resume.domain.model.aggregate;

import java.util.List;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatusDomainEnum;
import com.drizzlepal.domains.resume.domain.exception.ResumeNotBelongToUserExceptionDomainException;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeIdDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ResumeTestAggregate implements DomainAggregate {

    @Test
    void shouldDefaultStatusToDraftWhenNull() {
        ResumeDomainAggregate resume = new ResumeDomainAggregate(
                new ResumeIdDomainValueObj("resume-1"), "u1", "简历", "后端开发", null, "tpl-1", "{}",
                List.of("skill-1"), List.of("proj-1"));
        TestIo.input("id", "resume-1");
        TestIo.output("status", resume.getStatus().name());
        assertEquals("u1", resume.getOwnerId());
        assertEquals("简历", resume.getName());
        assertEquals("后端开发", resume.getTargetPosition());
        assertEquals(ResumeStatusDomainEnum.DRAFT, resume.getStatus());
        assertEquals("tpl-1", resume.getTemplateId());
        assertEquals("{}", resume.getProfileJson());
        assertEquals(List.of("skill-1"), resume.getSkillIds());
        assertEquals(List.of("proj-1"), resume.getProjectIds());
    }

    @Test
    void shouldPublishAndWithdraw() {
        ResumeDomainAggregate resume = new ResumeDomainAggregate(
                new ResumeIdDomainValueObj("resume-1"), "u1", "简历", "后端开发", ResumeStatusDomainEnum.DRAFT, "tpl-1",
                "{}", null, null);
        resume.publish();
        TestIo.output("status", resume.getStatus().name());
        assertEquals(ResumeStatusDomainEnum.COMPLETED, resume.getStatus());
        resume.withdraw();
        assertEquals(ResumeStatusDomainEnum.DRAFT, resume.getStatus());
    }

    @Test
    void shouldRejectPublishWhenNotDraft() {
        ResumeDomainAggregate completed = new ResumeDomainAggregate(
                new ResumeIdDomainValueObj("resume-1"), "u1", "简历", "后端开发", ResumeStatusDomainEnum.COMPLETED, "tpl-1",
                "{}", null, null);
        TestIo.input("status", "COMPLETED");
        TestIo.output("exception", IllegalStateException.class.getSimpleName());
        assertThrows(IllegalStateException.class, completed::publish);
        // 非 COMPLETED 撤回直接返回，不抛
        ResumeDomainAggregate draft = new ResumeDomainAggregate(
                new ResumeIdDomainValueObj("resume-2"), "u1", "简历", "后端开发", ResumeStatusDomainEnum.DRAFT, "tpl-1",
                "{}", null, null);
        draft.withdraw();
        assertEquals(ResumeStatusDomainEnum.DRAFT, draft.getStatus());
    }

    @Test
    void shouldUpdateInfoAndReplaceIds() {
        ResumeDomainAggregate resume = new ResumeDomainAggregate(
                new ResumeIdDomainValueObj("resume-1"), "u1", "简历", "后端开发", ResumeStatusDomainEnum.DRAFT, "tpl-1",
                "{}", null, null);
        resume.updateInfo("新简历", "架构师", "tpl-2", "{\"a\":1}");
        resume.replaceSkills(List.of("skill-2"));
        resume.replaceProjects(List.of("proj-2"));
        TestIo.input("name", "新简历");
        TestIo.output("targetPosition", resume.getTargetPosition());
        assertEquals("新简历", resume.getName());
        assertEquals("架构师", resume.getTargetPosition());
        assertEquals("tpl-2", resume.getTemplateId());
        assertEquals("{\"a\":1}", resume.getProfileJson());
        assertEquals(List.of("skill-2"), resume.getSkillIds());
        assertEquals(List.of("proj-2"), resume.getProjectIds());
    }

    @Test
    void shouldAssertOwnedBy() {
        ResumeDomainAggregate resume = new ResumeDomainAggregate(
                new ResumeIdDomainValueObj("resume-1"), "u1", "简历", "后端开发", null, "tpl-1", "{}", null, null);
        resume.assertOwnedBy("u1");
        TestIo.input("ownerId", "u1");
        TestIo.output("exception", ResumeNotBelongToUserExceptionDomainException.class.getSimpleName());
        assertThrows(ResumeNotBelongToUserExceptionDomainException.class, () -> resume.assertOwnedBy("u2"));
    }

    @Test
    void shouldRejectNullIdAndBlankOwnerIdAndName() {
        TestIo.input("id", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new ResumeDomainAggregate(null, "u1", "简历", "后端开发", null, "tpl-1", "{}", null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ResumeDomainAggregate(new ResumeIdDomainValueObj("resume-1"), "   ", "简历", "后端开发", null,
                        "tpl-1", "{}", null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ResumeDomainAggregate(new ResumeIdDomainValueObj("resume-1"), "u1", "   ", "后端开发", null,
                        "tpl-1", "{}", null, null));
    }

    @Test
    void shouldCallDirectSettersAndFilterBlankProjects() {
        ResumeDomainAggregate resume = new ResumeDomainAggregate(
                new ResumeIdDomainValueObj("resume-1"), "u1", "简历", "后端开发", null, "tpl-1", "{}", null, null);
        resume.setTargetPosition("架构师");
        resume.setTemplateId("tpl-2");
        resume.setProfileJson("{\"x\":1}");
        resume.setStatus(ResumeStatusDomainEnum.COMPLETED);
        resume.replaceProjects(List.of("p1", "  "));
        TestIo.input("targetPosition", "架构师");
        TestIo.output("status", resume.getStatus().name());
        TestIo.output("projectIds", resume.getProjectIds());
        assertEquals("架构师", resume.getTargetPosition());
        assertEquals("tpl-2", resume.getTemplateId());
        assertEquals("{\"x\":1}", resume.getProfileJson());
        assertEquals(ResumeStatusDomainEnum.COMPLETED, resume.getStatus());
        assertEquals(List.of("p1"), resume.getProjectIds());
    }

}
