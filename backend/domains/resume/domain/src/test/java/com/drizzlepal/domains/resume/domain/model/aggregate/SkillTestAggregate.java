package com.drizzlepal.domains.resume.domain.model.aggregate;

import java.util.List;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SkillTestAggregate implements DomainAggregate {

    @Test
    void shouldConstructAndValidateProficiency() {
        SkillDomainAggregate skill = new SkillDomainAggregate(
                new SkillIdDomainValueObj("skill-1"), "u1", "Java", "后端", 4, 5, "熟练", List.of("kb-1"));
        TestIo.input("id", "skill-1");
        TestIo.output("proficiency", skill.getProficiency());
        assertEquals("skill-1", skill.getId().getValue());
        assertEquals("u1", skill.getOwnerId());
        assertEquals("Java", skill.getName());
        assertEquals("后端", skill.getCategory());
        assertEquals(4, skill.getProficiency());
        assertEquals(5, skill.getYears());
        assertEquals("熟练", skill.getDescription());
        assertEquals(List.of("kb-1"), skill.getKnowledgeIds());
    }

    @Test
    void shouldRejectNullIdAndBlankOwnerIdAndName() {
        TestIo.input("id", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new SkillDomainAggregate(null, "u1", "Java", "后端", 3, null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new SkillDomainAggregate(new SkillIdDomainValueObj("skill-1"), "   ", "Java", "后端", 3, null,
                        null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new SkillDomainAggregate(new SkillIdDomainValueObj("skill-1"), "u1", "   ", "后端", 3, null, null,
                        null));
    }

    @Test
    void shouldRejectProficiencyOutOfRange() {
        TestIo.input("proficiency", 0);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new SkillDomainAggregate(new SkillIdDomainValueObj("skill-1"), "u1", "Java", "后端", 0, null, null,
                        null));
        assertThrows(IllegalArgumentException.class,
                () -> new SkillDomainAggregate(new SkillIdDomainValueObj("skill-1"), "u1", "Java", "后端", 6, null, null,
                        null));
    }

    @Test
    void shouldUpdateInfoAndReplaceKnowledgeIds() {
        SkillDomainAggregate skill = new SkillDomainAggregate(
                new SkillIdDomainValueObj("skill-1"), "u1", "Java", "后端", 3, null, null, null);
        skill.updateInfo("Java 21", "后端", 5, 6, "精通");
        skill.replaceKnowledgeIds(List.of("kb-2"));
        skill.setProficiency(1);
        TestIo.input("name", "Java 21");
        TestIo.output("proficiency", skill.getProficiency());
        TestIo.output("knowledgeIds", skill.getKnowledgeIds());
        assertEquals("Java 21", skill.getName());
        assertEquals("后端", skill.getCategory());
        assertEquals(1, skill.getProficiency());
        assertEquals(6, skill.getYears());
        assertEquals("精通", skill.getDescription());
        assertEquals(List.of("kb-2"), skill.getKnowledgeIds());
    }

    @Test
    void shouldNormalizeNullKnowledgeIdsToEmpty() {
        SkillDomainAggregate skill = new SkillDomainAggregate(
                new SkillIdDomainValueObj("skill-1"), "u1", "Java", "后端", 3, null, null, null);
        TestIo.input("knowledgeIds", null);
        TestIo.output("normalized", skill.getKnowledgeIds());
        assertTrue(skill.getKnowledgeIds().isEmpty());
    }

    @Test
    void shouldCallDirectSettersAndFilterBlankIds() {
        SkillDomainAggregate skill = new SkillDomainAggregate(
                new SkillIdDomainValueObj("skill-1"), "u1", "Java", "后端", 3, null, null, null);
        skill.setCategory("前端");
        skill.setYears(8);
        skill.setDescription("描述");
        skill.replaceKnowledgeIds(List.of("kb-1", "  "));
        TestIo.input("category", "前端");
        TestIo.output("years", skill.getYears());
        TestIo.output("knowledgeIds", skill.getKnowledgeIds());
        assertEquals("前端", skill.getCategory());
        assertEquals(8, skill.getYears());
        assertEquals("描述", skill.getDescription());
        assertEquals(List.of("kb-1"), skill.getKnowledgeIds());
    }

}
