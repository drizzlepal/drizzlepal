// Resume infrastructure - HTTP request definitions for the personal resume
// domain (/api/resumes/**). 简历域只有个人接口（读写当前登录用户的数据），
// 含子资源 skills / knowledge / projects / templates。Backend: domains/resume controller/*.

import type { ApiRequest } from "@workspace/commons/transport";
import { toQueryString } from "@workspace/commons/utils/query";
import type {
  KnowledgeItem,
  Resume,
  SkillItem,
  ProjectItem,
  TemplateItem,
} from "../domain";
import type {
  KnowledgePayload,
  KnowledgeQuery,
  ProjectPayload,
  ResumePageQuery,
  ResumePageResponse,
  ResumePayload,
  SkillPayload,
  SkillQuery,
  TemplatePayload,
} from "../application";

export function createResumeApi(request: ApiRequest) {
  return {
    // ---------- 简历 ----------
    fetchResumePage: (query?: ResumePageQuery) =>
      request<ResumePageResponse>(
        `/api/resumes${toQueryString({
          page: query?.page ?? 1,
          size: query?.size ?? 20,
          ...(query?.keyword ? { keyword: query.keyword } : {}),
          ...(query?.status ? { status: query.status } : {}),
        })}`,
      ),
    fetchResumeById: (id: string) => request<Resume>(`/api/resumes/${id}`),
    createResume: (payload: ResumePayload) =>
      request<Resume>("/api/resumes", { method: "POST", body: JSON.stringify(payload) }),
    updateResume: (id: string, payload: ResumePayload) =>
      request<Resume>(`/api/resumes/${id}`, { method: "PUT", body: JSON.stringify(payload) }),
    deleteResume: (id: string) =>
      request<void>(`/api/resumes/${id}`, { method: "DELETE" }),
    replaceResumeSkills: (id: string, skillIds: string[]) =>
      request<void>(`/api/resumes/${id}/skills`, { method: "PUT", body: JSON.stringify({ skillIds }) }),
    replaceResumeProjects: (id: string, projectIds: string[]) =>
      request<void>(`/api/resumes/${id}/projects`, { method: "PUT", body: JSON.stringify({ projectIds }) }),

    // ---------- 技能 ----------
    fetchSkillList: (query?: SkillQuery) =>
      request<SkillItem[]>(
        `/api/resumes/skills${toQueryString({
          ...(query?.keyword ? { keyword: query.keyword } : {}),
          ...(query?.category ? { category: query.category } : {}),
        })}`,
      ),
    createSkill: (payload: SkillPayload) =>
      request<SkillItem>("/api/resumes/skills", { method: "POST", body: JSON.stringify(payload) }),
    updateSkill: (id: string, payload: SkillPayload) =>
      request<SkillItem>(`/api/resumes/skills/${id}`, { method: "PUT", body: JSON.stringify(payload) }),
    deleteSkill: (id: string) =>
      request<void>(`/api/resumes/skills/${id}`, { method: "DELETE" }),
    fetchSkillKnowledge: (id: string) =>
      request<KnowledgeItem[]>(`/api/resumes/skills/${id}/knowledge`),

    // ---------- 知识条目 ----------
    fetchKnowledgeList: (query?: KnowledgeQuery) =>
      request<KnowledgeItem[]>(
        `/api/resumes/knowledge${toQueryString({
          ...(query?.keyword ? { keyword: query.keyword } : {}),
          ...(query?.skillId ? { skillId: query.skillId } : {}),
        })}`,
      ),
    createKnowledge: (payload: KnowledgePayload) =>
      request<KnowledgeItem>("/api/resumes/knowledge", { method: "POST", body: JSON.stringify(payload) }),
    updateKnowledge: (id: string, payload: KnowledgePayload) =>
      request<KnowledgeItem>(`/api/resumes/knowledge/${id}`, { method: "PUT", body: JSON.stringify(payload) }),
    deleteKnowledge: (id: string) =>
      request<void>(`/api/resumes/knowledge/${id}`, { method: "DELETE" }),

    // ---------- 项目经验 ----------
    fetchProjectList: () => request<ProjectItem[]>("/api/resumes/projects"),
    createProject: (payload: ProjectPayload) =>
      request<ProjectItem>("/api/resumes/projects", { method: "POST", body: JSON.stringify(payload) }),
    updateProject: (id: string, payload: ProjectPayload) =>
      request<ProjectItem>(`/api/resumes/projects/${id}`, { method: "PUT", body: JSON.stringify(payload) }),
    deleteProject: (id: string) =>
      request<void>(`/api/resumes/projects/${id}`, { method: "DELETE" }),

    // ---------- 简历模板 ----------
    fetchTemplateList: () => request<TemplateItem[]>("/api/resumes/templates"),
    createTemplate: (payload: TemplatePayload) =>
      request<TemplateItem>("/api/resumes/templates", { method: "POST", body: JSON.stringify(payload) }),
    updateTemplate: (id: string, payload: TemplatePayload) =>
      request<TemplateItem>(`/api/resumes/templates/${id}`, { method: "PUT", body: JSON.stringify(payload) }),
    deleteTemplate: (id: string) =>
      request<void>(`/api/resumes/templates/${id}`, { method: "DELETE" }),
  };
}
