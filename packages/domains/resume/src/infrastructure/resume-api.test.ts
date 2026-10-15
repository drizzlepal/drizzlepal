import { describe, expect, it, vi } from "vitest";

import { createResumeApi } from "./resume-api";

describe("resume api", () => {
  it("requests resume page with query string", async () => {
    const request = vi.fn().mockResolvedValue({ records: [], total: 0, page: 2, size: 20 });
    const api = createResumeApi(request);
    await api.fetchResumePage({ page: 2, size: 20, keyword: "简历", status: "DRAFT" });
    expect(request).toHaveBeenCalledWith("/api/resumes?page=2&size=20&keyword=%E7%AE%80%E5%8E%86&status=DRAFT");
  });

  it("creates and updates resume via POST / PUT", async () => {
    const request = vi.fn().mockResolvedValue({});
    const api = createResumeApi(request);
    await api.createResume({ name: "n" });
    expect(request).toHaveBeenCalledWith("/api/resumes", expect.objectContaining({ method: "POST" }));
    await api.updateResume("r1", { name: "n" });
    expect(request).toHaveBeenCalledWith("/api/resumes/r1", expect.objectContaining({ method: "PUT" }));
    await api.deleteResume("r1");
    expect(request).toHaveBeenCalledWith("/api/resumes/r1", { method: "DELETE" });
  });

  it("replaces resume assembly with skill/project ids", async () => {
    const request = vi.fn().mockResolvedValue(undefined);
    const api = createResumeApi(request);
    await api.replaceResumeSkills("r1", ["s1", "s2"]);
    expect(request).toHaveBeenCalledWith("/api/resumes/r1/skills", {
      method: "PUT",
      body: JSON.stringify({ skillIds: ["s1", "s2"] }),
    });
    await api.replaceResumeProjects("r1", ["p1"]);
    expect(request).toHaveBeenCalledWith("/api/resumes/r1/projects", {
      method: "PUT",
      body: JSON.stringify({ projectIds: ["p1"] }),
    });
  });

  it("requests sub-resource collections under /api/resumes", async () => {
    const request = vi.fn().mockResolvedValue([]);
    const api = createResumeApi(request);
    await api.fetchSkillList({ keyword: "java" });
    expect(request).toHaveBeenCalledWith("/api/resumes/skills?keyword=java");
    await api.fetchKnowledgeList({ skillId: "s1" });
    expect(request).toHaveBeenCalledWith("/api/resumes/knowledge?skillId=s1");
    await api.fetchProjectList();
    expect(request).toHaveBeenCalledWith("/api/resumes/projects");
    await api.fetchTemplateList();
    expect(request).toHaveBeenCalledWith("/api/resumes/templates");
  });

  it("manages skill knowledge and template resources", async () => {
    const request = vi.fn().mockResolvedValue({});
    const api = createResumeApi(request);
    await api.fetchSkillKnowledge("s1");
    expect(request).toHaveBeenCalledWith("/api/resumes/skills/s1/knowledge");
    await api.deleteKnowledge("k1");
    expect(request).toHaveBeenCalledWith("/api/resumes/knowledge/k1", { method: "DELETE" });
    await api.createTemplate({ name: "t", layout: "{}" });
    expect(request).toHaveBeenCalledWith("/api/resumes/templates", expect.objectContaining({ method: "POST" }));
    await api.deleteTemplate("t1");
    expect(request).toHaveBeenCalledWith("/api/resumes/templates/t1", { method: "DELETE" });
  });
});
