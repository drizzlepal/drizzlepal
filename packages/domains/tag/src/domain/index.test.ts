import { describe, expect, it } from "vitest";

import {
  ALL_CATEGORIES,
  ROOT_VALUE,
  flattenCategoryIds,
  flattenCategoryOptions,
  type TagCategoryTreeNode,
} from "./index";

const tree: TagCategoryTreeNode[] = [
  {
    id: "parent",
    name: "父分类",
    parentId: null,
    sort: 1,
    children: [
      {
        id: "child",
        name: "子分类",
        parentId: "parent",
        sort: 2,
        children: [],
      },
    ],
  },
];

describe("tag tree domain service", () => {
  it("exports stable root sentinels", () => {
    expect(ROOT_VALUE).toBe("__root__");
    expect(ALL_CATEGORIES).toBe("__all__");
  });

  it("flattens category ids recursively", () => {
    expect(flattenCategoryIds(tree)).toEqual(["parent", "child"]);
  });

  it("flattens options with indentation", () => {
    expect(flattenCategoryOptions(tree)).toEqual([
      { value: "parent", label: "父分类" },
      { value: "child", label: "　子分类" },
    ]);
  });
});
