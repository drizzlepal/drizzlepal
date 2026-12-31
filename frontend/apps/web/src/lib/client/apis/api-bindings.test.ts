import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const { fetchMock } = vi.hoisted(() => ({
  fetchMock: vi.fn(),
}));

vi.mock("next/headers", () => ({
  cookies: vi.fn(() => ({
    get: vi.fn(() => ({ value: undefined })),
  })),
  headers: vi.fn(() => ({
    get: vi.fn(() => undefined),
  })),
}));

globalThis.fetch = fetchMock;
vi.stubGlobal("window", undefined);

function mockApiResponse(value: unknown, status = 200) {
  fetchMock.mockImplementation(() =>
    Promise.resolve(
      new Response(JSON.stringify({ ok: true, value }), {
        status,
        headers: { "Content-Type": "application/json" },
      }),
    ),
  );
}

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
    // 服务端绑定统一走 /api/bff/{scope}/{method} → Route Handler
    fetchMock.mockReset();
    mockApiResponse({});
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("binds content domain infrastructure", async () => {
    await fetchContentPage({ keyword: "alpha", tagIds: ["t1", "t2"] });
    await createContent({ title: "标题", type: "NOTE" });
    await fetchContentAttachments("content-1");
    await fetchContentAttachmentUrl("content-1", "attachment-1");

    expect(fetchMock).toHaveBeenNthCalledWith(
      1,
      "/api/bff/content/fetchContentPage",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({
          args: [{ keyword: "alpha", tagIds: ["t1", "t2"] }],
        }),
      }),
    );
    expect(fetchMock).toHaveBeenNthCalledWith(
      2,
      "/api/bff/content/createContent",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: [{ title: "标题", type: "NOTE" }] }),
      }),
    );
    expect(fetchMock).toHaveBeenNthCalledWith(
      3,
      "/api/bff/content/fetchContentAttachments",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: ["content-1"] }),
      }),
    );
    expect(fetchMock).toHaveBeenNthCalledWith(
      4,
      "/api/bff/content/fetchContentAttachmentUrl",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: ["content-1", "attachment-1"] }),
      }),
    );
  });

  it("binds admin domain infrastructure", async () => {
    await fetchUsers({ keyword: "admin" });
    await createUser({ id: "u1", username: "admin", password: "123456" });

    expect(fetchMock).toHaveBeenNthCalledWith(
      1,
      "/api/bff/admin/fetchUsers",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: [{ keyword: "admin" }] }),
      }),
    );
    expect(fetchMock).toHaveBeenNthCalledWith(
      2,
      "/api/bff/admin/createUser",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({
          args: [{ id: "u1", username: "admin", password: "123456" }],
        }),
      }),
    );
  });

  it("binds settings domain infrastructure", async () => {
    await fetchCurrentUserSetting("dashboard.layout");
    await fetchSystemSetting("dashboard.layout");
    await fetchEffectiveSetting("dashboard.layout");
    await updateCurrentUserSetting("dashboard.layout", { density: "compact" });
    await updateSystemSetting("dashboard.layout", { density: "comfortable" });

    expect(fetchMock).toHaveBeenNthCalledWith(
      1,
      "/api/bff/settings/fetchCurrentUserSetting",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: ["dashboard.layout"] }),
      }),
    );
    expect(fetchMock).toHaveBeenNthCalledWith(
      2,
      "/api/bff/settings/fetchSystemSetting",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: ["dashboard.layout"] }),
      }),
    );
    expect(fetchMock).toHaveBeenNthCalledWith(
      3,
      "/api/bff/settings/fetchEffectiveSetting",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: ["dashboard.layout"] }),
      }),
    );
    expect(fetchMock).toHaveBeenNthCalledWith(
      4,
      "/api/bff/settings/updateCurrentUserSetting",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: ["dashboard.layout", { density: "compact" }] }),
      }),
    );
    expect(fetchMock).toHaveBeenNthCalledWith(
      5,
      "/api/bff/settings/updateSystemSetting",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: ["dashboard.layout", { density: "comfortable" }] }),
      }),
    );
  });

  it("binds resume domain infrastructure", async () => {
    await fetchResumePage({ page: 1, size: 20, keyword: "简历", status: "DRAFT" });
    await createResume({ name: "我的简历" });
    await fetchSkillList({ keyword: "java" });
    await replaceResumeSkills("r1", ["s1", "s2"]);

    expect(fetchMock).toHaveBeenNthCalledWith(
      1,
      "/api/bff/resume/fetchResumePage",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({
          args: [{ page: 1, size: 20, keyword: "简历", status: "DRAFT" }],
        }),
      }),
    );
    expect(fetchMock).toHaveBeenNthCalledWith(
      2,
      "/api/bff/resume/createResume",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: [{ name: "我的简历" }] }),
      }),
    );
    expect(fetchMock).toHaveBeenNthCalledWith(
      3,
      "/api/bff/resume/fetchSkillList",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: [{ keyword: "java" }] }),
      }),
    );
    expect(fetchMock).toHaveBeenNthCalledWith(
      4,
      "/api/bff/resume/replaceResumeSkills",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ args: ["r1", ["s1", "s2"]] }),
      }),
    );
  });
});
