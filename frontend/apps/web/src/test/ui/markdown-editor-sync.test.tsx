import { render, act } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  computePreviewAnchor,
  computeSourceAnchorLine,
  scanSourceBlocks,
  SourceBlock,
} from "@workspace/ui/components/markdown-editor";
import { MarkdownEditor } from "@workspace/ui/components/markdown-editor";
import { parseMarkdown } from "@workspace/ui/lib/markdown";

vi.mock("@workspace/ui/components/tooltip", () => {
  const React = require("react");
  const Tooltip = ({children}: any) => <span>{children}</span>;
  const TooltipContent = ({children}: any) => <span>{children}</span>;
  const TooltipTrigger = ({children}: any) => <span>{children}</span>;
  return { Tooltip, TooltipContent, TooltipTrigger };
});

const SAMPLE_MD = [
  "# 标题一",
  "",
  "第一段内容行一，",
  "第一段内容行二。",
  "",
  "## 标题二",
  "",
  "- 列表一",
  "- 列表二",
  "  - 嵌套项",
  "",
  "> 引用内容行",
  "> 引用内容行二",
  "",
  "```ts",
  "const a = 1;",
  "const b = 2;",
  "```",
  "",
  "| 列一 | 列二 |",
  "| --- | --- |",
  "| A | B |",
  "",
  "结尾段落一。",
  "",
  "结尾段落二。",
].join("\n");

// 与 SAMPLE_MD 的 9 个顶层块一一对应的伪布局（px）
const CHILD_HEIGHTS = [40, 120, 34, 160, 90, 300, 100, 80, 60, 60];

/* ─────────────────────────── 单元测试 ─────────────────────────── */

describe("scanSourceBlocks", () => {
  it("块数量与预览渲染的顶层元素一一对应（扫描口径回归）", () => {
    const blocks = scanSourceBlocks(SAMPLE_MD);
    const html = parseMarkdown(SAMPLE_MD);
    const childrenCount = countTopLevelElements(html);
    expect(blocks.length).toBe(childrenCount);
  });

  it("标题/分割线是单行块，段落遇空行或块起始即断", () => {
    const blocks = scanSourceBlocks(SAMPLE_MD);
    expect(blocks[0]).toEqual({ start: 0, end: 0 }); // # 标题一
    expect(blocks[1]).toEqual({ start: 2, end: 3 }); // 段落
    expect(blocks[2]).toEqual({ start: 5, end: 5 }); // ## 标题二
  });

  it("围栏代码块跨越多行且含闭合围栏", () => {
    const blocks = scanSourceBlocks(SAMPLE_MD);
    const fence = blocks.find((b) => b.end - b.start >= 3);
    expect(fence).toEqual({ start: 14, end: 17 });
  });

  it("列表把缩进续行并入同一块；引用/表格各自成块", () => {
    const blocks = scanSourceBlocks(SAMPLE_MD);
    expect(blocks[3]).toEqual({ start: 7, end: 8 }); // 列表（两行同层项）
    expect(blocks[4]).toEqual({ start: 9, end: 9 }); // 缩进嵌套项独立为段落
    expect(blocks[5]).toEqual({ start: 11, end: 12 }); // 引用
    expect(blocks[7]).toEqual({ start: 19, end: 21 }); // 表格
  });

  it("空行不属于任何块", () => {
    const blocks = scanSourceBlocks("段落\n\n段落");
    expect(blocks).toEqual([
      { start: 0, end: 0 },
      { start: 2, end: 2 },
    ]);
  });
});

describe("computePreviewAnchor（编辑器行 → 预览锚点）", () => {
  const blocks = scanSourceBlocks(SAMPLE_MD);
  const children = buildGeometry(blocks, CHILD_HEIGHTS);

  it("首行命中块顶 → 锚点为该块文档顶（progress=0）", () => {
    const expectingFirstLine = blocks[3]!.start; // 列表块起始行
    expect(
      computePreviewAnchor(expectingFirstLine, blocks, children),
    ).toBeCloseTo(children[3]!.relativeTop, 5);
  });

  it("首行落在块中间 → 锚点在块内按行进度内插", () => {
    const block = blocks[1]!; // 两行段落
    const firstLine = block.start + 1;
    const anchor = computePreviewAnchor(firstLine, blocks, children);
    const expected =
      children[1]!.relativeTop +
      ((firstLine - block.start) / (block.end - block.start + 1)) * CHILD_HEIGHTS[1]!;
    expect(anchor).toBeCloseTo(expected, 5);
  });

  it("行号在首个块之前 → 0 循环到顶部", () => {
    expect(computePreviewAnchor(0, blocks, children)).toBe(0);
  });

  it("块数与预览子元素数不一致 → null（交回调用方退化比例联动）", () => {
    expect(computePreviewAnchor(1, blocks, children.slice(0, -1))).toBeNull();
    expect(computePreviewAnchor(1, [], [])).toBeNull();
  });
});

describe("computeSourceAnchorLine（预览滚动 → 源码行）", () => {
  const blocks = scanSourceBlocks(SAMPLE_MD);
  const children = buildGeometry(blocks, CHILD_HEIGHTS);

  it("滚动到块顶 → 正好落在块起始行", () => {
    expect(
      computeSourceAnchorLine(children[4]!.relativeTop, blocks, children),
    ).toBeCloseTo(blocks[4]!.start, 5);
  });

  it("滚动到块中部 → 行号按块高进度内插", () => {
    const child = children[5]!;
    const line = computeSourceAnchorLine(
      child.relativeTop + child.height * 0.5,
      blocks,
      children,
    );
    const block = blocks[5]!;
    const span = block.end - block.start + 1;
    expect(line).toBeCloseTo(block.start + span * 0.5, 5);
  });

  it("滚过最后一个块 → 收敛到末块起始行", () => {
    const lastChild = children[children.length - 1]!;
    expect(
      computeSourceAnchorLine(
        lastChild.relativeTop + lastChild.height + 999,
        blocks,
        children,
      ),
    ).toBe(blocks[blocks.length - 1]!.start);
  });

  it("块数不一致 → null", () => {
    expect(computeSourceAnchorLine(10, blocks, children.slice(1))).toBeNull();
  });
});

describe("markdown 图片地址直通（convertImageUrl 行为面）", () => {
  it("站内相对路径（/ 开头）原样输出，不被 /api/files/proxy 包装", () => {
    const html = parseMarkdown(
      "![图 A](/api/contents/4fb/attachments/f4b5e31d/raw)",
    );
    expect(html).toContain('src="/api/contents/4fb/attachments/f4b5e31d/raw"');
    expect(html).toContain('alt="图 A"');
    expect(html).not.toContain("/api/files/proxy");
  });

  it("bucket 风格相对路径仍走 /api/files/proxy", () => {
    const html = parseMarkdown("![图标](drizzlepal-content/files/logo.png)");
    expect(html).toContain("/api/files/proxy/drizzlepal-content/files/logo.png");
  });

  it("完整 URL 与 data: URL 直通", () => {
    const html = parseMarkdown(
      "![外链](https://example.com/a.png)\n![数据](data:image/png;base64,AAAA)",
    );
    expect(html).toContain('src="https://example.com/a.png"');
    expect(html).toContain('src="data:image/png;base64,AAAA"');
  });
});

/* ─────────────────────── 集成测试（jsdom + 几何 mock） ─────────────────────── */

/** jsdom DOMParser 解析 Markdown HTML，取顶层子元素数量。 */
function countTopLevelElements(html: string): number {
  const doc = new DOMParser().parseFromString(html, "text/html");
  return doc.body.children.length;
}

/** 让 scanSourceBlocks 与真实 DOM 的对应关系成立后，按累计高度铺设每个预览块。 */
function buildGeometry(
  blocks: SourceBlock[],
  heights: number[],
): Array<{ height: number; relativeTop: number }> {
  let top = 0;
  return blocks.map((_, i) => {
    const geometry = { height: heights[i] ?? 100, relativeTop: top };
    top += geometry.height;
    return geometry;
  });
}

describe("MarkdownEditor 分屏滚动联动（集成）", () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });
  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  function setupEditor() {
    const renderResult = render(
      <MarkdownEditor value={SAMPLE_MD} onChange={() => {}} />,
    );
    const textarea = renderResult.container.querySelector("textarea");
    expect(textarea).toBeTruthy();
    const previewContainer = renderResult.container.querySelector(".markdown-body")
      ?.parentElement as HTMLElement;
    expect(previewContainer).toBeTruthy();
    const root = previewContainer.querySelector(".markdown-body") as HTMLElement;
    const blocks = scanSourceBlocks(SAMPLE_MD);

    // 预览顶层子元素数必须与扫描块数一致（一致性在前文中已单独回归；这里再断言一次保证几何铺设前提）
    expect(root.children.length).toBe(blocks.length);

    // 铺设几何：container.getBoundingClientRect().top = 0；child.top = DOC_TOP - container.scrollTop
    Object.defineProperty(previewContainer, "getBoundingClientRect", {
      configurable: true,
      value: () => ({ top: 0, bottom: 600, left: 0, right: 800, width: 800, height: 600 }),
    });
    let docTop = 0;
    const childDocTops: number[] = [];
    Array.from(root.children).forEach((node, i) => {
      const element = node as HTMLElement;
      const height = CHILD_HEIGHTS[i] ?? 100;
      const relativeTop = docTop;
      childDocTops.push(relativeTop);
      Object.defineProperty(element, "offsetHeight", {
        configurable: true,
        value: height,
      });
      Object.defineProperty(element, "getBoundingClientRect", {
        configurable: true,
        value: () => ({
          top: relativeTop - previewContainer.scrollTop,
          left: 0,
          right: 800,
          width: 800,
          height,
        }),
      });
      docTop += height;
    });
    return { renderResult, textarea: textarea as HTMLTextAreaElement, previewContainer, root, blocks, childDocTops };
  }

  it("编辑器滚动 → 预览锚定到首个可见行所在块", () => {
    const { renderResult, textarea, previewContainer, blocks, childDocTops } = setupEditor();

    // 编辑器滚到「列表块」起始行
    const line = blocks[3]!.start;
    act(() => {
      textarea.scrollTop = line * 20;
      textarea.dispatchEvent(new Event("scroll", { bubbles: true }));
    });

    expect(previewContainer.scrollTop).toBeCloseTo(childDocTops[3]!, 5);

    expect(renderResult.container).toBeTruthy();
  });

  it("预览滚动 → 编辑器映射回源码行", () => {
    const { textarea, previewContainer, blocks, childDocTops } = setupEditor();

    // 预览滚到表格块中部
    const tableIndex = blocks.findIndex((b) => b.end === 21);
    const child = { top: childDocTops[tableIndex]!, height: CHILD_HEIGHTS[tableIndex]! };
    const scrollAt = child.top + child.height * 0.5;
    act(() => {
      previewContainer.scrollTop = scrollAt;
      previewContainer.dispatchEvent(new Event("scroll", { bubbles: true }));
    });

    const block = blocks[tableIndex]!;
    const span = block.end - block.start + 1;
    expect(textarea.scrollTop).toBeCloseTo(
      (block.start + span * 0.5) * 20,
      5,
    );
  });

  it("所有者锁：编辑器滚动后 120ms 内预览自身滚动事件不回写编辑器", () => {
    const { textarea, previewContainer, blocks } = setupEditor();

    // 编辑器先滚（锁定为 editor）
    act(() => {
      textarea.scrollTop = blocks[2]!.start * 20;
      textarea.dispatchEvent(new Event("scroll", { bubbles: true }));
    });
    const afterEditor = textarea.scrollTop;
    expect(afterEditor).toBeGreaterThan(0);

    // 预览面板因被联动而触发的滚动事件不得反向回写
    act(() => {
      previewContainer.scrollTop = 500;
      previewContainer.dispatchEvent(new Event("scroll", { bubbles: true }));
    });
    expect(textarea.scrollTop).toBe(afterEditor);

    // 锁过期后，预览的用户滚动恢复双向同步
    act(() => {
      vi.advanceTimersByTime(150);
    });
    const tableIndex = blocks.length - 2;
    const childrenGeoms = buildGeometry(blocks, CHILD_HEIGHTS);
    const previewScrollAt = childrenGeoms[tableIndex]!.relativeTop + 40;
    act(() => {
      previewContainer.scrollTop = previewScrollAt;
      previewContainer.dispatchEvent(new Event("scroll", { bubbles: true }));
    });
    expect(textarea.scrollTop).toBeGreaterThan(afterEditor);
  });

  it("块映射漂移 → 退化为比例联动", () => {
    const { textarea, previewContainer, root } = setupEditor();
    // 制造映射漂移：多塞一个子元素
    render(<span data-testid="drift-node" />, { container: root });
    // textarea 滚动指标：scrollHeight 3000 / clientHeight 600
    Object.defineProperty(textarea, "scrollHeight", { configurable: true, value: 3000 });
    Object.defineProperty(textarea, "clientHeight", { configurable: true, value: 600 });
    Object.defineProperty(previewContainer, "scrollHeight", { configurable: true, value: 1000 });
    Object.defineProperty(previewContainer, "clientHeight", { configurable: true, value: 200 });

    act(() => {
      textarea.scrollTop = 1200; // 50%
      textarea.dispatchEvent(new Event("scroll", { bubbles: true }));
    });
    // 预览应滚到自身可滚动高度的 50%：(1000-200) * 0.5 = 400
    expect(previewContainer.scrollTop).toBeCloseTo(400, 5);
  });
});
