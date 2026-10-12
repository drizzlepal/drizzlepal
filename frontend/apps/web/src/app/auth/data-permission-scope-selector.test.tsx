import '@testing-library/jest-dom';
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";

import { Dialog, DialogContent, DialogTitle } from "@workspace/ui/components/dialog";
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
            categoryIds: ["cat-1"],
          },
        ]}
      />,
    );

    expect(screen.getByRole("combobox")).toHaveTextContent("选择标签…");
  });

  it("filters out categories with no tags in subtree", async () => {
    const user = userEvent.setup();

    render(
      <DataPermissionScopeSelector
        scopeType="TAG_ID_WHITELIST"
        scopeValuesText=""
        onScopeValuesTextChange={() => undefined}
        categories={[
          {
            id: "cat-empty",
            name: "空分类",
            parentId: null,
            sort: 1,
            children: [],
          },
          {
            id: "cat-has-tags",
            name: "有标签分类",
            parentId: null,
            sort: 2,
            children: [],
          },
        ]}
        tags={[{ id: "tag-1", name: "标签A", categoryIds: ["cat-has-tags"] }]}
      />,
    );

    await user.click(screen.getByRole("combobox"));
    const popover = screen.getByTestId("tree-select-multiple-popover");

    expect(within(popover).queryByText("空分类")).not.toBeInTheDocument();
    expect(within(popover).getByText("有标签分类")).toBeInTheDocument();
  });
});

describe("DataPermissionScopeSelector - TAG_ID_WHITELIST 编辑场景", () => {
  const categories = [
    {
      id: "cat-1",
      name: "分类A",
      parentId: null,
      sort: 1,
      children: [
        {
          id: "cat-2",
          name: "子分类B",
          parentId: "cat-1",
          sort: 1,
          children: [],
        },
      ],
    },
  ];

  const tags = [
    { id: "tag-1", name: "标签A", categoryIds: ["cat-1"] },
    { id: "tag-2", name: "标签B", categoryIds: ["cat-2"] },
  ];

  async function openPopover(user: ReturnType<typeof userEvent.setup>) {
    await user.click(screen.getByRole("combobox"));
    return screen.getByTestId("tree-select-multiple-popover");
  }

  it("点击分类行可展开子分类并选择标签", async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();

    render(
      <DataPermissionScopeSelector
        scopeType="TAG_ID_WHITELIST"
        scopeValuesText="tag-1"
        onScopeValuesTextChange={onChange}
        categories={categories}
        tags={tags}
      />,
    );

    const popover = await openPopover(user);

    expect(within(popover).getByText("分类A")).toBeInTheDocument();
    expect(within(popover).getByText("子分类B")).toBeInTheDocument();
    expect(within(popover).queryByText("标签B")).not.toBeInTheDocument();

    await user.click(within(popover).getByText("子分类B"));

    const labels = within(popover).getAllByText("标签B");
    const row = labels[0]!.closest("div")!;
    const checkbox = row.querySelector('[data-slot="checkbox"]')!;
    await user.click(checkbox);

    expect(onChange).toHaveBeenCalled();
    expect(onChange.mock.calls.at(-1)?.[0]).toBe(
      "tag-1\ntag-2",
    );
  });

  it("点击标签行可直接选中未选中的标签", async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();

    render(
      <DataPermissionScopeSelector
        scopeType="TAG_ID_WHITELIST"
        scopeValuesText="tag-1"
        onScopeValuesTextChange={onChange}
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
          { id: "tag-1", name: "标签A", categoryIds: ["cat-1"] },
          { id: "tag-2", name: "标签B", categoryIds: ["cat-1"] },
        ]}
      />,
    );

    const popover = await openPopover(user);

    const labels = within(popover).getAllByText("标签B");
    const row = labels[0]!.closest("div")!;
    await user.click(row);

    expect(onChange).toHaveBeenCalled();
    expect(onChange.mock.calls.at(-1)?.[0]).toBe(
      "tag-1\ntag-2",
    );
  });

  it("点击已选中的标签行可取消选择", async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();

    render(
      <DataPermissionScopeSelector
        scopeType="TAG_ID_WHITELIST"
        scopeValuesText="tag-1"
        onScopeValuesTextChange={onChange}
        categories={categories}
        tags={tags}
      />,
    );

    const popover = await openPopover(user);

    const labels = within(popover).getAllByText("标签A");
    expect(labels.length).toBe(1);
    const row = labels[0]!.closest("div")!;
    const checkbox = row.querySelector('[data-slot="checkbox"]')!;
    await user.click(checkbox);

    expect(onChange).toHaveBeenCalled();
    expect(onChange.mock.calls.at(-1)?.[0]).toBe("");
  });
});

describe("DataPermissionScopeSelector inside Dialog", () => {
  const categories = [
    {
      id: "cat-1",
      name: "分类A",
      parentId: null,
      sort: 1,
      children: [],
    },
  ];

  const tags = [
    { id: "tag-1", name: "标签A", categoryIds: ["cat-1"] },
    { id: "tag-2", name: "标签B", categoryIds: ["cat-1"] },
  ];

  it("popover opens inside Dialog and allows tag selection", async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();

    render(
      <Dialog open>
        <DialogContent>
          <DialogTitle>test</DialogTitle>
          <DataPermissionScopeSelector
            scopeType="TAG_ID_WHITELIST"
            scopeValuesText="tag-1"
            onScopeValuesTextChange={onChange}
            categories={categories}
            tags={tags}
          />
        </DialogContent>
      </Dialog>,
    );

    await user.click(screen.getByRole("combobox"));
    const popover = screen.getByTestId("tree-select-multiple-popover");
    expect(within(popover).getByText("标签B")).toBeInTheDocument();

    await user.click(within(popover).getByText("标签B"));

    expect(onChange).toHaveBeenCalled();
    expect(onChange.mock.calls.at(-1)?.[0]).toBe("tag-1\ntag-2");
  });
});

describe("DataPermissionScopeSelector - 新增授权维度", () => {
  it("ORGANIZATION_ID_WHITELIST 显示文本输入提示", () => {
    render(
      <DataPermissionScopeSelector
        scopeType="ORGANIZATION_ID_WHITELIST"
        scopeValuesText=""
        onScopeValuesTextChange={() => undefined}
        categories={[]}
        tags={[]}
      />,
    );

    expect(screen.getByText("每行一个组织 ID（白名单只放行列表内组织的数据）。")).toBeInTheDocument();
    expect(screen.getByRole("textbox")).toBeInTheDocument();
  });

  it("OWNER_ID_BLACKLIST 显示文本输入提示", () => {
    render(
      <DataPermissionScopeSelector
        scopeType="OWNER_ID_BLACKLIST"
        scopeValuesText=""
        onScopeValuesTextChange={() => undefined}
        categories={[]}
        tags={[]}
      />,
    );

    expect(screen.getByText("每行一个用户 ID（黑名单排除列表内所有者的数据）。")).toBeInTheDocument();
  });

  it("RESOURCE_TYPE_WHITELIST 显示文本输入提示", () => {
    render(
      <DataPermissionScopeSelector
        scopeType="RESOURCE_TYPE_WHITELIST"
        scopeValuesText=""
        onScopeValuesTextChange={() => undefined}
        categories={[]}
        tags={[]}
      />,
    );

    expect(screen.getByText("每行一个资源类型（如 API、MENU、BUTTON；白名单只放行列表内类型）。")).toBeInTheDocument();
  });
});
