// Resume application - DTOs and form use-cases shared by the resumes page.

import type {
  KnowledgeItem,
  Resume,
  ResumeProfile,
  ResumeSkill,
  ResumeStatus,
  ResumeProject,
  SkillItem,
  ProjectItem,
  TemplateItem,
  TemplateLayout,
} from "../domain";
import { parseResumeProfile } from "../domain";

// ---------- Page / query DTOs ----------

export interface ResumePageQuery {
  page?: number;
  size?: number;
  keyword?: string;
  status?: ResumeStatus;
}

export interface ResumePageResponse {
  records: Resume[];
  total: number;
  page: number;
  size: number;
}

// ---------- Payloads ----------

export interface ResumePayload {
  name: string;
  targetPosition?: string;
  templateId?: string | null;
  profile?: string;
  status?: ResumeStatus;
}

export interface ResumeUpdatePayload extends ResumePayload {
  id: string;
}

export interface SkillPayload {
  name: string;
  category?: string;
  proficiency: number;
  years?: number;
  description?: string;
}

export interface SkillUpdatePayload extends SkillPayload {
  id: string;
}

export interface KnowledgePayload {
  title: string;
  summary?: string;
  body?: string;
  bodyFormat?: string;
  skillIds?: string[];
}

export interface KnowledgeUpdatePayload extends KnowledgePayload {
  id: string;
}

export interface ProjectPayload {
  name: string;
  organization?: string;
  role?: string;
  startDate?: string;
  endDate?: string | null;
  techStack?: string;
  highlights?: string;
  description?: string;
}

export interface ProjectUpdatePayload extends ProjectPayload {
  id: string;
}

export interface TemplatePayload {
  name: string;
  description?: string;
  layout: string;
}

export interface TemplateUpdatePayload extends TemplatePayload {
  id: string;
}

export interface SkillQuery {
  keyword?: string;
  category?: string;
}

export interface KnowledgeQuery {
  keyword?: string;
  skillId?: string;
}

// ---------- Form state: resume ----------

export interface ResumeFormState {
  name: string;
  targetPosition: string;
  templateId: string;
  profile: ResumeProfile;
}

export const EMPTY_RESUME_FORM: ResumeFormState = {
  name: "",
  targetPosition: "",
  templateId: "",
  profile: {
    fullName: "",
    phone: "",
    email: "",
    location: "",
    educations: "",
    summary: "",
  },
};

export function toResumeFormState(resume: Resume): ResumeFormState {
  return {
    name: resume.name,
    targetPosition: resume.targetPosition,
    templateId: resume.templateId ?? "",
    profile: parseResumeProfile(resume.profile),
  };
}

// ---------- Form state: skill ----------

export interface SkillFormState {
  name: string;
  category: string;
  proficiency: number;
  years: number;
  description: string;
}

export const EMPTY_SKILL_FORM: SkillFormState = {
  name: "",
  category: "",
  proficiency: 3,
  years: 0,
  description: "",
};

export function toSkillFormState(skill: SkillItem | ResumeSkill): SkillFormState {
  return {
    name: skill.name,
    category: skill.category,
    proficiency: skill.proficiency,
    years: skill.years,
    description: skill.description,
  };
}

// ---------- Form state: knowledge ----------

export interface KnowledgeFormState {
  title: string;
  summary: string;
  body: string;
  bodyFormat: string;
  skillIds: string[];
}

export const EMPTY_KNOWLEDGE_FORM: KnowledgeFormState = {
  title: "",
  summary: "",
  body: "",
  bodyFormat: "MARKDOWN",
  skillIds: [],
};

export function toKnowledgeFormState(item: KnowledgeItem): KnowledgeFormState {
  return {
    title: item.title,
    summary: item.summary,
    body: item.body,
    bodyFormat: item.bodyFormat,
    skillIds: item.skillIds ?? [],
  };
}

// ---------- Form state: project ----------

export interface ProjectFormState {
  name: string;
  organization: string;
  role: string;
  startDate: string;
  endDate: string;
  ongoing: boolean;
  techStack: string;
  highlights: string;
  description: string;
}

export const EMPTY_PROJECT_FORM: ProjectFormState = {
  name: "",
  organization: "",
  role: "",
  startDate: "",
  endDate: "",
  ongoing: false,
  techStack: "",
  highlights: "",
  description: "",
};

export function toProjectFormState(item: ProjectItem | ResumeProject): ProjectFormState {
  return {
    name: item.name,
    organization: item.organization,
    role: item.role,
    startDate: item.startDate,
    endDate: item.endDate ?? "",
    ongoing: !item.endDate,
    techStack: item.techStack,
    highlights: item.highlights,
    description: item.description,
  };
}

// ---------- Form state: template ----------

export interface TemplateFormState {
  name: string;
  description: string;
  layout: TemplateLayout;
}

export const EMPTY_TEMPLATE_FORM: TemplateFormState = {
  name: "",
  description: "",
  layout: {
    accentColor: "#2563eb",
    sections: ["profile", "skills", "projects"],
    showPhoto: false,
  },
};

export function toTemplateFormState(item: TemplateItem): TemplateFormState {
  let layout = EMPTY_TEMPLATE_FORM.layout;
  try {
    layout = { ...EMPTY_TEMPLATE_FORM.layout, ...(JSON.parse(item.layout) as Partial<TemplateLayout>) };
  } catch {
    layout = EMPTY_TEMPLATE_FORM.layout;
  }
  return { name: item.name, description: item.description, layout };
}

// ---------- Payload builders ----------

export function toResumePayload(form: ResumeFormState, id?: string): ResumePayload & { id?: string } {
  const payload: ResumePayload & { id?: string } = {
    name: form.name.trim(),
    targetPosition: form.targetPosition.trim(),
    templateId: form.templateId || null,
    profile: JSON.stringify(form.profile),
  };
  if (id) payload.id = id;
  return payload;
}

export function toSkillPayload(form: SkillFormState, id?: string): SkillPayload & { id?: string } {
  const payload: SkillPayload & { id?: string } = {
    name: form.name.trim(),
    category: form.category.trim(),
    proficiency: form.proficiency,
    years: form.years,
    description: form.description.trim(),
  };
  if (id) payload.id = id;
  return payload;
}

export function toKnowledgePayload(form: KnowledgeFormState, id?: string): KnowledgePayload & { id?: string } {
  const payload: KnowledgePayload & { id?: string } = {
    title: form.title.trim(),
    summary: form.summary.trim(),
    body: form.body,
    bodyFormat: form.bodyFormat,
    skillIds: form.skillIds,
  };
  if (id) payload.id = id;
  return payload;
}

export function toProjectPayload(form: ProjectFormState, id?: string): ProjectPayload & { id?: string } {
  const payload: ProjectPayload & { id?: string } = {
    name: form.name.trim(),
    organization: form.organization.trim(),
    role: form.role.trim(),
    startDate: form.startDate,
    endDate: form.ongoing ? null : form.endDate,
    techStack: form.techStack.trim(),
    highlights: form.highlights.trim(),
    description: form.description.trim(),
  };
  if (id) payload.id = id;
  return payload;
}

export function toTemplatePayload(form: TemplateFormState, id?: string): TemplatePayload & { id?: string } {
  const payload: TemplatePayload & { id?: string } = {
    name: form.name.trim(),
    description: form.description.trim(),
    layout: JSON.stringify(form.layout),
  };
  if (id) payload.id = id;
  return payload;
}

// ---------- Validators (返回错误消息或 null) ----------

export function validateResumeForm(form: ResumeFormState): string | null {
  if (!form.name.trim()) return "简历名称不能为空";
  return null;
}

export function validateSkillForm(form: SkillFormState): string | null {
  if (!form.name.trim()) return "技能名称不能为空";
  if (form.proficiency < 1 || form.proficiency > 5) return "熟练度需在 1-5 之间";
  if (form.years < 0) return "年限不能为负数";
  return null;
}

export function validateKnowledgeForm(form: KnowledgeFormState): string | null {
  if (!form.title.trim()) return "知识标题不能为空";
  return null;
}

export function validateProjectForm(form: ProjectFormState): string | null {
  if (!form.name.trim()) return "项目名称不能为空";
  if (!form.ongoing) {
    if (form.startDate && form.endDate && form.endDate < form.startDate) {
      return "结束时间不能早于开始时间";
    }
  }
  return null;
}

export function validateTemplateForm(form: TemplateFormState): string | null {
  if (!form.name.trim()) return "模板名称不能为空";
  if (!form.layout.sections.length) return "至少保留一个章节";
  return null;
}
