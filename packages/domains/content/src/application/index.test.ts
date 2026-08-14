import { describe, expect, it } from "vitest";

import { EMPTY_FORM, toFormState, toPayload } from "./index";

describe("content application", () => {
  it("provides empty content form defaults", () => {
    expect(EMPTY_FORM).toEqual({
      title: "",
      type: "NOTE",
      summary: "",
      bodyFormat: "MARKDOWN",
      body: "",
      status: "DRAFT",
      visibility: "PRIVATE",
      tagIds: [],
      changeNote: "",
    });
  });

  it("maps content entity into form state", () => {
    const form = toFormState({
      id: "1",
      type: "ARTICLE",
      title: "文章",
      summary: "摘要",
      bodyFormat: "HTML",
      body: "<p>正文</p>",
      status: "PUBLISHED",
      visibility: "PUBLIC",
      coverObjectKey: "cover",
      createdAt: "2024-01-01T00:00:00",
      updatedAt: "2024-01-01T00:00:00",
      tags: [{ id: "t1", name: "标签", categoryId: "c1", color: "rgba(0,0,0,1)" }],
    });

    expect(form).toMatchObject({
      title: "文章",
      type: "ARTICLE",
      summary: "摘要",
      bodyFormat: "HTML",
      body: "<p>正文</p>",
      status: "PUBLISHED",
      visibility: "PUBLIC",
      tagIds: ["t1"],
      changeNote: "",
    });
  });

  it("trims fields and only includes changeNote when editing", () => {
    expect(
      toPayload(
        {
          title: "  标题  ",
          type: "NOTE",
          summary: " 摘要 ",
          bodyFormat: "MARKDOWN",
          body: "正文",
          status: "DRAFT",
          visibility: "PRIVATE",
          tagIds: ["t1"],
          changeNote: "  调整段落  ",
        },
        true,
      ),
    ).toEqual({
      title: "标题",
      type: "NOTE",
      summary: "摘要",
      bodyFormat: "MARKDOWN",
      body: "正文",
      status: "DRAFT",
      visibility: "PRIVATE",
      tagIds: ["t1"],
      changeNote: "调整段落",
    });

    expect(
      toPayload(
        {
          title: "标题",
          type: "NOTE",
          summary: "",
          bodyFormat: "",
          body: "",
          status: "DRAFT",
          visibility: "PRIVATE",
          tagIds: [],
          changeNote: "",
        },
        false,
      ),
    ).toEqual({
      title: "标题",
      type: "NOTE",
      summary: undefined,
      bodyFormat: undefined,
      body: undefined,
      status: "DRAFT",
      visibility: "PRIVATE",
      tagIds: undefined,
    });
  });
});
