import { describe, expect, it } from "vitest";

import {
  EMPTY_KNOWLEDGE_FORM,
  EMPTY_PROJECT_FORM,
  EMPTY_RESUME_FORM,
  EMPTY_SKILL_FORM,
  EMPTY_TEMPLATE_FORM,
  toKnowledgePayload,
  toProjectPayload,
  toResumePayload,
  toSkillPayload,
  toTemplatePayload,
  validateKnowledgeForm,
  validateProjectForm,
  validateResumeForm,
  validateSkillForm,
  validateTemplateForm,
} from "./index";

describe("resume application", () => {
  it("provides empty form defaults", () => {
    expect(EMPTY_RESUME_FORM.name).toBe("");
    expect(EMPTY_SKILL_FORM.proficiency).toBe(3);
    expect(EMPTY_KNOWLEDGE_FORM.bodyFormat).toBe("MARKDOWN");
    expect(EMPTY_PROJECT_FORM.ongoing).toBe(false);
    expect(EMPTY_TEMPLATE_FORM.layout.sections.length).toBeGreaterThan(0);
  });

  it("builds resume payload with profile json and null template fallback", () => {
    const payload = toResumePayload({
      ...EMPTY_RESUME_FORM,
      name: "  我的简历  ",
      templateId: "",
    });
    expect(payload.name).toBe("我的简历");
    expect(payload.templateId).toBeNull();
    expect(JSON.parse(payload.profile as string)).toMatchObject({ fullName: "" });
  });

  it("builds project payload honoring ongoing (end date null)", () => {
    const ongoing = toProjectPayload({ ...EMPTY_PROJECT_FORM, name: "X", startDate: "2024-01", ongoing: true });
    expect(ongoing.endDate).toBeNull();
    const ended = toProjectPayload({
      ...EMPTY_PROJECT_FORM,
      name: "X",
      startDate: "2024-01",
      endDate: "2024-06",
      ongoing: false,
    });
    expect(ended.endDate).toBe("2024-06");
  });

  it("builds template payload as layout json", () => {
    const payload = toTemplatePayload(EMPTY_TEMPLATE_FORM);
    expect(JSON.parse(payload.layout)).toMatchObject({ accentColor: "#2563eb" });
  });

  it("includes id only when editing", () => {
    expect(toSkillPayload(EMPTY_SKILL_FORM).id).toBeUndefined();
    expect(toSkillPayload(EMPTY_SKILL_FORM, "s1").id).toBe("s1");
    expect(toKnowledgePayload(EMPTY_KNOWLEDGE_FORM, "k1").id).toBe("k1");
    expect(toResumePayload(EMPTY_RESUME_FORM, "r1").id).toBe("r1");
  });

  it("validates required fields and ranges", () => {
    expect(validateResumeForm(EMPTY_RESUME_FORM)).toBe("简历名称不能为空");
    expect(validateResumeForm({ ...EMPTY_RESUME_FORM, name: "简历" })).toBeNull();

    expect(validateSkillForm(EMPTY_SKILL_FORM)).toBe("技能名称不能为空");
    expect(validateSkillForm({ ...EMPTY_SKILL_FORM, name: "Java", proficiency: 6 })).toBe(
      "熟练度需在 1-5 之间",
    );
    expect(validateSkillForm({ ...EMPTY_SKILL_FORM, name: "Java" })).toBeNull();

    expect(validateKnowledgeForm(EMPTY_KNOWLEDGE_FORM)).toBe("知识标题不能为空");
    expect(validateProjectForm({ ...EMPTY_PROJECT_FORM, name: "P", startDate: "2024-06", endDate: "2024-01" })).toBe(
      "结束时间不能早于开始时间",
    );
    expect(validateProjectForm({ ...EMPTY_PROJECT_FORM, name: "P", startDate: "2024-06", ongoing: true })).toBeNull();
    expect(
      validateTemplateForm({
        ...EMPTY_TEMPLATE_FORM,
        name: "模板",
        layout: { ...EMPTY_TEMPLATE_FORM.layout, sections: [] },
      }),
    ).toBe("至少保留一个章节");
    expect(validateTemplateForm(EMPTY_TEMPLATE_FORM)).toBe("模板名称不能为空");
  });
});
