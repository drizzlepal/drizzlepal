// Resume domain - infrastructure port exposed to the app shell.

export { createResumeApi } from "./resume-api";

export type {
  KnowledgeItem,
  ProjectItem,
  Resume,
  ResumeKnowledge,
  ResumeProfile,
  ResumeProject,
  ResumeSkill,
  ResumeStatus,
  SkillItem,
  TemplateItem,
  TemplateLayout,
} from "../domain";

export type {
  KnowledgeFormState,
  KnowledgePayload,
  KnowledgeQuery,
  ProjectFormState,
  ProjectPayload,
  ResumeFormState,
  ResumePageQuery,
  ResumePageResponse,
  ResumePayload,
  SkillFormState,
  SkillPayload,
  SkillQuery,
  TemplateFormState,
  TemplatePayload,
} from "../application";
