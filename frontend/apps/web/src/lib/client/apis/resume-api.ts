// Resume API - composition root: binds the transport-agnostic request
// definitions (@workspace/domains-resume/infrastructure) to the Next.js server
// transport (serverFetch), routed through the centralized Server Action error
// middleware.

import { createServerApiClient } from "../api-client";

const api = createServerApiClient<typeof import("../../server/api/domains/resume-api")>("resume");

export const fetchResumePage = api.fetchResumePage;
export const fetchResumeById = api.fetchResumeById;
export const createResume = api.createResume;
export const updateResume = api.updateResume;
export const deleteResume = api.deleteResume;
export const replaceResumeSkills = api.replaceResumeSkills;
export const replaceResumeProjects = api.replaceResumeProjects;

export const fetchSkillList = api.fetchSkillList;
export const createSkill = api.createSkill;
export const updateSkill = api.updateSkill;
export const deleteSkill = api.deleteSkill;
export const fetchSkillKnowledge = api.fetchSkillKnowledge;

export const fetchKnowledgeList = api.fetchKnowledgeList;
export const createKnowledge = api.createKnowledge;
export const updateKnowledge = api.updateKnowledge;
export const deleteKnowledge = api.deleteKnowledge;

export const fetchProjectList = api.fetchProjectList;
export const createProject = api.createProject;
export const updateProject = api.updateProject;
export const deleteProject = api.deleteProject;

export const fetchTemplateList = api.fetchTemplateList;
export const createTemplate = api.createTemplate;
export const updateTemplate = api.updateTemplate;
export const deleteTemplate = api.deleteTemplate;

export type {
  KnowledgeItem,
  ProjectItem,
  Resume,
  ResumeProfile,
  ResumeStatus,
  SkillItem,
  TemplateItem,
  TemplateLayout,
} from "@workspace/domains-resume/domain";

export type {
  KnowledgeFormState,
  KnowledgePayload,
  ProjectFormState,
  ProjectPayload,
  ResumeFormState,
  ResumePageQuery,
  ResumePageResponse,
  ResumePayload,
  SkillFormState,
  SkillPayload,
  TemplateFormState,
  TemplatePayload,
} from "@workspace/domains-resume/application";
