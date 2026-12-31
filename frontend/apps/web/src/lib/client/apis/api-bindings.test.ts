import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const { serverFetchMock } = vi.hoisted(() => ({
  serverFetchMock: vi.fn(),
}));

vi.mock("@/lib/server/http/fetch", () => ({
  serverFetch: serverFetchMock,
}));

import {
  createContent,
  fetchContentAttachmentUrl,
  fetchContentAttachments,
  fetchContentPage,
} from "@/lib/client/apis/content-api";
import { createUser, fetchUsers } from "@/lib/client/apis/admin-api";
import {
  fetchCurrentUserSetting,
  fetchEffectiveSetting,
  fetchSystemSetting,
  updateCurrentUserSetting,
  updateSystemSetting,
} from "@/lib/client/apis/settings-api";
import {
  createResume,
  fetchResumePage,
  fetchSkillList,
  replaceResumeSkills,
} from "@/lib/client/apis/resume-api";

describe("web api bindings", () => {
  beforeEach(() => {
    // 这些用例验证服务端绑定直接调用 serverFetch
    vi.stubGlobal("window", undefined);
    serverFetchMock.mockReset();
    serverFetchMock.mockResolvedValue({ ok: true });
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("binds content domain infrastructure to serverFetch", async () => {
    await fetchContentPage({ keyword: "alpha", tagIds: ["t1", "t2"] });
    await createContent({ title: "标题", type: "NOTE" });
    await fetchContentAttachments("content-1");
    await fetchContentAttachmentUrl("content-1", "attachment-1");

    expect(serverFetchMock).toHaveBeenNthCalledWith(
      1,
      "/api/contents?page=1&size=20&keyword=alpha&tagIds=t1%2Ct2",
    );
    expect(serverFetchMock).toHaveBeenNthCalledWith(2, "/api/contents", {
      method: "POST",
      body: JSON.stringify({ title: "标题", type: "NOTE" }),
    });
    expect(serverFetchMock).toHaveBeenNthCalledWith(3, "/api/contents/content-1/attachments");
    expect(serverFetchMock).toHaveBeenNthCalledWith(
      4,
      "/api/contents/content-1/attachments/attachment-1/url",
    );
  });

  it("binds auth domain infrastructure to serverFetch", async () => {
    await fetchUsers({ keyword: "admin" });
    await createUser({ id: "u1", username: "admin", password: "123456" });

    expect(serverFetchMock).toHaveBeenNthCalledWith(
      1,
      "/admin/users?page=1&size=20&keyword=admin",
    );
    expect(serverFetchMock).toHaveBeenNthCalledWith(2, "/admin/users", {
      method: "POST",
      body: JSON.stringify({ id: "u1", username: "admin", password: "123456" }),
    });
  });

  it("binds auth settings infrastructure to serverFetch", async () => {
    await fetchCurrentUserSetting("dashboard.layout");
    await fetchSystemSetting("dashboard.layout");
    await fetchEffectiveSetting("dashboard.layout");
    await updateCurrentUserSetting("dashboard.layout", { density: "compact" });
    await updateSystemSetting("dashboard.layout", { density: "comfortable" });

    expect(serverFetchMock).toHaveBeenNthCalledWith(1, "/api/users/me/settings/dashboard.layout");
    expect(serverFetchMock).toHaveBeenNthCalledWith(2, "/admin/system-settings/dashboard.layout");
    expect(serverFetchMock).toHaveBeenNthCalledWith(3, "/api/settings/dashboard.layout/effective");
    expect(serverFetchMock).toHaveBeenNthCalledWith(4, "/api/users/me/settings/dashboard.layout", {
      method: "PUT",
      body: JSON.stringify({ value: { density: "compact" } }),
    });
    expect(serverFetchMock).toHaveBeenNthCalledWith(5, "/admin/system-settings/dashboard.layout", {
      method: "PUT",
      body: JSON.stringify({ value: { density: "comfortable" } }),
    });
  });

  it("binds resume domain infrastructure to serverFetch", async () => {
    await fetchResumePage({ page: 1, size: 20, keyword: "简历", status: "DRAFT" });
    await createResume({ name: "我的简历" });
    await fetchSkillList({ keyword: "java" });
    await replaceResumeSkills("r1", ["s1", "s2"]);

    expect(serverFetchMock).toHaveBeenNthCalledWith(
      1,
      "/api/resumes?page=1&size=20&keyword=%E7%AE%80%E5%8E%86&status=DRAFT",
    );
    expect(serverFetchMock).toHaveBeenNthCalledWith(2, "/api/resumes", {
      method: "POST",
      body: JSON.stringify({ name: "我的简历" }),
    });
    expect(serverFetchMock).toHaveBeenNthCalledWith(3, "/api/resumes/skills?keyword=java");
    expect(serverFetchMock).toHaveBeenNthCalledWith(4, "/api/resumes/r1/skills", {
      method: "PUT",
      body: JSON.stringify({ skillIds: ["s1", "s2"] }),
    });
  });
});
