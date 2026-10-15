// Resume domain - entities, enums, constants and small domain services.
// 个人简历域：简历、技能、知识条目、项目经验、简历模板（纯领域层，无框架/传输依赖）。

export type ResumeStatus = "DRAFT" | "COMPLETED";

export interface ResumeSkill {
  id: string;
  name: string;
  category: string;
  proficiency: number;
  years: number;
  description: string;
}

export interface ResumeKnowledge {
  id: string;
  title: string;
  summary: string;
  body: string;
  bodyFormat: string;
}

export interface ResumeProject {
  id: string;
  name: string;
  organization: string;
  role: string;
  startDate: string;
  endDate: string | null;
  techStack: string;
  highlights: string;
  description: string;
}

export interface Resume {
  id: string;
  name: string;
  targetPosition: string;
  status: ResumeStatus;
  templateId: string | null;
  templateName: string | null;
  /** 基本信息 JSON 字符串（姓名/联系方式/教育等，前端负责解析）。 */
  profile: string;
  skills: ResumeSkill[];
  projects: ResumeProject[];
  createdAt: string;
}

export interface SkillItem {
  id: string;
  name: string;
  category: string;
  proficiency: number;
  years: number;
  description: string;
  knowledgeIds: string[];
  createdAt: string;
}

export interface KnowledgeItem {
  id: string;
  title: string;
  summary: string;
  body: string;
  bodyFormat: string;
  skillIds: string[];
  createdAt: string;
}

export interface ProjectItem {
  id: string;
  name: string;
  organization: string;
  role: string;
  startDate: string;
  endDate: string | null;
  techStack: string;
  highlights: string;
  description: string;
  createdAt: string;
}

export interface TemplateItem {
  id: string;
  name: string;
  description: string;
  /** 模板布局 JSON 字符串（主色/章节顺序等，前端负责解析）。 */
  layout: string;
  builtin: boolean;
  createdAt: string;
}

/** 简历基本信息（profile JSON 的结构化形态）。 */
export interface ResumeProfile {
  fullName: string;
  phone: string;
  email: string;
  location: string;
  educations: string;
  summary: string;
}

/** 模板布局（layout JSON 的结构化形态）。 */
export interface TemplateLayout {
  accentColor: string;
  sections: string[];
  showPhoto: boolean;
}

export const RESUME_STATUSES: ResumeStatus[] = ["DRAFT", "COMPLETED"];

export const RESUME_STATUS_LABELS: Record<ResumeStatus, string> = {
  DRAFT: "草稿",
  COMPLETED: "已完成",
};

/** 技能熟练度 1-5。 */
export const PROFICIENCY_LEVELS = [1, 2, 3, 4, 5];

export const PROFICIENCY_LABELS: Record<number, string> = {
  1: "了解",
  2: "熟悉",
  3: "掌握",
  4: "精通",
  5: "专家",
};

export const KNOWLEDGE_BODY_FORMATS = ["MARKDOWN", "PLAIN_TEXT"] as const;

export const KNOWLEDGE_BODY_FORMAT_LABELS: Record<string, string> = {
  MARKDOWN: "Markdown",
  PLAIN_TEXT: "纯文本",
};

/** 简历模板可选章节（layout.sections 的合法取值）。 */
export const TEMPLATE_SECTIONS = [
  "profile",
  "skills",
  "projects",
  "educations",
] as const;

export const TEMPLATE_SECTION_LABELS: Record<string, string> = {
  profile: "基本信息",
  skills: "技能清单",
  projects: "项目经验",
  educations: "教育背景",
};

export const EMPTY_RESUME_PROFILE: ResumeProfile = {
  fullName: "",
  phone: "",
  email: "",
  location: "",
  educations: "",
  summary: "",
};

export const EMPTY_TEMPLATE_LAYOUT: TemplateLayout = {
  accentColor: "#2563eb",
  sections: ["profile", "skills", "projects"],
  showPhoto: false,
};

/** 解析 searchParams 中的 status，非法值回 undefined。 */
export function asResumeStatus(value?: string): ResumeStatus | undefined {
  return RESUME_STATUSES.includes(value as ResumeStatus)
    ? (value as ResumeStatus)
    : undefined;
}

/** 安全解析 profile JSON，非法/空回默认空档案。 */
export function parseResumeProfile(raw: string | null | undefined): ResumeProfile {
  if (!raw) return EMPTY_RESUME_PROFILE;
  try {
    const parsed = JSON.parse(raw) as Partial<ResumeProfile>;
    return {
      ...EMPTY_RESUME_PROFILE,
      ...parsed,
      educations: parsed.educations ?? EMPTY_RESUME_PROFILE.educations,
    };
  } catch {
    return EMPTY_RESUME_PROFILE;
  }
}

/** 安全解析模板 layout JSON，非法/空回默认布局。 */
export function parseTemplateLayout(raw: string | null | undefined): TemplateLayout {
  if (!raw) return EMPTY_TEMPLATE_LAYOUT;
  try {
    const parsed = JSON.parse(raw) as Partial<TemplateLayout>;
    return {
      ...EMPTY_TEMPLATE_LAYOUT,
      ...parsed,
      sections: Array.isArray(parsed.sections) && parsed.sections.length > 0
        ? parsed.sections
        : EMPTY_TEMPLATE_LAYOUT.sections,
    };
  } catch {
    return EMPTY_TEMPLATE_LAYOUT;
  }
}

/** 项目周期展示：开始 - 结束（空结束=至今）。 */
export function projectPeriod(project: {
  startDate: string;
  endDate: string | null;
}): string {
  return `${project.startDate || "-"} ~ ${project.endDate || "至今"}`;
}
