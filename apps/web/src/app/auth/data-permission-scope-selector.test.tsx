import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { DataPermissionScopeSelector } from "@/app/(dashboard)/auth/data-permission-policies/components/data-permission-scope-selector";

describe("DataPermissionScopeSelector", () => {
  it("shows a passive hint for ALL and SELF scopes", () => {
    render(
      <DataPermissionScopeSelector
        scopeType="ALL"
        scopeValuesText=""
        onScopeValuesTextChange={() => undefined}
        categories={[]}
        tags={[]}
      />,
    );

    expect(screen.getByText("该策略类型无需配置范围值。")).toBeInTheDocument();
  });

  it("renders a tag picker for tag whitelist scopes", () => {
    render(
      <DataPermissionScopeSelector
        scopeType="TAG_ID_WHITELIST"
        scopeValuesText=""
        onScopeValuesTextChange={() => undefined}
        categories={[
          {
            id: "cat-1",
            name: "分类A",
            parentId: null,
            sort: 1,
            children: [],
          },
        ]}
        tags={[
          {
            id: "tag-1",
            name: "标签A",
            categoryId: "cat-1",
          },
        ]}
      />,
    );

    expect(screen.getByRole("combobox")).toHaveTextContent("选择标签…");
  });
});
